package com.pixelglass.launcher

import android.app.ApplicationExitInfo
import com.pixelglass.launcher.data.cache.BoundedIconCache
import com.pixelglass.launcher.data.cache.MemoryDiagnostics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryGuardMathTest {
    @Test
    fun iconCacheBudgetStaysBoundedBetween4MbAnd12Mb() {
        val mb = 1024L * 1024L
        // Very tight heap -> floored at 4 MB (4096 KB)
        assertEquals(4 * 1024, BoundedIconCache.calculateIconCacheBudgetKb(32L * mb))
        // 128 MB heap -> 1/16th = 8 MB (8192 KB)
        assertEquals(8 * 1024, BoundedIconCache.calculateIconCacheBudgetKb(128L * mb))
        // 512 MB heap -> capped at 12 MB (12288 KB) for conservative Android 17 MemoryLimiter headroom
        assertEquals(12 * 1024, BoundedIconCache.calculateIconCacheBudgetKb(512L * mb))
        // Negative/zero guard
        assertEquals(4 * 1024, BoundedIconCache.calculateIconCacheBudgetKb(0L))
    }

    @Test
    fun memoryLimiterExitDetectionCoversApi37_0AndApi37_2() {
        // API 37.0 / 37.1 signature
        assertTrue(
            MemoryDiagnostics.isMemoryLimiterExit(
                reason = ApplicationExitInfo.REASON_OTHER,
                description = "MemoryLimiter:AnonSwap exceeded budget",
            ),
        )
        // API 37.2 dedicated reason code 17
        assertTrue(
            MemoryDiagnostics.isMemoryLimiterExit(
                reason = MemoryDiagnostics.REASON_MEMORY_LIMITER_API_37_2,
                description = null,
            ),
        )
        // Non-MemoryLimiter exits
        assertFalse(
            MemoryDiagnostics.isMemoryLimiterExit(
                reason = ApplicationExitInfo.REASON_OTHER,
                description = "unrelated system exit",
            ),
        )
        assertFalse(
            MemoryDiagnostics.isMemoryLimiterExit(
                reason = ApplicationExitInfo.REASON_USER_REQUESTED,
                description = "MemoryLimiter mention in user text",
            ),
        )
    }
}
