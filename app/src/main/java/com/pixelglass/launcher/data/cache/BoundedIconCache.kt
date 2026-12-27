package com.pixelglass.launcher.data.cache

import android.content.ComponentCallbacks2
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

data class IconCacheKey(
    val componentKey: String,
    val userSerialNumber: Long,
    val iconPackPackage: String? = null,
    val forcedMonochrome: Boolean = false,
    val containerColorArgb: Int = 0,
    val foregroundColorArgb: Int = 0,
    val targetSizePx: Int = 144,
)

data class CacheStats(
    val sizeKb: Int,
    val maxSizeKb: Int,
    val entryCount: Int,
    val hitCount: Int,
    val missCount: Int,
) {
    val hitRatePercent: Int
        get() {
            val total = hitCount + missCount
            return if (total == 0) 0 else (hitCount * 100) / total
        }
}

/**
 * MemoryLimiter-safe bounded LRU icon cache tuned for Android 17 on Pixel 11 Pro.
 *
 * Caps total bitmap allocation at min(12 MB, 1/16th of JVM heap) with a hard 4 MB floor,
 * deduplicates concurrent loads, limits decode parallelism to 4 workers, and evicts
 * aggressively on [ComponentCallbacks2] trim signals.
 */
class BoundedIconCache(
    val maxBudgetKb: Int = calculateIconCacheBudgetKb(Runtime.getRuntime().maxMemory()),
) {
    private val decodeSemaphore = Semaphore(MAX_CONCURRENT_DECODES)
    private val decodeScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val inFlight = ConcurrentHashMap<IconCacheKey, Deferred<ImageBitmap?>>()
    private val fallbackHits = AtomicInteger(0)

    private val lru = object : LruCache<IconCacheKey, ImageBitmap>(maxBudgetKb) {
        override fun sizeOf(key: IconCacheKey, value: ImageBitmap): Int {
            val androidBitmap = value.asAndroidBitmap()
            val bytes = androidBitmap.allocationByteCount
            return (bytes / 1024).coerceAtLeast(1)
        }
    }

    fun getCached(key: IconCacheKey): ImageBitmap? = lru.get(key)

    suspend fun loadIcon(
        key: IconCacheKey,
        drawableProvider: suspend () -> Drawable?,
    ): ImageBitmap? {
        lru.get(key)?.let { return it }

        val newDeferred = CompletableDeferred<ImageBitmap?>()
        val existing = inFlight.putIfAbsent(key, newDeferred)
        if (existing != null) {
            fallbackHits.incrementAndGet()
            return existing.await()
        }

        return try {
            val decoded = decodeScope.async {
                decodeSemaphore.withPermit {
                    withContext(Dispatchers.Default) {
                        val drawable = runCatching { drawableProvider() }.getOrNull()
                            ?: return@withContext null
                        val bitmap = renderDrawableToBitmap(
                            drawable = drawable,
                            sizePx = key.targetSizePx.coerceIn(64, 256),
                            forcedMonochrome = key.forcedMonochrome,
                            containerColorArgb = key.containerColorArgb,
                            foregroundColorArgb = key.foregroundColorArgb,
                        )
                        bitmap.asImageBitmap()
                    }
                }
            }.await()

            if (decoded != null) {
                lru.put(key, decoded)
            }
            newDeferred.complete(decoded)
            decoded
        } catch (t: Throwable) {
            newDeferred.complete(null)
            null
        } finally {
            inFlight.remove(key, newDeferred)
        }
    }

    @Suppress("DEPRECATION")
    fun trimMemory(level: Int) {
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_COMPLETE ||
                level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> {
                lru.evictAll()
            }
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND ||
                level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN ||
                level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> {
                lru.trimToSize(maxBudgetKb / 2)
            }
        }
    }

    fun clear() {
        lru.evictAll()
    }

    fun stats(): CacheStats = CacheStats(
        sizeKb = lru.size(),
        maxSizeKb = lru.maxSize(),
        entryCount = lru.snapshot().size,
        hitCount = lru.hitCount() + fallbackHits.get(),
        missCount = lru.missCount(),
    )

    private fun renderDrawableToBitmap(
        drawable: Drawable,
        sizePx: Int,
        forcedMonochrome: Boolean,
        containerColorArgb: Int,
        foregroundColorArgb: Int,
    ): Bitmap {
        val output = createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        if (!forcedMonochrome) {
            val copy = drawable.constantState?.newDrawable()?.mutate() ?: drawable.mutate()
            copy.setBounds(0, 0, sizePx, sizePx)
            copy.draw(canvas)
            return output
        }

        // Draw circular/squircle Material You container badge for themed monochrome icons.
        val cornerRadius = sizePx * 0.42f
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (containerColorArgb != 0) containerColorArgb else DEFAULT_MONO_CONTAINER
        }
        canvas.drawRoundRect(
            RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()),
            cornerRadius,
            cornerRadius,
            bgPaint,
        )

        val fgColor = if (foregroundColorArgb != 0) foregroundColorArgb else DEFAULT_MONO_FOREGROUND

        // Prefer native AdaptiveIconDrawable monochrome layer when the app ships one.
        val adaptive = drawable as? AdaptiveIconDrawable
        val nativeMono = adaptive?.monochrome
        if (nativeMono != null) {
            val monoCopy = nativeMono.constantState?.newDrawable()?.mutate() ?: nativeMono.mutate()
            val inset = (sizePx * 0.08f).toInt()
            monoCopy.setBounds(-inset, -inset, sizePx + inset, sizePx + inset)
            monoCopy.colorFilter = PorterDuffColorFilter(fgColor, PorterDuff.Mode.SRC_IN)
            monoCopy.draw(canvas)
            return output
        }

        // Fallback: rasterize foreground/icon with contrast-boosted luminance extraction.
        val sourceBitmap = createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val sourceCanvas = Canvas(sourceBitmap)
        val sourceDrawable = if (adaptive?.foreground != null) {
            adaptive.foreground.constantState?.newDrawable()?.mutate() ?: adaptive.foreground.mutate()
        } else {
            drawable.constantState?.newDrawable()?.mutate() ?: drawable.mutate()
        }
        val pad = if (adaptive?.foreground != null) (sizePx * -0.04f).toInt() else (sizePx * 0.16f).toInt()
        sourceDrawable.setBounds(pad, pad, sizePx - pad, sizePx - pad)
        sourceDrawable.draw(sourceCanvas)

        val contrastMatrix = ColorMatrix().apply {
            setSaturation(0f)
            val scale = 1.35f
            val translate = -28f
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        scale, 0f, 0f, 0f, translate,
                        0f, scale, 0f, 0f, translate,
                        0f, 0f, scale, 0f, translate,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
        }
        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(contrastMatrix)
            alpha = 235
        }
        canvas.saveLayer(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), null)
        canvas.drawBitmap(sourceBitmap, 0f, 0f, monoPaint)
        val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = PorterDuffColorFilter(fgColor, PorterDuff.Mode.SRC_IN)
            xfermode = android.graphics.PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        }
        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), tintPaint)
        canvas.restore()
        sourceBitmap.recycle()

        return output
    }

    companion object {
        private const val MAX_CONCURRENT_DECODES = 4
        private const val MAX_CACHE_KB = 12 * 1024
        private const val MIN_CACHE_KB = 4 * 1024
        private const val DEFAULT_MONO_CONTAINER = 0xFF2B3850.toInt()
        private const val DEFAULT_MONO_FOREGROUND = 0xFFD9E6FF.toInt()

        /**
         * Pure helper computing the bounded LRU icon cache cap in KB.
         * Targets 1/16th of JVM max heap, clamped between 4 MB and 12 MB so the launcher
         * remains comfortably inside Android 17's conservative MemoryLimiter envelope.
         */
        fun calculateIconCacheBudgetKb(maxHeapBytes: Long): Int {
            val safeHeapBytes = maxHeapBytes.coerceAtLeast(0L)
            val sixteenthKb = (safeHeapBytes / 1024L / 16L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            return sixteenthKb.coerceIn(MIN_CACHE_KB, MAX_CACHE_KB)
        }
    }
}
