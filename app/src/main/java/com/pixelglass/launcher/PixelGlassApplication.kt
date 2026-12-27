package com.pixelglass.launcher

import android.app.Application
import com.pixelglass.launcher.data.cache.BoundedIconCache
import com.pixelglass.launcher.data.cache.MemoryDiagnostics
import com.pixelglass.launcher.data.repository.AppLockStatusProvider
import com.pixelglass.launcher.data.repository.IconPackManager
import com.pixelglass.launcher.data.repository.LauncherAppsRepository
import com.pixelglass.launcher.data.repository.LauncherPreferencesRepository
import com.pixelglass.launcher.system.LauncherAppWidgetHost

class AppContainer(application: Application) {
    val iconCache = BoundedIconCache()
    val memoryDiagnostics = MemoryDiagnostics(application, iconCache)
    val launcherAppsRepository = LauncherAppsRepository(application)
    val preferencesRepository = LauncherPreferencesRepository(application)
    val iconPackManager = IconPackManager(application)
    val appLockStatusProvider = AppLockStatusProvider(application)
    val widgetHost = LauncherAppWidgetHost(application)
}

class PixelGlassApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.launcherAppsRepository.start()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (::container.isInitialized) {
            container.iconCache.trimMemory(level)
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        if (::container.isInitialized) {
            container.iconCache.clear()
        }
    }

    override fun onTerminate() {
        if (::container.isInitialized) {
            container.launcherAppsRepository.stop()
        }
        super.onTerminate()
    }
}
