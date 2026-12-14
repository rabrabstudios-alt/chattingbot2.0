package com.example.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class ApkExportInfo(
    val versionName: String,
    val versionCode: Long,
    val sizeBytes: Long,
    val formattedSize: String,
    val fileName: String,
)

object AppShareHelper {
    fun getApkInfo(context: Context): ApkExportInfo {
        val appContext = context.applicationContext
        val sourceFile = File(appContext.applicationInfo.sourceDir)
        val sizeBytes = if (sourceFile.exists()) sourceFile.length() else 0L
        val pkgInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.packageManager.getPackageInfo(
                    appContext.packageName,
                    PackageManager.PackageInfoFlags.of(0L),
                )
            } else {
                @Suppress("DEPRECATION")
                appContext.packageManager.getPackageInfo(appContext.packageName, 0)
            }
        }.getOrNull()
        val versionName = pkgInfo?.versionName ?: "1.0"
        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo?.longVersionCode ?: 1L
        } else {
            @Suppress("DEPRECATION")
            pkgInfo?.versionCode?.toLong() ?: 1L
        }
        return ApkExportInfo(
            versionName = versionName,
            versionCode = versionCode,
            sizeBytes = sizeBytes,
            formattedSize = formatFileSize(sizeBytes),
            fileName = "ChattingBot-v${versionName.replace(" ", "_")}.apk",
        )
    }

    suspend fun saveApkToUri(context: Context, destinationUri: Uri): Result<Long> =
        withContext(Dispatchers.IO) {
            runCatching {
                val sourceFile = File(context.applicationContext.applicationInfo.sourceDir)
                require(sourceFile.exists() && sourceFile.canRead()) {
                    "Installed APK package could not be read on this device."
                }
                context.applicationContext.contentResolver.openOutputStream(destinationUri)?.use { out ->
                    sourceFile.inputStream().use { input ->
                        input.copyTo(out, bufferSize = 64 * 1024)
                    }
                    out.flush()
                } ?: error("Unable to open destination file for saving APK.")
                sourceFile.length()
            }
        }

    suspend fun shareApkFile(context: Context): Result<Unit> {
        val apkUri = withContext(Dispatchers.IO) {
            runCatching {
                val appContext = context.applicationContext
                val info = getApkInfo(appContext)
                val sourceFile = File(appContext.applicationInfo.sourceDir)
                require(sourceFile.exists() && sourceFile.canRead()) {
                    "APK source file is unavailable."
                }
                val cacheDir = File(appContext.cacheDir, "shared_apks").apply { mkdirs() }
                cacheDir.listFiles()?.forEach { old ->
                    if (old.name != info.fileName) old.delete()
                }
                val targetFile = File(cacheDir, info.fileName)
                if (!targetFile.exists() || targetFile.length() != sourceFile.length()) {
                    sourceFile.copyTo(targetFile, overwrite = true)
                }
                FileProvider.getUriForFile(
                    appContext,
                    "${appContext.packageName}.fileprovider",
                    targetFile,
                )
            }
        }

        return apkUri.fold(
            onSuccess = { uri ->
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/vnd.android.package-archive"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "Chatting Bot Android App (APK)")
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "Install Chatting Bot for Gemini AI chat, HD voice/video calls over SIM & Wi-Fi, Status & Reels!",
                    )
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(shareIntent, "Share Chatting Bot APK").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                try {
                    context.startActivity(chooser)
                    Result.success(Unit)
                } catch (_: ActivityNotFoundException) {
                    Result.failure(IllegalStateException("No app available to share the APK file."))
                }
            },
            onFailure = { err -> Result.failure(err) },
        )
    }

    private fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "Unknown size"
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) {
            String.format(Locale.US, "%.1f MB", mb)
        } else {
            val kb = (bytes / 1024L).coerceAtLeast(1L)
            "$kb KB"
        }
    }
}
