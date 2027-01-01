package com.mgneg.tgsstudio.engine

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.zip.GZIPInputStream
import kotlin.math.abs
import kotlin.math.round

data class ImportedLayerInfo(
    val index: Int,
    val name: String,
    val type: Int,
    val hidden: Boolean
)

data class TgsValidationReport(
    val isTelegramValid: Boolean,
    val width: Int,
    val height: Int,
    val fps: Int,
    val frames: Int,
    val compressedBytes: Int,
    val issues: List<String>
)

data class ImportedTgsDocument(
    val fileName: String,
    val rawLottieJson: String,
    val layers: List<ImportedLayerInfo>,
    val paletteArgb: List<Long>,
    val colorFilter: TgsColorFilter = TgsColorFilter.ORIGINAL,
    val speedMultiplier: Float = 1.0f,
    val validation: TgsValidationReport
)

/**
 * Inspired by floze-the-genius/lottie-tgs-toolkit & Telegram bodymovin-extension spec:
 * Opens any existing .tgs (auto-gunzip) or Lottie .json file, validates all Telegram
 * sticker constraints, extracts its color palette for live recoloring, toggles/deletes
 * layers, adjusts playback speed, and applies PicsArt-style vector filters.
 */
object TgsInspectorAndEditor {

    fun loadFromStream(fileName: String, inputStream: InputStream): ImportedTgsDocument {
        val rawBytes = inputStream.readBytes()
        val jsonText = if (rawBytes.size >= 2 && rawBytes[0] == 0x1f.toByte() && rawBytes[1] == 0x8b.toByte()) {
            GZIPInputStream(ByteArrayInputStream(rawBytes)).bufferedReader(Charsets.UTF_8).use { it.readText() }
        } else {
            rawBytes.toString(Charsets.UTF_8)
        }
        return parseDocument(fileName.removeSuffix(".tgs").removeSuffix(".json"), jsonText)
    }

    fun parseDocument(
        fileName: String,
        jsonText: String,
        filter: TgsColorFilter = TgsColorFilter.ORIGINAL,
        speedMultiplier: Float = 1.0f
    ): ImportedTgsDocument {
        val root = JSONObject(jsonText)
        val layersArr = root.optJSONArray("layers") ?: JSONArray()
        val layers = mutableListOf<ImportedLayerInfo>()
        for (i in 0 until layersArr.length()) {
            val l = layersArr.optJSONObject(i) ?: continue
            layers.add(
                ImportedLayerInfo(
                    index = i,
                    name = l.optString("nm", "طبقة ${i + 1}"),
                    type = l.optInt("ty", 4),
                    hidden = l.optBoolean("hd", false)
                )
            )
        }

        val palette = linkedSetOf<Long>()
        collectColors(root, palette)

        val validation = validateLottieJson(jsonText)
        return ImportedTgsDocument(
            fileName = fileName,
            rawLottieJson = jsonText,
            layers = layers,
            paletteArgb = palette.toList().take(24),
            colorFilter = filter,
            speedMultiplier = speedMultiplier,
            validation = validation
        )
    }

    fun toggleImportedLayerVisibility(doc: ImportedTgsDocument, layerIndex: Int): ImportedTgsDocument {
        val root = JSONObject(doc.rawLottieJson)
        val layers = root.optJSONArray("layers") ?: return doc
        val target = layers.optJSONObject(layerIndex) ?: return doc
        target.put("hd", !target.optBoolean("hd", false))
        return parseDocument(doc.fileName, root.toString(), doc.colorFilter, doc.speedMultiplier)
    }

    fun deleteImportedLayer(doc: ImportedTgsDocument, layerIndex: Int): ImportedTgsDocument {
        val root = JSONObject(doc.rawLottieJson)
        val layers = root.optJSONArray("layers") ?: return doc
        val newArr = JSONArray()
        for (i in 0 until layers.length()) {
            if (i != layerIndex) newArr.put(layers.get(i))
        }
        root.put("layers", newArr)
        return parseDocument(doc.fileName, root.toString(), doc.colorFilter, doc.speedMultiplier)
    }

    fun replaceColor(doc: ImportedTgsDocument, oldArgb: Long, newArgb: Long): ImportedTgsDocument {
        val root = JSONObject(doc.rawLottieJson)
        val oldRgba = oldArgb.toLottieRgba()
        val newRgba = newArgb.toLottieRgba()
        replaceColorNode(root, oldRgba, newRgba)
        return parseDocument(doc.fileName, root.toString(), doc.colorFilter, doc.speedMultiplier)
    }

