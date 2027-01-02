package com.mgneg.tgsstudio.engine

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.Deflater
import java.util.zip.GZIPOutputStream

data class TgsBuildResult(
    val lottieJson: String,
    val tgsBytes: ByteArray,
    val isValidForTelegram: Boolean,
    val validationMessageAr: String,
    val validationMessageEn: String
) {
    fun validationMessage(isArabic: Boolean): String =
        if (isArabic) validationMessageAr else validationMessageEn
}

data class ExportOutcome(
    val success: Boolean,
    val displayPath: String,
    val sizeBytes: Int,
    val error: String? = null
)

/**
 * Compresses Lottie JSON into Telegram .tgs (Zopfli / GZIP max compression),
 * validates Telegram limits (<= 64 KB), saves to Download/Tgs Telegram on Android 15+,
 * and supports exporting raw Lottie .json or sharing directly to Telegram (@Stickers).
 */
object TgsExporter {

    private const val SUBFOLDER = "Tgs Telegram"

    fun compressRawJson(json: String): ByteArray = gzipBestCompression(json.toByteArray(Charsets.UTF_8))

    fun compileAndValidate(project: TgsProject): TgsBuildResult {
        val json = LottieJsonBuilder.build(project)
        val gzBytes = TgradishNativeBridge.compressOptimal(json)
        val valid = gzBytes.size <= TgsProject.MAX_TGS_BYTES
        val kbStr = String.format(Locale.US, "%.1f", gzBytes.size / 1024.0)
        val msgAr = if (valid) {
            "جاهز لتليجرام ($kbStr KB / 64 KB)"
        } else {
            "الحجم تجاوز حد تليجرام! ($kbStr KB / 64 KB) — استخدم زر الضغط الذكي أو قلل الطبقات"
        }
        val msgEn = if (valid) {
            "Telegram Ready ($kbStr KB / 64 KB)"
        } else {
            "Exceeds 64 KB Telegram limit! ($kbStr KB / 64 KB) — Use Smart Shrink or reduce layers"
        }
        return TgsBuildResult(
            lottieJson = json,
            tgsBytes = gzBytes,
            isValidForTelegram = valid,
            validationMessageAr = msgAr,
            validationMessageEn = msgEn
        )
    }

    /**
     * Saves the compiled .tgs file to Download/Tgs Telegram/<fileName>.tgs via MediaStore (Android 15+).
     */
    fun saveToDownloads(context: Context, projectName: String, tgsBytes: ByteArray): ExportOutcome {
        return saveBytesToDownloads(
            context = context,
            fileName = sanitizeFileName(projectName) + ".tgs",
            mimeType = "application/x-tgsticker",
            bytes = tgsBytes
        )
    }

    /**
     * Saves raw Lottie .json to Download/Tgs Telegram/<fileName>.json for After Effects / Web reuse.
     */
    fun saveJsonToDownloads(context: Context, projectName: String, lottieJson: String): ExportOutcome {
        val bytes = lottieJson.toByteArray(Charsets.UTF_8)
        return saveBytesToDownloads(
            context = context,
            fileName = sanitizeFileName(projectName) + ".json",
            mimeType = "application/json",
            bytes = bytes
        )
    }

    private fun saveBytesToDownloads(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): ExportOutcome {
        return runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$SUBFOLDER")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Failed to create MediaStore entry")

            resolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
            } ?: error("Failed to open output stream")

            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)

            ExportOutcome(
                success = true,
                displayPath = "Download/$SUBFOLDER/$fileName",
                sizeBytes = bytes.size
            )
        }.getOrElse { err ->
            ExportOutcome(
                success = false,
                displayPath = "",
                sizeBytes = bytes.size,
                error = err.localizedMessage ?: "Unexpected export error"
            )
        }
    }

    /**
     * Shares the .tgs file directly via Android Share Sheet (e.g. to Telegram @Stickers).
     */
    fun shareTgsFile(context: Context, projectName: String, tgsBytes: ByteArray, chooserTitle: String = "Share TGS") {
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
            type = "application/x-tgsticker"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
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
