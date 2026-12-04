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
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

object ImageCompressor {
    private const val MAX_DIMENSION_PX = 720
    private const val INITIAL_JPEG_QUALITY = 65
    private const val MIN_JPEG_QUALITY = 30
    private const val MAX_BASE64_CHARS = 250_000
    private const val DECODED_CACHE_MAX_BYTES = 12 * 1024 * 1024

    private val decodedBytesCache = object : LruCache<String, ByteArray>(DECODED_CACHE_MAX_BYTES) {
        override fun sizeOf(key: String, value: ByteArray): Int = value.size.coerceAtLeast(1)
    }

    fun getCachedBytes(cacheKey: String): ByteArray? {
        if (cacheKey.isBlank()) return null
        return decodedBytesCache.get(cacheKey)
    }

    fun decodeBase64ToBytesCached(cacheKey: String, base64: String): ByteArray? {
        if (base64.isBlank()) return null
        val key = cacheKey.ifBlank {
            "b64_${base64.length}_${base64.take(24)}_${base64.takeLast(16)}"
        }
        decodedBytesCache.get(key)?.let { return it }
        val decoded = decodeBase64ToBytes(base64) ?: return null
        if (decoded.isNotEmpty() && decoded.size <= DECODED_CACHE_MAX_BYTES / 4) {
            decodedBytesCache.put(key, decoded)
        }
        return decoded
    }

    fun compressBitmapToBase64(bitmap: Bitmap): String {
        var current = scaleToMaxDimension(bitmap, MAX_DIMENSION_PX)
        var quality = INITIAL_JPEG_QUALITY
        var bytes: ByteArray

        while (true) {
            val outputStream = ByteArrayOutputStream()
            current.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
            bytes = outputStream.toByteArray()
            val estimatedBase64Len = ((bytes.size + 2) / 3) * 4
            if (estimatedBase64Len <= MAX_BASE64_CHARS) {
                break
            }
            if (quality > MIN_JPEG_QUALITY) {
                quality = (quality - 12).coerceAtLeast(MIN_JPEG_QUALITY)
            } else {
                val maxSide = maxOf(current.width, current.height)
                if (maxSide <= 360) break
                val nextTarget = (maxSide * 0.75f).roundToInt().coerceAtLeast(360)
                val scaledDown = scaleToMaxDimension(current, nextTarget)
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
        return try {
            val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val width = info.size.width
                    val height = info.size.height
                    val maxSide = maxOf(width, height)
                    if (maxSide > MAX_DIMENSION_PX && maxSide > 0) {
                        val ratio = MAX_DIMENSION_PX.toFloat() / maxSide.toFloat()
                        decoder.setTargetSize(
                            (width * ratio).roundToInt().coerceAtLeast(1),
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
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeResource(context.resources, resId, options)
        val sampleSize = calculateInSampleSize(
            rawWidth = options.outWidth,
            rawHeight = options.outHeight,
            reqMaxDimension = MAX_DIMENSION_PX
        )
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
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

    fun decodeBase64ToBitmap(base64: String): Bitmap? {
        val bytes = decodeBase64ToBytes(base64) ?: return null
        return try {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun decodeSampledUriBitmap(context: Context, uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val sampleSize = calculateInSampleSize(
            rawWidth = bounds.outWidth,
            rawHeight = bounds.outHeight,
            reqMaxDimension = MAX_DIMENSION_PX
        )
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }

    private fun scaleToMaxDimension(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val maxSide = maxOf(bitmap.width, bitmap.height)
        if (maxSide <= maxDimension || maxSide <= 0) return bitmap
        val ratio = maxDimension.toFloat() / maxSide.toFloat()
        val targetWidth = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetHeight = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }

    private fun calculateInSampleSize(
        rawWidth: Int,
        rawHeight: Int,
        reqMaxDimension: Int
    ): Int {
        var inSampleSize = 1
        val maxSide = maxOf(rawWidth, rawHeight)
        if (maxSide > reqMaxDimension) {
            val halfSide = maxSide / 2
            while (halfSide / inSampleSize >= reqMaxDimension) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
