package com.atelier.court.ui.components

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private object CourtImages {
    private val lock = Mutex()
    private val cache = object : LruCache<String, Bitmap>(20 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }

    suspend fun load(assets: AssetManager, path: String, sample: Int): Bitmap? = withContext(Dispatchers.IO) {
        lock.withLock {
            val key = "$path:$sample"
            cache.get(key) ?: runCatching {
                assets.open(path).use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
            }.getOrNull()?.also { cache.put(key, it) }
        }
    }
}

private data class ImageResult(val bitmap: Bitmap?)

@Composable
internal fun CourtAssetImage(path: String, modifier: Modifier, label: String? = null, thumbnail: Boolean = true,
    fallback: @Composable () -> Unit = {}) {
    val assets = LocalContext.current.assets
    val result by produceState<ImageResult?>(null, assets, path, thumbnail) {
        value = null
        value = ImageResult(CourtImages.load(assets, path, if (thumbnail) 2 else 1))
    }
    val loaded = result ?: return
    val image = loaded.bitmap
    if (image == null) fallback()
    else Image(image.asImageBitmap(), label, modifier, contentScale = ContentScale.Fit)
}
