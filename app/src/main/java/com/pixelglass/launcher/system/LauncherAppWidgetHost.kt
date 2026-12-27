package com.pixelglass.launcher.system

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.os.UserManager

data class DiscoveredWidgetInfo(
    val info: AppWidgetProviderInfo,
    val label: String,
    val providerPackage: String,
    val appLabel: String,
    val spanCols: Int,
    val spanRows: Int,
)

/**
 * Hosts third-party Android home screen widgets with safe lifecycle start/stop listening
 * and widget catalog discovery grouped by host app.
 */
class LauncherAppWidgetHost(
    context: Context,
) : AppWidgetHost(context.applicationContext, HOST_ID) {

    fun discoverWidgets(context: Context, homeColumns: Int = 5): List<DiscoveredWidgetInfo> {
        val manager = AppWidgetManager.getInstance(context) ?: return emptyList()
        val um = context.getSystemService(UserManager::class.java)
        val pm = context.packageManager
        val profiles = runCatching { um?.userProfiles }.getOrNull().orEmpty()
        val list = mutableListOf<DiscoveredWidgetInfo>()

        val providers = if (profiles.isNotEmpty()) {
            profiles.flatMap { profile ->
                runCatching { manager.getInstalledProvidersForProfile(profile) }.getOrDefault(emptyList())
            }
        } else {
            runCatching { manager.installedProviders }.getOrDefault(emptyList())
        }

        for (provider in providers) {
            val pkg = provider.provider?.packageName ?: continue
            val widgetLabel = runCatching { provider.loadLabel(pm) }.getOrNull().orEmpty().ifBlank { pkg }
            val appLabel = runCatching {
                val ai = pm.getApplicationInfo(pkg, 0)
                pm.getApplicationLabel(ai).toString()
            }.getOrDefault(pkg)

            val cols = ((provider.minWidth + 30) / 70).coerceIn(1, homeColumns)
            val rows = ((provider.minHeight + 30) / 70).coerceIn(1, 4)

            list.add(
                DiscoveredWidgetInfo(
                    info = provider,
                    label = widgetLabel,
                    providerPackage = pkg,
                    appLabel = appLabel,
                    spanCols = cols,
                    spanRows = rows,
                ),
            )
        }
        return list.sortedWith(
            compareBy(String.CASE_INSENSITIVE_ORDER) { "${it.appLabel} ${it.label}" },
        )
    }

    companion object {
        const val HOST_ID = 0x50474C
    }
}
