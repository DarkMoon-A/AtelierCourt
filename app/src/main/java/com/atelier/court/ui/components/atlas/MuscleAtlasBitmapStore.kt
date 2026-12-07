package com.atelier.court.ui.components.atlas

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.atelier.court.ui.components.AnatomicalView
import com.atelier.court.ui.components.MuscleHighlightSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException

internal class MuscleAtlasBitmapStore(private val assets: AssetManager?) {
    private val mutex = Mutex()
    // The cache measures decoded pixel bytes, regardless of the source WebP size.
    private val cache by lazy {
        object : LruCache<String, ImageBitmap>(28 * 1024 * 1024) {
            override fun sizeOf(key: String, value: ImageBitmap): Int =
                value.asAndroidBitmap().allocationByteCount
        }
    }

    suspend fun frame(
        view: AnatomicalView, highlights: MuscleHighlightSpec, highResolution: Boolean,
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        if (assets == null) return@withContext null
        val sample = if (highResolution) 1 else 2
        val primary = highlights.primary.map(MuscleAtlasAssetCatalog::layer)
            .filter { it.view == view && !it.isProxy }.map { it.path }.distinct().sorted()
        val secondary = ((highlights.secondary + highlights.primary.filter { MuscleAtlasAssetCatalog.layer(it).isProxy })
            .map(MuscleAtlasAssetCatalog::layer).filter { it.view == view }.map { it.path } - primary.toSet())
            .distinct().sorted()
        val basePath = MuscleAtlasAssetCatalog.base(view)
        mutex.withLock {
            try {
                if (primary.isEmpty() && secondary.isEmpty()) return@withLock decode(basePath, sample)
                val key = "$sample|$basePath|${primary.joinToString()}|${secondary.joinToString()}"
                cache.get(key)?.let { return@withLock it }

                val base = decode(basePath, sample)?.asAndroidBitmap() ?: return@withLock null
                val result = Bitmap.createBitmap(base.width, base.height, Bitmap.Config.ARGB_8888)
                var published = false
                try {
                    val canvas = Canvas(result)
                    val paint = Paint(Paint.FILTER_BITMAP_FLAG)
                    val bounds = Rect(0, 0, result.width, result.height)
                    canvas.drawBitmap(base, null, bounds, paint)
                    for (path in secondary + primary) {
                        coroutineContext.ensureActive()
                        val layer = decode(path, sample)?.asAndroidBitmap() ?: return@withLock null
                        if (layer.width != base.width || layer.height != base.height) return@withLock null
                        paint.alpha = if (path in primary) 255 else (255 * 0.42f).toInt()
                        canvas.drawBitmap(layer, null, bounds, paint)
                    }
                    result.asImageBitmap().also { cache.put(key, it); published = true }
                } finally {
                    // The viewport owns any published frame, including after eviction.
                    if (!published) result.recycle()
                }
            } catch (_: IOException) {
                null
            } catch (_: RuntimeException) {
                coroutineContext.ensureActive()
                null
            } catch (_: OutOfMemoryError) {
                cache.evictAll()
                null
            }
        }
    }

    suspend fun glow(view: AnatomicalView, highlights: MuscleHighlightSpec): ImageBitmap? =
        withContext(Dispatchers.IO) {
            if (assets == null) return@withContext null
            val paths = highlights.primary.map(MuscleAtlasAssetCatalog::layer)
                .filter { it.view == view && !it.isProxy }.map { it.path }.distinct().sorted()
            if (paths.isEmpty()) return@withContext null
            val key = "glow:${paths.joinToString()}"
            mutex.withLock {
                try {
                    cache.get(key)?.let { return@withLock it }
                    val mask = Bitmap.createBitmap(300, 600, Bitmap.Config.ARGB_8888)
                    var published = false
                    try {
                        val canvas = Canvas(mask)
                        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
                        val bounds = Rect(0, 0, mask.width, mask.height)
                        for (path in paths) {
                            coroutineContext.ensureActive()
                            val layer = decode(path, 2)?.asAndroidBitmap() ?: return@withLock null
                            canvas.drawBitmap(layer, null, bounds, paint)
                        }
                        mask.asImageBitmap().also { cache.put(key, it); published = true }
                    } finally {
                        if (!published) mask.recycle()
                    }
                } catch (_: IOException) {
                    null
                } catch (_: RuntimeException) {
                    coroutineContext.ensureActive()
                    null
                } catch (_: OutOfMemoryError) {
                    cache.evictAll()
                    null
                }
            }
        }

    private fun decode(path: String, sample: Int): ImageBitmap? {
        val key = "$sample:$path"
        return cache.get(key) ?: assets?.open(path)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inScaled = false
            })
        }?.asImageBitmap()?.also { cache.put(key, it) }
    }
}
