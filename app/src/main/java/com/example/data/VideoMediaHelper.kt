package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import android.util.Base64
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

data class EncodedVideo(
    val videoBase64: String,
    val thumbnailBase64: String?,
    val durationMs: Long,
)

object VideoMediaHelper {
    private const val MAX_VIDEO_BINARY_BYTES = 510_000
    private const val MAX_VIDEO_BASE64_CHARS = 700_000
    private const val MAX_THUMB_BYTES = 95_000

    fun createCameraVideoUri(context: Context): Uri {
        val dir = File(context.cacheDir, "camera_videos").apply { mkdirs() }
        val file = File(dir, "video_${System.currentTimeMillis()}.mp4")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
    }

    fun buildCaptureVideoIntent(outputUri: Uri): Intent =
        Intent(MediaStore.ACTION_VIDEO_CAPTURE).apply {
            putExtra(MediaStore.EXTRA_OUTPUT, outputUri)
            putExtra(MediaStore.EXTRA_VIDEO_QUALITY, 0)
            putExtra(MediaStore.EXTRA_DURATION_LIMIT, 12)
            putExtra(MediaStore.EXTRA_SIZE_LIMIT, 500_000L)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

    suspend fun encodeVideoClip(context: Context, uri: Uri): Result<EncodedVideo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Unable to open selected video.")
                require(rawBytes.isNotEmpty()) { "Selected video is empty." }
                require(rawBytes.size <= MAX_VIDEO_BINARY_BYTES) {
                    "Video is ${(rawBytes.size / 1024)} KB (limit 500 KB). Record a shorter clip or use an HTTPS video link for Reels."
                }
                val videoBase64 = Base64.encodeToString(rawBytes, Base64.NO_WRAP)
                require(videoBase64.length <= MAX_VIDEO_BASE64_CHARS) {
                    "Encoded video exceeds cloud message limit."
                }

                var durationMs = 3000L
                var thumbBase64: String? = null
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    val durStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    val parsedDur = durStr?.toLongOrNull() ?: 0L
                    if (parsedDur > 0L) {
                        durationMs = parsedDur.coerceAtMost(180_000L)
                    }
                    val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    if (frame != null) {
                        thumbBase64 = encodeThumbnail(frame)
                        frame.recycle()
                    }
                } catch (_: Exception) {
                    // Fallback duration & null thumbnail allowed
                } finally {
                    runCatching { retriever.release() }
                }

                EncodedVideo(
                    videoBase64 = videoBase64,
                    thumbnailBase64 = thumbBase64,
                    durationMs = durationMs.coerceIn(1L, 180_000L),
                )
            }
        }

    suspend fun resolvePlayableVideoFile(
        context: Context,
        cacheKey: String,
        videoBase64: String,
    ): File? = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = cacheKey.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val dir = File(context.cacheDir, "videos").apply { mkdirs() }
            val outFile = File(dir, "$safeName.mp4")
            if (!outFile.exists() || outFile.length() == 0L) {
                val bytes = Base64.decode(videoBase64, Base64.DEFAULT)
                FileOutputStream(outFile).use { it.write(bytes) }
            }
            outFile
        }.getOrNull()
    }

    private fun encodeThumbnail(bitmap: Bitmap): String? {
        val maxSide = maxOf(bitmap.width, bitmap.height).coerceAtLeast(1)
        val scaled = if (maxSide > 480) {
            val scale = 480f / maxSide.toFloat()
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true,
            )
        } else {
            bitmap
        }
        val out = ByteArrayOutputStream()
        var quality = 72
        var bytes: ByteArray
        do {
            out.reset()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            bytes = out.toByteArray()
            quality -= 15
        } while (bytes.size > MAX_THUMB_BYTES && quality >= 30)
        if (scaled !== bitmap) scaled.recycle()
        if (bytes.size > 110_000) return null
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }
}
