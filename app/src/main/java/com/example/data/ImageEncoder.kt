package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

object ImageEncoder {
    private const val MAX_DIMENSION_PX = 720
    private const val MAX_JPEG_BYTES = 165_000

    fun createCameraPhotoUri(context: Context): Uri {
        val photosDir = File(context.cacheDir, "camera_photos").apply { mkdirs() }
        val photoFile = File(photosDir, "photo_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile,
        )
    }

    suspend fun compressAndEncodePhoto(
        context: Context,
        uri: Uri,
        dataSaver: Boolean = false,
    ): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val maxDimensionPx = if (dataSaver) 520 else MAX_DIMENSION_PX
                val maxJpegBytes = if (dataSaver) 85_000 else MAX_JPEG_BYTES
                val resolver = context.contentResolver

                // 1. Read bounds only
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                } ?: error("Unable to open captured photo.")

                val rawWidth = boundsOpts.outWidth
                val rawHeight = boundsOpts.outHeight
                require(rawWidth > 0 && rawHeight > 0) { "Captured photo is empty or corrupted." }

                // 2. Compute power-of-2 sample size
                var sampleSize = 1
                while ((rawWidth / sampleSize) > maxDimensionPx * 2 ||
                    (rawHeight / sampleSize) > maxDimensionPx * 2
                ) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: error("Failed to decode captured photo.")

                // 3. Apply EXIF orientation
                val orientation = runCatching {
                    resolver.openInputStream(uri)?.use { stream ->
                        ExifInterface(stream).getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL,
                        )
                    } ?: ExifInterface.ORIENTATION_NORMAL
                }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

                val oriented = rotateIfNeeded(decoded, orientation)
                if (oriented !== decoded) decoded.recycle()

                // 4. Scale down proportionally to <= maxDimensionPx
                val maxSide = max(oriented.width, oriented.height)
                val scaled = if (maxSide > maxDimensionPx) {
                    val scale = maxDimensionPx.toFloat() / maxSide.toFloat()
                    val targetW = (oriented.width * scale).roundToInt().coerceAtLeast(1)
                    val targetH = (oriented.height * scale).roundToInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(oriented, targetW, targetH, true).also {
                        if (it !== oriented) oriented.recycle()
                    }
                } else {
                    oriented
                }

                // 5. Compress JPEG iteratively under maxJpegBytes
                val out = ByteArrayOutputStream()
                var quality = if (dataSaver) 68 else 78
                var bytes: ByteArray
                do {
                    out.reset()
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    bytes = out.toByteArray()
                    quality -= 13
                } while (bytes.size > maxJpegBytes && quality >= 30)

                scaled.recycle()
                require(bytes.size <= 190_000) { "Photo is too large to send in chat." }
                Base64.encodeToString(bytes, Base64.NO_WRAP)
            }
        }

    fun decodeBase64ToBitmap(base64: String): Bitmap? =
        try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }

    private fun rotateIfNeeded(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
