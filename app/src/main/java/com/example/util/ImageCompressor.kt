package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ImageCompressor {
    const val HERO_BANNER_MAX_WIDTH_PX = 960
    private const val WEBP_INITIAL_QUALITY = 80
    private const val WEBP_MIN_QUALITY = 50
    private const val MAX_BASE64_CHARS = 240_000
    private const val DECODED_BITMAP_CACHE_MAX_BYTES = 24 * 1024 * 1024
    private const val MAX_DISK_CACHE_FILES = 60

    @Volatile
    private var diskCacheRoot: File? = null

    private val decodedBitmapCache = object : LruCache<String, ImageBitmap>(DECODED_BITMAP_CACHE_MAX_BYTES) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            return (value.width * value.height * 4).coerceAtLeast(1)
        }
    }

    fun initDiskCache(context: Context) {
        if (diskCacheRoot == null) {
            diskCacheRoot = File(context.applicationContext.cacheDir, "shop_photos_cache").apply {
                mkdirs()
            }
        }
    }

    fun jobPhotoCacheKey(jobId: String, base64: String): String {
        return "job_${jobId}_${base64.length}_${base64.hashCode()}"
    }

    suspend fun preCacheJobShopPhoto(
        jobId: String,
        base64: String,
        context: Context? = null
    ): ImageBitmap? {
        if (jobId.isBlank() || base64.isBlank()) return null
        if (context != null) initDiskCache(context)
        val key = jobPhotoCacheKey(jobId, base64)
        return withContext(Dispatchers.IO) {
            decodeBase64ToSampledImageBitmapCached(
                cacheKey = key,
                base64 = base64,
                maxWidthPx = HERO_BANNER_MAX_WIDTH_PX,
                context = context
            )
        }
    }

    fun getCachedImageBitmap(cacheKey: String): ImageBitmap? {
        if (cacheKey.isBlank()) return null
        return decodedBitmapCache.get(cacheKey)
    }

    fun decodeBase64ToSampledImageBitmapCached(
        cacheKey: String,
        base64: String,
        maxWidthPx: Int = HERO_BANNER_MAX_WIDTH_PX,
        context: Context? = null
    ): ImageBitmap? {
        if (base64.isBlank()) return null
        if (context != null) initDiskCache(context)
        val key = cacheKey.ifBlank {
            "b64_${base64.length}_${base64.hashCode()}"
        }
        decodedBitmapCache.get(key)?.let { return it }

        // Check persistent local disk cache first so repeat views avoid Base64 decoding
        val diskFile = diskFileForKey(key)
        val diskBytes = if (diskFile != null && diskFile.exists() && diskFile.length() > 0L) {
            runCatching { diskFile.readBytes() }.getOrNull()
        } else {
            null
        }

        val bytes = if (diskBytes != null && diskBytes.isNotEmpty()) {
            diskBytes
        } else {
            val decoded = decodeBase64ToBytes(base64) ?: return null
            if (decoded.isEmpty()) return null
            writeBytesToDiskCache(diskFile, decoded)
            decoded
        }

        val imageBitmap = decodeByteArraySampled(bytes, maxWidthPx) ?: return null
        val estimatedBytes = imageBitmap.width * imageBitmap.height * 4
        if (estimatedBytes <= DECODED_BITMAP_CACHE_MAX_BYTES / 3) {
            decodedBitmapCache.put(key, imageBitmap)
        }
        return imageBitmap
    }

    fun decodeDrawableToSampledImageBitmapCached(
        context: Context,
        @DrawableRes resId: Int,
        maxWidthPx: Int = HERO_BANNER_MAX_WIDTH_PX
    ): ImageBitmap? {
        initDiskCache(context)
        val key = "drawable_${resId}_$maxWidthPx"
        decodedBitmapCache.get(key)?.let { return it }

        val imageBitmap = try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, bounds)
            val rawW = bounds.outWidth
            if (rawW <= 0) return null

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSizeForWidth(rawW, maxWidthPx)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val sampled = BitmapFactory.decodeResource(context.resources, resId, decodeOpts)
                ?: return null
            val capped = scaleToMaxWidth(sampled, maxWidthPx)
            if (capped !== sampled) {
                sampled.recycle()
            }
            capped.asImageBitmap()
        } catch (_: Exception) {
            null
        } ?: return null

        val estimatedBytes = imageBitmap.width * imageBitmap.height * 4
        if (estimatedBytes <= DECODED_BITMAP_CACHE_MAX_BYTES / 3) {
            decodedBitmapCache.put(key, imageBitmap)
        }
        return imageBitmap
    }

    fun compressBitmapToBase64(bitmap: Bitmap): String {
        var current = scaleToMaxWidth(bitmap, HERO_BANNER_MAX_WIDTH_PX)
        var quality = WEBP_INITIAL_QUALITY
        var bytes: ByteArray
        val format = webpCompressFormat()

        while (true) {
            val outputStream = ByteArrayOutputStream()
            current.compress(format, quality, outputStream)
            bytes = outputStream.toByteArray()
            val estimatedBase64Len = ((bytes.size + 2) / 3) * 4
            if (estimatedBase64Len <= MAX_BASE64_CHARS) {
                break
            }
            if (quality > WEBP_MIN_QUALITY) {
                quality = (quality - 10).coerceAtLeast(WEBP_MIN_QUALITY)
            } else {
                val width = current.width
                if (width <= 540) break
                val nextWidth = (width * 0.8f).roundToInt().coerceAtLeast(540)
                val scaledDown = scaleToMaxWidth(current, nextWidth)
                if (current !== bitmap && current !== scaledDown) {
                    current.recycle()
                }
                current = scaledDown
            }
        }

        if (current !== bitmap) {
            current.recycle()
        }
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun compressUriToBase64(context: Context, uri: Uri): String? {
        initDiskCache(context)
        return try {
            val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val width = info.size.width
                    val height = info.size.height
                    if (width > HERO_BANNER_MAX_WIDTH_PX && width > 0) {
                        val ratio = HERO_BANNER_MAX_WIDTH_PX.toFloat() / width.toFloat()
                        decoder.setTargetSize(
                            HERO_BANNER_MAX_WIDTH_PX,
                            (height * ratio).roundToInt().coerceAtLeast(1)
                        )
                    }
                    decoder.isMutableRequired = false
                }
            } else {
                decodeSampledUriBitmap(context, uri)
            } ?: return null

            val encoded = compressBitmapToBase64(bitmap)
            bitmap.recycle()
            encoded
        } catch (_: Exception) {
            null
        }
    }

    fun compressDrawableToBase64(context: Context, @DrawableRes resId: Int): String {
        initDiskCache(context)
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeResource(context.resources, resId, options)
        val sampleSize = calculateInSampleSizeForWidth(
            rawWidth = options.outWidth,
            reqMaxWidth = HERO_BANNER_MAX_WIDTH_PX
        )
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bitmap = BitmapFactory.decodeResource(context.resources, resId, decodeOptions)
            ?: return ""
        val encoded = compressBitmapToBase64(bitmap)
        bitmap.recycle()
        return encoded
    }

    fun decodeBase64ToBytes(base64: String): ByteArray? {
        if (base64.isBlank()) return null
        return try {
            val clean = base64.substringAfter("base64,", base64)
            Base64.decode(clean, Base64.DEFAULT)
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeByteArraySampled(bytes: ByteArray, maxWidthPx: Int): ImageBitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val rawW = bounds.outWidth
            val rawH = bounds.outHeight
            if (rawW <= 0 || rawH <= 0) return null

            val sampleSize = calculateInSampleSizeForWidth(rawW, maxWidthPx)
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val sampled = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                ?: return null
            val capped = scaleToMaxWidth(sampled, maxWidthPx)
            if (capped !== sampled) {
                sampled.recycle()
            }
            capped.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    private fun diskFileForKey(key: String): File? {
        val dir = diskCacheRoot ?: return null
        val sanitized = key.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(96)
        return File(dir, "$sanitized.webp")
    }

    private fun writeBytesToDiskCache(targetFile: File?, bytes: ByteArray) {
        val file = targetFile ?: return
        runCatching {
            file.parentFile?.mkdirs()
            file.writeBytes(bytes)
            pruneDiskCacheIfNeeded(file.parentFile)
        }
    }

    private fun pruneDiskCacheIfNeeded(dir: File?) {
        val files = dir?.listFiles() ?: return
        if (files.size <= MAX_DISK_CACHE_FILES) return
        files.sortedBy { it.lastModified() }
            .take(files.size - MAX_DISK_CACHE_FILES)
            .forEach { it.delete() }
    }

    private fun webpCompressFormat(): Bitmap.CompressFormat {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
    }

    @Suppress("DEPRECATION")
    private fun decodeSampledUriBitmap(context: Context, uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val sampleSize = calculateInSampleSizeForWidth(
            rawWidth = bounds.outWidth,
            reqMaxWidth = HERO_BANNER_MAX_WIDTH_PX
        )
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }

    private fun scaleToMaxWidth(bitmap: Bitmap, maxWidthPx: Int): Bitmap {
        val width = bitmap.width
        if (width <= maxWidthPx || width <= 0) return bitmap
        val ratio = maxWidthPx.toFloat() / width.toFloat()
        val targetWidth = maxWidthPx
        val targetHeight = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }

    private fun calculateInSampleSizeForWidth(rawWidth: Int, reqMaxWidth: Int): Int {
        var inSampleSize = 1
        if (rawWidth > reqMaxWidth && reqMaxWidth > 0) {
            val halfWidth = rawWidth / 2
            while (halfWidth / inSampleSize >= reqMaxWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
