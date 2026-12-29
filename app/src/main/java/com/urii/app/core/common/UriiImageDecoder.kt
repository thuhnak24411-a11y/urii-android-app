package com.urii.app.core.common

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.core.graphics.scale
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.ByteBuffer

/**
 * Reliable single-pass URI bitmap decoder supporting:
 * - Android Photo Picker & Xiaomi/MIUI/Google Photos single-pass content URIs
 * - HEIC/HEIF/WebP/PNG/JPEG formats + automatic EXIF orientation (API 28+)
 * - Always returns a software ARGB_8888 bitmap safe for getPixel(), scaling, and compression
 */
object UriiImageDecoder {

    fun decodeSoftwareBitmap(context: Context, uri: Uri, maxEdge: Int = 1600): Bitmap {
        val resolver = context.contentResolver

        // Read bytes once so fallback decoding never fails on single-pass ContentProvider streams
        val rawBytes = try {
            resolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var read = input.read(buf)
                while (read != -1) {
                    out.write(buf, 0, read)
                    read = input.read(buf)
                }
                out.toByteArray()
            }
        } catch (_: Exception) {
            null
        }

        if (rawBytes == null || rawBytes.isEmpty()) {
            // Last resort on API 28+: let ImageDecoder open the URI directly
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                return try {
                    val src = ImageDecoder.createSource(resolver, uri)
                    decodeWithImageDecoder(src, maxEdge)
                } catch (e: Throwable) {
                    throw IOException("Không đọc được file ảnh đã chọn. Hãy chọn ảnh khác từ thư viện.", e)
                }
            }
            throw IOException("Không đọc được file ảnh đã chọn. Hãy chọn ảnh khác từ thư viện.")
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val src = ImageDecoder.createSource(ByteBuffer.wrap(rawBytes))
                return decodeWithImageDecoder(src, maxEdge)
            } catch (_: Throwable) {
                // Fall back to BitmapFactory on the already-read byte array
            }
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IOException("Định dạng ảnh không được hỗ trợ hoặc file ảnh bị lỗi.")
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxEdge * 2 || bounds.outHeight / sampleSize > maxEdge * 2) {
            sampleSize *= 2
        }
        val decoded = BitmapFactory.decodeByteArray(
            rawBytes,
            0,
            rawBytes.size,
            BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
        ) ?: throw IOException("Không giải mã được file ảnh đã chọn.")

        return scaleDownAndEnsureSoftware(decoded, maxEdge)
    }

    private fun decodeWithImageDecoder(source: ImageDecoder.Source, maxEdge: Int): Bitmap {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = false
                val w = info.size.width
                val h = info.size.height
                val largest = maxOf(w, h)
                if (largest > maxEdge && largest > 0) {
                    val scale = maxEdge.toFloat() / largest.toFloat()
                    decoder.setTargetSize(
                        (w * scale).toInt().coerceAtLeast(1),
                        (h * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
            return if (bitmap.config != Bitmap.Config.ARGB_8888) {
                bitmap.copy(Bitmap.Config.ARGB_8888, false).also { bitmap.recycle() }
            } else {
                bitmap
            }
        }
        throw IllegalStateException("ImageDecoder requires API 28+")
    }

    private fun scaleDownAndEnsureSoftware(decoded: Bitmap, maxEdge: Int): Bitmap {
        val largest = maxOf(decoded.width, decoded.height).coerceAtLeast(1)
        val scaled = if (largest > maxEdge) {
            val scale = maxEdge.toFloat() / largest.toFloat()
            val nw = (decoded.width * scale).toInt().coerceAtLeast(1)
            val nh = (decoded.height * scale).toInt().coerceAtLeast(1)
            decoded.scale(nw, nh, true).also {
                if (it != decoded) decoded.recycle()
            }
        } else {
            decoded
        }
        return if (scaled.config != Bitmap.Config.ARGB_8888) {
            scaled.copy(Bitmap.Config.ARGB_8888, false).also { scaled.recycle() }
        } else {
            scaled
        }
    }
}
