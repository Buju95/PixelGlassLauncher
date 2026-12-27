package com.pixelglass.launcher.data.repository

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.util.Xml
import androidx.core.content.res.ResourcesCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap

data class IconPackInfo(
    val packageName: String,
    val label: String,
)

/**
 * Pure XML parser for ADW / Nova / Lawnchair / Go Launcher `appfilter.xml` icon pack mappings.
 * Separated from Android Resources so it can be unit-tested cleanly on the JVM.
 */
object AppFilterParser {
    private val COMPONENT_REGEX = Regex("""ComponentInfo\{([^/]+)/([^}]+)\}""")

    fun parseXmlText(xmlText: String): Map<String, String> {
        val result = HashMap<String, String>()
        val itemRegex = Regex("""<item\b[^>]*>""")
        val compAttrRegex = Regex("""component\s*=\s*["']([^"']+)["']""")
        val drawableAttrRegex = Regex("""drawable\s*=\s*["']([^"']+)["']""")

        for (match in itemRegex.findAll(xmlText)) {
            val tag = match.value
            val compRaw = compAttrRegex.find(tag)?.groupValues?.get(1) ?: continue
            val drawableName = drawableAttrRegex.find(tag)?.groupValues?.get(1)?.trim() ?: continue
            if (drawableName.isEmpty()) continue
            val normalizedKey = normalizeComponentKey(compRaw) ?: continue
            result.putIfAbsent(normalizedKey, drawableName)
        }
        return result
    }

    fun parseXmlStream(input: InputStream): Map<String, String> {
        val result = HashMap<String, String>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(input, "UTF-8")
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "item") {
                val compRaw = parser.getAttributeValue(null, "component")
                val drawableName = parser.getAttributeValue(null, "drawable")?.trim()
                val key = compRaw?.let(::normalizeComponentKey)
                if (key != null && !drawableName.isNullOrEmpty()) {
                    result.putIfAbsent(key, drawableName)
                }
            }
            event = parser.next()
        }
        return result
    }

    fun normalizeComponentKey(componentAttr: String): String? {
        val match = COMPONENT_REGEX.find(componentAttr.trim()) ?: return null
        val pkg = match.groupValues[1].trim()
        val rawCls = match.groupValues[2].trim()
        if (pkg.isEmpty() || rawCls.isEmpty()) return null
        val fullCls = if (rawCls.startsWith(".")) "$pkg$rawCls" else rawCls
        return "$pkg/$fullCls"
    }

    fun lookupDrawableName(
        mapping: Map<String, String>,
        packageName: String,
        activityName: String,
    ): String? {
        val fullKey = if (activityName.startsWith(".")) {
            "$packageName/$packageName$activityName"
        } else {
            "$packageName/$activityName"
        }
        return mapping[fullKey] ?: mapping["$packageName/${activityName.removePrefix(packageName)}"]
    }
}

/**
 * Discovers third-party icon packs and resolves custom drawables via parsed `appfilter.xml`.
 */
class IconPackManager(
    private val context: Context,
) {
    private val cachedMappings = ConcurrentHashMap<String, Map<String, String>>()
    private val cachedResources = ConcurrentHashMap<String, Resources>()

    fun discoverIconPacks(): List<IconPackInfo> {
        val pm = context.packageManager
        val discovered = LinkedHashMap<String, IconPackInfo>()
        for (action in ICON_PACK_ACTIONS) {
            val intent = Intent(action)
            val resolved = runCatching {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
            }.getOrDefault(emptyList())
            for (info in resolved) {
                val pkg = info.activityInfo?.packageName ?: continue
                if (pkg == context.packageName || discovered.containsKey(pkg)) continue
                val label = info.loadLabel(pm).toString().takeIf { it.isNotBlank() } ?: pkg
                discovered[pkg] = IconPackInfo(packageName = pkg, label = label)
            }
        }
        return discovered.values.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    }

    suspend fun loadPackDrawable(
        packPackage: String,
        targetComponent: ComponentName,
    ): Drawable? = withContext(Dispatchers.IO) {
        val resources = getPackResources(packPackage) ?: return@withContext null
        val mapping = getOrLoadMapping(packPackage, resources)
        val drawableName = AppFilterParser.lookupDrawableName(
            mapping = mapping,
            packageName = targetComponent.packageName,
            activityName = targetComponent.className,
        ) ?: return@withContext null

        val resId = resources.getIdentifier(drawableName, "drawable", packPackage)
            .takeIf { it != 0 }
            ?: resources.getIdentifier(drawableName, "mipmap", packPackage)
        if (resId == 0) return@withContext null

        runCatching { ResourcesCompat.getDrawable(resources, resId, null) }.getOrNull()
    }

    fun clearCache() {
        cachedMappings.clear()
        cachedResources.clear()
    }

    private fun getPackResources(packPackage: String): Resources? {
        cachedResources[packPackage]?.let { return it }
        return runCatching {
            val res = context.packageManager.getResourcesForApplication(packPackage)
            cachedResources[packPackage] = res
            res
        }.getOrNull()
    }

    private fun getOrLoadMapping(packPackage: String, resources: Resources): Map<String, String> {
        cachedMappings[packPackage]?.let { return it }
        val loaded = runCatching {
            val xmlResId = resources.getIdentifier("appfilter", "xml", packPackage)
            if (xmlResId != 0) {
                val map = HashMap<String, String>()
                val parser = resources.getXml(xmlResId)
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG && parser.name == "item") {
                        val compRaw = parser.getAttributeValue(null, "component")
                        val drawableName = parser.getAttributeValue(null, "drawable")?.trim()
                        val key = compRaw?.let(AppFilterParser::normalizeComponentKey)
                        if (key != null && !drawableName.isNullOrEmpty()) {
                            map.putIfAbsent(key, drawableName)
                        }
                    }
                    event = parser.next()
                }
                parser.close()
                map
            } else {
                resources.assets.open("appfilter.xml").use { stream ->
                    AppFilterParser.parseXmlStream(stream)
                }
            }
        }.getOrDefault(emptyMap())
        cachedMappings[packPackage] = loaded
        return loaded
    }

    companion object {
        private val ICON_PACK_ACTIONS = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "com.gau.go.launcherex.theme",
            "com.teslacoilsw.launcher.THEME",
        )
    }
}
