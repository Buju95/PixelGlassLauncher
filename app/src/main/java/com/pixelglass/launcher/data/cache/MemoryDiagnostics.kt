package com.pixelglass.launcher.data.cache

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Debug

data class MemorySnapshot(
    val usedHeapMb: Float,
    val maxHeapMb: Float,
    val nativeHeapMb: Float,
    val iconCacheStats: CacheStats,
    val memoryLimiterKillsCount: Int,
    val lastMemoryLimiterReason: String?,
)

/**
 * Monitors heap utilization and Android 17 MemoryLimiter exit reasons using
 * [ActivityManager.getHistoricalProcessExitReasons].
 */
class MemoryDiagnostics(
    private val context: Context,
    private val iconCache: BoundedIconCache,
) {
    fun snapshot(): MemorySnapshot {
        val runtime = Runtime.getRuntime()
        val usedBytes = (runtime.totalMemory() - runtime.freeMemory()).coerceAtLeast(0L)
        val usedMb = usedBytes / (1024f * 1024f)
        val maxMb = runtime.maxMemory() / (1024f * 1024f)
        val nativeMb = Debug.getNativeHeapAllocatedSize() / (1024f * 1024f)

        val (kills, lastReason) = queryMemoryLimiterExits()
        return MemorySnapshot(
            usedHeapMb = usedMb,
            maxHeapMb = maxMb,
            nativeHeapMb = nativeMb,
            iconCacheStats = iconCache.stats(),
            memoryLimiterKillsCount = kills,
            lastMemoryLimiterReason = lastReason,
        )
    }

    private fun queryMemoryLimiterExits(): Pair<Int, String?> {
        val am = context.getSystemService(ActivityManager::class.java) ?: return 0 to null
        return runCatching {
            val exits = am.getHistoricalProcessExitReasons(context.packageName, 0, 10)
            var count = 0
            var latestDesc: String? = null
            for (exit in exits) {
                if (isMemoryLimiterExit(exit.reason, exit.description)) {
                    count++
                    if (latestDesc == null) {
                        latestDesc = exit.description ?: "REASON_MEMORY_LIMITER (${exit.reason})"
                    }
                }
            }
            count to latestDesc
        }.getOrDefault(0 to null)
    }

    companion object {
        /** Android 17 QPR2 (API 37.2) numeric constant for ApplicationExitInfo.REASON_MEMORY_LIMITER. */
        const val REASON_MEMORY_LIMITER_API_37_2 = 17

        /**
         * Pure helper detecting Android 17 MemoryLimiter terminations across API 37.0/37.1
         * (REASON_OTHER + description containing "MemoryLimiter") and API 37.2 (reason 17).
         */
        fun isMemoryLimiterExit(reason: Int, description: String?): Boolean {
            if (reason == REASON_MEMORY_LIMITER_API_37_2) return true
            return reason == ApplicationExitInfo.REASON_OTHER &&
                description?.contains("MemoryLimiter", ignoreCase = true) == true
        }
    }
}
