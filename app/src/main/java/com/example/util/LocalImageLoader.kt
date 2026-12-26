package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

/**
 * Lightweight local-only image loader replacing Coil/OkHttp.
 * Downsamples images to target dimensions, applies RGB_565 for opaque backdrops,
 * respects EXIF orientation for user photos, and caches decoded bitmaps in a bounded LruCache.
 */
object LocalImageLoader {

    private val maxCacheBytes: Int = run {
        val maxMem = Runtime.getRuntime().maxMemory().coerceAtLeast(16L * 1024L * 1024L)
        (maxMem / 10L).coerceIn(4L * 1024L * 1024L, 16L * 1024L * 1024L).toInt()
    }

    private val bitmapCache = object : LruCache<String, ImageBitmap>(maxCacheBytes) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            val bpp = if (value.config == androidx.compose.ui.graphics.ImageBitmapConfig.Rgb565) 2 else 4
            return (value.width * value.height * bpp).coerceAtLeast(1)
        }
    }

    fun clearCache() {
        bitmapCache.evictAll()
    }

    fun evictFile(path: String) {
        val snapshot = bitmapCache.snapshot()
        snapshot.keys.forEach { key ->
            if (key.startsWith("file:$path:")) {
                bitmapCache.remove(key)
            }
        }
    }

    suspend fun loadDrawable(
        context: Context,
        @DrawableRes resId: Int,
        maxWidth: Int,
        maxHeight: Int,
        preferRgb565: Boolean = true,
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        val key = "res:$resId:${maxWidth}x$maxHeight:$preferRgb565"
        bitmapCache.get(key)?.let { return@withContext it }

        val decoded = runCatching {
            val res = context.resources
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(res, resId, bounds)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxWidth, maxHeight)
                inPreferredConfig = if (preferRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeResource(res, resId, opts)?.asImageBitmap()
        }.getOrNull()

        if (decoded != null) {
            bitmapCache.put(key, decoded)
        }
        decoded
    }

    suspend fun loadFile(
        path: String,
        maxWidth: Int,
        maxHeight: Int,
        preferRgb565: Boolean = false,
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        val file = File(path)
        if (!file.exists() || !file.isFile) return@withContext null
        val stamp = file.lastModified()
        val key = "file:$path:$stamp:${maxWidth}x$maxHeight:$preferRgb565"
        bitmapCache.get(key)?.let { return@withContext it }

        val decoded = runCatching {
            decodeFileSampled(path, maxWidth, maxHeight, preferRgb565)?.asImageBitmap()
        }.getOrNull()

        if (decoded != null) {
            bitmapCache.put(key, decoded)
        }
        decoded
    }

    /**
     * Decodes, downsamples, EXIF-rotates, and compresses a user-selected image file so that
     * large camera photos don't waste internal storage or risk OOM on low-RAM TV boxes.
     */
    fun decodeAndSaveOptimized(
        sourceFile: File,
        destFile: File,
        maxWidth: Int,
        maxHeight: Int,
        jpegQuality: Int,
        usePng: Boolean = false,
    ): Boolean = runCatching {
        val bitmap = decodeFileSampled(
            path = sourceFile.absolutePath,
            maxWidth = maxWidth,
            maxHeight = maxHeight,
            preferRgb565 = !usePng,
        ) ?: return false

        destFile.parentFile?.mkdirs()
        val tempFile = File(destFile.parentFile, "${destFile.name}.tmp")
        FileOutputStream(tempFile).use { out ->
            val format = if (usePng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            bitmap.compress(format, jpegQuality, out)
        }
        bitmap.recycle()

        if (destFile.exists()) destFile.delete()
        val moved = tempFile.renameTo(destFile)
        if (!moved) {
            tempFile.copyTo(destFile, overwrite = true)
            tempFile.delete()
        }
        evictFile(destFile.absolutePath)
        true
    }.getOrDefault(false)

    private fun decodeFileSampled(
        path: String,
        maxWidth: Int,
        maxHeight: Int,
        preferRgb565: Boolean,
    ): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val opts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxWidth, maxHeight)
            inPreferredConfig = if (preferRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
        }
        val raw = BitmapFactory.decodeFile(path, opts) ?: return null
        val rotated = applyExifRotation(path, raw)
        return scaleDownIfNeeded(rotated, maxWidth, maxHeight)
    }

    private fun applyExifRotation(path: String, bitmap: Bitmap): Bitmap {
        val degrees = runCatching {
            when (ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        }.getOrDefault(0f)
        if (degrees == 0f) return bitmap

        val matrix = Matrix().apply { postRotate(degrees) }
        val rotated = runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrNull() ?: return bitmap
        if (rotated !== bitmap) bitmap.recycle()
        return rotated
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxWidth: Int, maxHeight: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxWidth && h <= maxHeight) return bitmap
        val ratio = minOf(maxWidth.toFloat() / w, maxHeight.toFloat() / h)
        val targetW = max(1, (w * ratio).toInt())
        val targetH = max(1, (h * ratio).toInt())
        val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        if (scaled !== bitmap) bitmap.recycle()
        return scaled
    }

    internal fun calculateInSampleSize(
        outWidth: Int,
        outHeight: Int,
        reqWidth: Int,
        reqHeight: Int,
    ): Int {
        var inSampleSize = 1
        if (outHeight > reqHeight || outWidth > reqWidth) {
            val halfHeight = outHeight / 2
            val halfWidth = outWidth / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }
}

@Composable
fun rememberLocalDrawableBitmap(
    @DrawableRes resId: Int,
    maxWidth: Int,
    maxHeight: Int,
    preferRgb565: Boolean = true,
): ImageBitmap? {
    val context = LocalContext.current.applicationContext
    var imageBitmap by remember(resId, maxWidth, maxHeight, preferRgb565) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(context, resId, maxWidth, maxHeight, preferRgb565) {
        imageBitmap = LocalImageLoader.loadDrawable(context, resId, maxWidth, maxHeight, preferRgb565)
    }
    return imageBitmap
}

@Composable
fun rememberLocalFileBitmap(
    path: String?,
    maxWidth: Int,
    maxHeight: Int,
    preferRgb565: Boolean = false,
): ImageBitmap? {
    var imageBitmap by remember(path, maxWidth, maxHeight, preferRgb565) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(path, maxWidth, maxHeight, preferRgb565) {
        imageBitmap = if (path.isNullOrBlank()) {
            null
        } else {
            LocalImageLoader.loadFile(path, maxWidth, maxHeight, preferRgb565)
        }
    }
    return imageBitmap
}
