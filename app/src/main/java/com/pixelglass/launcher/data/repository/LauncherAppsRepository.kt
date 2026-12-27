package com.pixelglass.launcher.data.repository

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.os.UserManager
import com.pixelglass.launcher.data.model.AppCategory
import com.pixelglass.launcher.data.model.AppEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Indexes launchable apps across all active user profiles using [LauncherApps]
 * and stays synchronized via debounced [LauncherApps.Callback] updates.
 */
class LauncherAppsRepository(
    private val context: Context,
) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val activityInfoIndex = ConcurrentHashMap<String, LauncherActivityInfo>()
    private var debounceJob: Job? = null
    private var callbackRegistered = false

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = scheduleRefresh()
        override fun onPackageAdded(packageName: String, user: UserHandle) = scheduleRefresh()
        override fun onPackageChanged(packageName: String, user: UserHandle) = scheduleRefresh()
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = scheduleRefresh()
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = scheduleRefresh()
        override fun onPackagesSuspended(packageNames: Array<out String>, user: UserHandle) = scheduleRefresh()
        override fun onPackagesUnsuspended(packageNames: Array<out String>, user: UserHandle) = scheduleRefresh()
        override fun onShortcutsChanged(packageName: String, shortcuts: MutableList<ShortcutInfo>, user: UserHandle) = scheduleRefresh()
    }

    fun start() {
        if (!callbackRegistered && launcherApps != null) {
            runCatching {
                launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
                callbackRegistered = true
            }
        }
        refreshNow()
    }

    fun stop() {
        if (callbackRegistered && launcherApps != null) {
            runCatching { launcherApps.unregisterCallback(callback) }
            callbackRegistered = false
        }
        debounceJob?.cancel()
    }

    fun scheduleRefresh() {
        debounceJob?.cancel()
        debounceJob = scope.launch {
            delay(REFRESH_DEBOUNCE_MS)
            refreshInternal()
        }
    }

    fun refreshNow() {
        scope.launch { refreshInternal() }
    }

    private suspend fun refreshInternal() {
        val la = launcherApps ?: return
        val um = userManager ?: return

        val collected = mutableListOf<AppEntry>()
        val newIndex = HashMap<String, LauncherActivityInfo>()
        val profiles = runCatching { um.userProfiles }.getOrDefault(emptyList())

        for (profile in profiles) {
            val userSerial = runCatching { um.getSerialNumberForUser(profile) }.getOrDefault(0L)
            val launcherUserInfo = runCatching { la.getLauncherUserInfo(profile) }.getOrNull()
            val isPrivate = launcherUserInfo?.userType == UserManager.USER_TYPE_PROFILE_PRIVATE
            val isQuiet = runCatching { um.isQuietModeEnabled(profile) }.getOrDefault(false)

            val activities = runCatching { la.getActivityList(null, profile) }.getOrDefault(emptyList())
            for (info in activities) {
                val component = info.componentName
                val componentKey = component.flattenToShortString()
                val appInfo = info.applicationInfo
                val isSuspended = (appInfo.flags and ApplicationInfo.FLAG_SUSPENDED) != 0
                val entry = AppEntry(
                    componentKey = componentKey,
                    packageName = component.packageName,
                    activityName = component.className,
                    userSerialNumber = userSerial,
                    userHandle = profile,
                    label = info.label?.toString()?.trim().takeUnless { it.isNullOrEmpty() } ?: component.packageName,
                    category = mapAppCategory(appInfo.category),
                    isSuspended = isSuspended,
                    isPrivateProfile = isPrivate,
                    isSystemLocked = isPrivate && isQuiet,
                )
                collected.add(entry)
                newIndex[entry.stableKey] = info
            }
        }

        collected.sortWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
        activityInfoIndex.clear()
        activityInfoIndex.putAll(newIndex)
        _apps.value = collected
    }

    suspend fun loadSystemDrawable(entry: AppEntry, densityDpi: Int): Drawable? = withContext(Dispatchers.IO) {
        val info = activityInfoIndex[entry.stableKey]
        if (info != null) {
            return@withContext runCatching { info.getBadgedIcon(densityDpi) }
                .getOrElse { runCatching { info.getIcon(densityDpi) }.getOrNull() }
        }
        val la = launcherApps ?: return@withContext null
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(entry.packageName, entry.activityName)
        }
        val handle = entry.userHandle ?: android.os.Process.myUserHandle()
        val resolved = runCatching { la.resolveActivity(intent, handle) }.getOrNull()
        resolved?.let {
            runCatching { it.getBadgedIcon(densityDpi) }.getOrNull()
        }
    }

    fun launchApp(entry: AppEntry, sourceBounds: Rect? = null): Boolean {
        val la = launcherApps ?: return false
        val handle = entry.userHandle ?: android.os.Process.myUserHandle()
        return runCatching {
            val component = ComponentName(entry.packageName, entry.activityName)
            val opts = if (sourceBounds != null) {
                ActivityOptions.makeClipRevealAnimation(
                    android.view.View(context),
                    sourceBounds.left,
                    sourceBounds.top,
                    sourceBounds.width().coerceAtLeast(1),
                    sourceBounds.height().coerceAtLeast(1),
                ).toBundle()
            } else {
                null
            }
            la.startMainActivity(component, handle, sourceBounds, opts)
            true
        }.getOrElse {
            runCatching {
                val fallback = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    component = ComponentName(entry.packageName, entry.activityName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                }
                context.startActivity(fallback)
                true
            }.getOrDefault(false)
        }
    }

    fun openAppInfo(entry: AppEntry): Boolean {
        val la = launcherApps ?: return false
        val handle = entry.userHandle ?: android.os.Process.myUserHandle()
        return runCatching {
            la.startAppDetailsActivity(
                ComponentName(entry.packageName, entry.activityName),
                handle,
                null,
                null,
            )
            true
        }.getOrDefault(false)
    }

    /**
     * Queries pinned/dynamic shortcuts safely. Always guarded by [LauncherApps.hasShortcutHostPermission]
     * so it never throws SecurityException before Pixel Glass is selected as the default launcher.
     */
    fun getAppShortcuts(entry: AppEntry): List<ShortcutInfo> {
        val la = launcherApps ?: return emptyList()
        if (!runCatching { la.hasShortcutHostPermission() }.getOrDefault(false)) {
            return emptyList()
        }
        val handle = entry.userHandle ?: android.os.Process.myUserHandle()
        return runCatching {
            val query = LauncherApps.ShortcutQuery().apply {
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED,
                )
                setPackage(entry.packageName)
            }
            la.getShortcuts(query, handle).orEmpty()
        }.getOrDefault(emptyList())
    }

    fun startShortcut(shortcut: ShortcutInfo): Boolean {
        val la = launcherApps ?: return false
        if (!runCatching { la.hasShortcutHostPermission() }.getOrDefault(false)) {
            return false
        }
        return runCatching {
            la.startShortcut(shortcut, null, null)
            true
        }.getOrDefault(false)
    }

    companion object {
        private const val REFRESH_DEBOUNCE_MS = 150L

        fun mapAppCategory(platformCategory: Int): AppCategory = when (platformCategory) {
            ApplicationInfo.CATEGORY_GAME -> AppCategory.GAMES
            ApplicationInfo.CATEGORY_AUDIO,
            ApplicationInfo.CATEGORY_VIDEO,
            ApplicationInfo.CATEGORY_IMAGE,
            -> AppCategory.MEDIA
            ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.SOCIAL
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.PRODUCTIVITY
            ApplicationInfo.CATEGORY_NEWS,
            ApplicationInfo.CATEGORY_MAPS,
            -> AppCategory.UTILITIES
            ApplicationInfo.CATEGORY_ACCESSIBILITY -> AppCategory.UTILITIES
            else -> AppCategory.OTHER
        }
    }
}