    fun applySpeedAndFilter(doc: ImportedTgsDocument): String {
        val filtered = LottieColorFilterEngine.applyFilterToJson(doc.rawLottieJson, doc.colorFilter)
        if (abs(doc.speedMultiplier - 1.0f) < 0.05f) return filtered
        return runCatching {
            val root = JSONObject(filtered)
            val baseFr = root.optDouble("fr", 60.0)
            val newFr = (baseFr * doc.speedMultiplier).coerceIn(30.0, 60.0)
            root.put("fr", round(newFr))
            root.toString()
        }.getOrDefault(filtered)
    }

    /**
     * Strict Telegram TGS validator based on Telegram bodymovin-extension rules.
     */
    fun validateLottieJson(jsonText: String): TgsValidationReport {
        val issues = mutableListOf<String>()
        val root = JSONObject(jsonText)
        val w = root.optInt("w", 0)
        val h = root.optInt("h", 0)
        val fr = root.optInt("fr", 0)
        val ip = root.optInt("ip", 0)
        val op = root.optInt("op", 0)
        val frames = op - ip

        if (w != 512 || h != 512) issues.add("الأبعاد ${w}×${h} (تليجرام يشترط 512×512)")
        if (fr != 30 && fr != 60) issues.add("معدل الإطارات $fr fps (المسموح 30 أو 60)")
        if (frames > 180) issues.add("عدد الفريمات $frames يتجاوز حد 180 فريم (3 ثواني)")

        val assets = root.optJSONArray("assets")
        if (assets != null && assets.length() > 0) {
            for (i in 0 until assets.length()) {
                val a = assets.optJSONObject(i)
                if (a != null && a.has("p")) {
                    issues.add("يحتوي على صور Raster مرفوضة في TGS")
                    break
                }
            }
        }

        val layers = root.optJSONArray("layers")
        if (layers != null) {
            for (i in 0 until layers.length()) {
                val l = layers.optJSONObject(i) ?: continue
                if (l.optInt("ty", -1) == 5) {
                    issues.add("يحتوي على طبقة نص (ty: 5) مرفوضة في rlottie")
                    break
                }
            }
        }

        val tgsBytes = TgsExporter.compressRawJson(jsonText)
        if (tgsBytes.size > TgsProject.MAX_TGS_BYTES) {
            issues.add("الحجم ${String.format("%.1f", tgsBytes.size / 1024.0)} KB يتجاوز حد 64 KB")
        }

        return TgsValidationReport(
            isTelegramValid = issues.isEmpty(),
            width = w,
            height = h,
            fps = fr,
            frames = frames,
            compressedBytes = tgsBytes.size,
            issues = issues
        )
    }

    private fun collectColors(node: Any?, out: MutableSet<Long>) {
        when (node) {
            is JSONObject -> {
                val ty = node.optString("ty", "")
                if ((ty == "fl" || ty == "st") && node.has("c")) {
                    val c = node.optJSONObject("c")
                    if (c != null && c.optInt("a", 0) == 0) {
                        val k = c.optJSONArray("k")
                        if (k != null && k.length() >= 3) {
                            val r = (k.optDouble(0, 0.0).coerceIn(0.0, 1.0) * 255).toInt()
                            val g = (k.optDouble(1, 0.0).coerceIn(0.0, 1.0) * 255).toInt()
                            val b = (k.optDouble(2, 0.0).coerceIn(0.0, 1.0) * 255).toInt()
                            val argb = (0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
                            out.add(argb)
                        }
                    }
                }
                val keys = node.keys()
                while (keys.hasNext()) collectColors(node.opt(keys.next()), out)
            }
            is JSONArray -> {
                for (i in 0 until node.length()) collectColors(node.opt(i), out)
            }
        }
    }

    private fun replaceColorNode(node: Any?, oldRgba: DoubleArray, newRgba: DoubleArray) {
        when (node) {
            is JSONObject -> {
                val ty = node.optString("ty", "")
                if ((ty == "fl" || ty == "st") && node.has("c")) {
                    val c = node.optJSONObject("c")
                    if (c != null && c.optInt("a", 0) == 0) {
                        val k = c.optJSONArray("k")
                        if (k != null && k.length() >= 3) {
                            val dr = abs(k.optDouble(0, 0.0) - oldRgba[0])
                            val dg = abs(k.optDouble(1, 0.0) - oldRgba[1])
                            val db = abs(k.optDouble(2, 0.0) - oldRgba[2])
                            if (dr < 0.04 && dg < 0.04 && db < 0.04) {
                                k.put(0, newRgba[0])
                                k.put(1, newRgba[1])
                                k.put(2, newRgba[2])
                            }
                        }
                    }
                }
                val keys = node.keys()
                while (keys.hasNext()) replaceColorNode(node.opt(keys.next()), oldRgba, newRgba)
            }
            is JSONArray -> {
                for (i in 0 until node.length()) replaceColorNode(node.opt(i), oldRgba, newRgba)
            }
        }
    }
}
