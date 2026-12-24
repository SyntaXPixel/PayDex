package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.camera.core.ImageProxy
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import java.util.EnumMap

/**
 * Lightweight offline QR decoder powered by ZXing core.
 * Decodes both live CameraX YUV frames and gallery images (including dense/inverted Paytm/UPI QRs).
 */
object QrDecoder {

    private val hints = EnumMap<DecodeHintType, Any>(DecodeHintType::class.java).apply {
        put(DecodeHintType.POSSIBLE_FORMATS, listOf(BarcodeFormat.QR_CODE))
        put(DecodeHintType.TRY_HARDER, true)
        put(DecodeHintType.CHARACTER_SET, "UTF-8")
    }

    private fun newReader(): MultiFormatReader = MultiFormatReader().apply {
        setHints(hints)
    }

    fun decodeImageProxy(image: ImageProxy): String? {
        val plane = image.planes.firstOrNull() ?: return null
        val buffer = plane.buffer
        val rowStride = plane.rowStride
        val width = image.width
        val height = image.height
        if (width <= 0 || height <= 0) return null

        // Copy Y luminance plane respecting rowStride
        val data = ByteArray(width * height)
        val duplicate = buffer.duplicate()
        duplicate.rewind()
        val rowBuffer = ByteArray(rowStride)
        for (row in 0 until height) {
            val remaining = duplicate.remaining()
            if (remaining <= 0) break
            val copyLen = minOf(rowStride, remaining)
            duplicate.get(rowBuffer, 0, copyLen)
            System.arraycopy(rowBuffer, 0, data, row * width, minOf(width, copyLen))
        }

        // Try upright first, then rotated 90 degrees (portrait CameraX frames)
        val reader = newReader()
        return decodeYuv(reader, data, width, height)
            ?: decodeYuv(reader, rotate90(data, width, height), height, width)
    }

    private fun decodeYuv(
        reader: MultiFormatReader,
        yuv: ByteArray,
        width: Int,
        height: Int
    ): String? {
        val source = PlanarYUVLuminanceSource(
            yuv, width, height, 0, 0, width, height, false
        )
        return tryDecodeSource(reader, source)
    }

    fun decodeBitmap(bitmap: Bitmap): String? {
        val reader = newReader()
        // 1. Try full/scaled bitmap
        val scaled = scaleDownIfHuge(bitmap, 1600)
        val direct = decodeRgbBitmap(reader, scaled)
        if (direct != null) {
            if (scaled !== bitmap) scaled.recycle()
            return direct
        }

        // 2. Try padded copy (helps QRs printed edge-to-edge without quiet zone)
        val padded = addWhiteBorder(scaled, 40)
        val paddedRes = decodeRgbBitmap(reader, padded)
        padded.recycle()
        if (paddedRes != null) {
            if (scaled !== bitmap) scaled.recycle()
            return paddedRes
        }

        // 3. Try center crop (helps screenshots where QR sits inside a poster/card)
        val cropSize = (minOf(scaled.width, scaled.height) * 0.72f).toInt().coerceAtLeast(100)
        val left = ((scaled.width - cropSize) / 2).coerceAtLeast(0)
        val top = ((scaled.height - cropSize) / 2).coerceAtLeast(0)
        val cropped = Bitmap.createBitmap(scaled, left, top, cropSize, cropSize)
        val cropRes = decodeRgbBitmap(reader, cropped)
        cropped.recycle()
        if (scaled !== bitmap) scaled.recycle()
        return cropRes
    }

    fun decodeUri(context: Context, uri: Uri): String? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        var sampleSize = 1
        val maxSide = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
        while (maxSide / sampleSize > 2048) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        return try {
            decodeBitmap(bitmap)
        } finally {
            bitmap.recycle()
        }
    }

    private fun decodeRgbBitmap(reader: MultiFormatReader, bitmap: Bitmap): String? {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val source = RGBLuminanceSource(width, height, pixels)
        return tryDecodeSource(reader, source)
    }

    private fun tryDecodeSource(
        reader: MultiFormatReader,
        source: com.google.zxing.LuminanceSource
    ): String? {
        val candidates = listOf(
            BinaryBitmap(HybridBinarizer(source)),
            BinaryBitmap(GlobalHistogramBinarizer(source)),
            BinaryBitmap(HybridBinarizer(source.invert()))
        )
        for (candidate in candidates) {
            try {
                val result = reader.decodeWithState(candidate)
                val text = result?.text?.trim().orEmpty()
                if (text.isNotEmpty()) return text
            } catch (_: NotFoundException) {
            } catch (_: Exception) {
            } finally {
                reader.reset()
            }
        }
        return null
    }

    private fun rotate90(src: ByteArray, width: Int, height: Int): ByteArray {
        val dst = ByteArray(src.size)
        for (y in 0 until height) {
            for (x in 0 until width) {
                dst[x * height + (height - y - 1)] = src[y * width + x]
            }
        }
        return dst
    }

    private fun scaleDownIfHuge(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val largest = maxOf(w, h)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        return Bitmap.createScaledBitmap(
            bitmap,
            (w * ratio).toInt().coerceAtLeast(1),
            (h * ratio).toInt().coerceAtLeast(1),
            true
        )
    }

    private fun addWhiteBorder(bitmap: Bitmap, borderPx: Int): Bitmap {
        val out = Bitmap.createBitmap(
            bitmap.width + borderPx * 2,
            bitmap.height + borderPx * 2,
            Bitmap.Config.ARGB_8888
        )
        val canvas = android.graphics.Canvas(out)
        canvas.drawColor(android.graphics.Color.WHITE)
        canvas.drawBitmap(bitmap, borderPx.toFloat(), borderPx.toFloat(), null)
        return out
    }
}
