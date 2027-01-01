package com.mgneg.tgsstudio.engine

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.Deflater
import java.util.zip.GZIPOutputStream

data class TgsBuildResult(
    val lottieJson: String,
    val tgsBytes: ByteArray,
    val isValidForTelegram: Boolean,
    val validationMessage: String
)

data class ExportOutcome(
    val success: Boolean,
    val displayPath: String,
    val sizeBytes: Int,
    val error: String? = null
)

/**
 * Compresses Lottie JSON into Telegram .tgs (GZIP max compression),
 * validates Telegram limits (<= 64 KB), saves to Download/Tgs Telegram,
 * and supports direct sharing to Telegram (@Stickers).
 */
object TgsExporter {

    private const val SUBFOLDER = "Tgs Telegram"

    fun compressRawJson(json: String): ByteArray = gzipBestCompression(json.toByteArray(Charsets.UTF_8))

    fun compileAndValidate(project: TgsProject): TgsBuildResult {
        val json = LottieJsonBuilder.build(project)
        val gzBytes = TgradishNativeBridge.compressOptimal(json)
        val valid = gzBytes.size <= TgsProject.MAX_TGS_BYTES
        val kb = gzBytes.size / 1024.0
        val msg = if (valid) {
            String.format("جاهز لتليجرام (%.1f KB / 64 KB)", kb)
        } else {
            String.format("الحجم تجاوز حد تليجرام! (%.1f KB / 64 KB) — قلل عدد النقاط أو الطبقات", kb)
        }
        return TgsBuildResult(
            lottieJson = json,
            tgsBytes = gzBytes,
            isValidForTelegram = valid,
            validationMessage = msg
        )
    }

    /**
     * Saves the compiled .tgs file to Download/Tgs Telegram/<fileName>.tgs
     * Uses MediaStore.Downloads on Android 10+ (no storage permission needed).
     */
    fun saveToDownloads(context: Context, projectName: String, tgsBytes: ByteArray): ExportOutcome {
        val safeName = sanitizeFileName(projectName) + ".tgs"

        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/x-tgsticker")
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$SUBFOLDER")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("تعذر إنشاء الملف في مجلد التنزيلات")

                resolver.openOutputStream(uri)?.use { out ->
                    out.write(tgsBytes)
                } ?: error("تعذر فتح مجرى الكتابة")

                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)

                ExportOutcome(
                    success = true,
                    displayPath = "Download/$SUBFOLDER/$safeName",
                    sizeBytes = tgsBytes.size
                )
            } else {
                @Suppress("DEPRECATION")
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val targetDir = File(downloadsDir, SUBFOLDER).apply { mkdirs() }
                val outFile = File(targetDir, safeName)
                FileOutputStream(outFile).use { it.write(tgsBytes) }

                ExportOutcome(
                    success = true,
                    displayPath = "Download/$SUBFOLDER/$safeName",
                    sizeBytes = tgsBytes.size
                )
            }
        }.getOrElse { err ->
            ExportOutcome(
                success = false,
                displayPath = "",
                sizeBytes = tgsBytes.size,
                error = err.localizedMessage ?: "خطأ غير متوقع أثناء الحفظ"
            )
        }
    }

    /**
     * Shares the .tgs file directly via Android Share Sheet (e.g. to Telegram @Stickers).
     */
    fun shareTgsFile(context: Context, projectName: String, tgsBytes: ByteArray) {
        val safeName = sanitizeFileName(projectName) + ".tgs"
        val shareDir = File(context.cacheDir, "tgs_share").apply { mkdirs() }
        val file = File(shareDir, safeName)
        FileOutputStream(file).use { it.write(tgsBytes) }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة ملف TGS إلى تليجرام"))
    }

    private fun gzipBestCompression(data: ByteArray): ByteArray {
        val bos = ByteArrayOutputStream()
        object : GZIPOutputStream(bos) {
            init {
                def.setLevel(Deflater.BEST_COMPRESSION)
            }
        }.use { gz ->
            gz.write(data)
        }
        return bos.toByteArray()
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-\\u0600-\\u06FF]+"), "_")
        return cleaned.ifBlank { "tgs_sticker_${System.currentTimeMillis() / 1000}" }
    }
}
