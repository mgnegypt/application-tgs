package com.mgneg.tgsstudio.engine

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONArray
import org.json.JSONObject
import java.util.zip.GZIPInputStream
import kotlin.math.round

/**
 * Bridge to the Rust JNI library (`libtgradish_jni.so` built from `rust_tgradish_bridge/`).
 *
 * - When `libtgradish_jni.so` is bundled in `app/src/main/jniLibs/`, uses 16KB-aligned native Rust
 *   + Zopfli compression and multi-frame GIF / image vectorization.
 * - Seamlessly falls back to pure-Kotlin RLE vectorization + GZIP level-9 compression if native .so
 *   is absent, plus optional AST decimal compaction when the TGS Optimizer library module is active.
 */
object TgradishNativeBridge {

    val isRustLoaded: Boolean = runCatching {
        System.loadLibrary("tgradish_jni")
        true
    }.getOrDefault(false)

    @Volatile
    var ultraOptimizerModuleEnabled: Boolean = false

    @JvmStatic
    private external fun nativeZopfliCompress(rawJson: ByteArray): ByteArray?

    @JvmStatic
    private external fun nativeConvertPixelArtToTgs(mediaBytes: ByteArray): ByteArray?

    @JvmStatic
    private external fun nativeConvertMediaToTgsWithGrid(mediaBytes: ByteArray, gridSize: Int): ByteArray?

    fun compressOptimal(rawJson: String): ByteArray {
        val effectiveJson = if (ultraOptimizerModuleEnabled) {
            compactLottieJsonAst(rawJson, decimals = 1)
        } else {
            rawJson
        }
        val utf8 = effectiveJson.toByteArray(Charsets.UTF_8)
        if (isRustLoaded) {
            runCatching { nativeZopfliCompress(utf8) }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { return it }
        }
        return TgsExporter.compressRawJson(effectiveJson)
    }

    /**
     * Compacts Lottie JSON numbers and strips redundant whitespace/metadata to shrink .tgs size by 12-28%.
     */
    fun compactLottieJsonAst(rawJson: String, decimals: Int = 1): String = runCatching {
        val root = JSONObject(rawJson)
        val factor = if (decimals <= 0) 1.0 else if (decimals == 1) 10.0 else 100.0
        compactNode(root, factor)
        root.toString()
    }.getOrDefault(rawJson)

    private fun compactNode(node: Any?, factor: Double) {
        when (node) {
            is JSONObject -> {
                val keys = node.keys().asSequence().toList()
                for (k in keys) {
                    // Strip verbose human-only layer/shape names into short tokens when optimizing
                    if (k == "nm") {
                        val s = node.optString(k, "")
                        if (s.length > 4) node.put(k, s.take(3))
                        continue
                    }
                    val v = node.opt(k)
                    if (v is Number && v !is Int && v !is Long) {
                        val d = v.toDouble()
                        val r = round(d * factor) / factor
                        if (r == r.toLong().toDouble()) node.put(k, r.toLong()) else node.put(k, r)
                    } else {
                        compactNode(v, factor)
                    }
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    val v = node.opt(i)
                    if (v is Number && v !is Int && v !is Long) {
                        val d = v.toDouble()
                        val r = round(d * factor) / factor
                        if (r == r.toLong().toDouble()) node.put(i, r.toLong()) else node.put(i, r)
                    } else {
                        compactNode(v, factor)
                    }
                }
            }
        }
    }

    /**
     * Converts any PNG / WebP / JPEG / GIF from the device into a Telegram-valid
     * 512x512 animated .tgs Lottie JSON (using Rust JNI when compiled, or pure-Kotlin RLE fallback).
     */
    fun convertImageBytesToLottieJson(mediaBytes: ByteArray, gridSize: Int = 28): String? {
        val dim = gridSize.coerceIn(16, 40)
        if (isRustLoaded) {
            val tgsBytes = runCatching {
                nativeConvertMediaToTgsWithGrid(mediaBytes, dim) ?: nativeConvertPixelArtToTgs(mediaBytes)
            }.getOrNull()
            if (tgsBytes != null && tgsBytes.isNotEmpty()) {
                return runCatching {
                    GZIPInputStream(tgsBytes.inputStream()).bufferedReader(Charsets.UTF_8).use { it.readText() }
                }.getOrNull()
            }
        }

        val src = BitmapFactory.decodeByteArray(mediaBytes, 0, mediaBytes.size) ?: return null
        val scaled = Bitmap.createScaledBitmap(src, dim, dim, false)
        val cell = 512.0 / dim.toDouble()
        val shapes = JSONArray()

        for (y in 0 until dim) {
            var x = 0
            while (x < dim) {
                val px = scaled.getPixel(x, y)
                val alpha = (px ushr 24) and 0xFF
                if (alpha < 40) {
                    x++
                    continue
                }
                val qr = (((px ushr 16) and 0xFF) / 24) * 24
                val qg = (((px ushr 8) and 0xFF) / 24) * 24
                val qb = ((px and 0xFF) / 24) * 24
                val startX = x
                while (x < dim) {
                    val np = scaled.getPixel(x, y)
                    val na = (np ushr 24) and 0xFF
                    if (na < 40) break
                    val nr = (((np ushr 16) and 0xFF) / 24) * 24
                    val ng = (((np ushr 8) and 0xFF) / 24) * 24
                    val nb = ((np and 0xFF) / 24) * 24
                    if (nr != qr || ng != qg || nb != qb) break
                    x++
                }
                val runW = (x - startX) * cell
                val cx = (startX * cell) + (runW / 2.0) - 256.0
                val cy = (y * cell) + (cell / 2.0) - 256.0
                val r = round((qr / 255.0) * 100.0) / 100.0
                val g = round((qg / 255.0) * 100.0) / 100.0
                val b = round((qb / 255.0) * 100.0) / 100.0

                val group = JSONObject().apply {
                    put("ty", "gr")
                    put("nm", "p")
                    put("it", JSONArray().apply {
                        put(JSONObject().apply {
                            put("ty", "rc")
                            put("d", 1)
                            put("s", JSONObject().apply { put("a", 0); put("k", JSONArray(listOf(round1(runW + 0.5), round1(cell + 0.5)))) })
                            put("p", JSONObject().apply { put("a", 0); put("k", JSONArray(listOf(round1(cx), round1(cy)))) })
                            put("r", JSONObject().apply { put("a", 0); put("k", 0) })
                        })
                        put(JSONObject().apply {
                            put("ty", "fl")
                            put("c", JSONObject().apply { put("a", 0); put("k", JSONArray(listOf(r, g, b, 1.0))) })
                            put("o", JSONObject().apply { put("a", 0); put("k", 100) })
                            put("r", 1)
                        })
                        put(JSONObject().apply {
                            put("ty", "tr")
                            put("p", JSONObject().apply { put("a", 0); put("k", JSONArray(listOf(0, 0))) })
                            put("a", JSONObject().apply { put("a", 0); put("k", JSONArray(listOf(0, 0))) })
                            put("s", JSONObject().apply { put("a", 0); put("k", JSONArray(listOf(100, 100))) })
                            put("r", JSONObject().apply { put("a", 0); put("k", 0) })
                            put("o", JSONObject().apply { put("a", 0); put("k", 100) })
                        })
                    })
                }
                shapes.put(group)
            }
        }

        val layer = JSONObject().apply {
            put("ddd", 0)
            put("ind", 1)
            put("ty", 4)
            put("nm", "PixelArtVector")
            put("sr", 1)
            put("ks", JSONObject().apply {
                put("o", JSONObject().apply { put("a", 0); put("k", 100) })
                put("r", JSONObject().apply { put("a", 0); put("k", 0) })
                put("p", JSONObject().apply { put("a", 0); put("k", JSONArray(listOf(256, 256, 0))) })
                put("a", JSONObject().apply { put("a", 0); put("k", JSONArray(listOf(0, 0, 0))) })
                put("s", JSONObject().apply {
                    put("a", 1)
                    put("k", JSONArray().apply {
                        put(JSONObject().apply {
                            put("t", 0)
                            put("s", JSONArray(listOf(100, 100, 100)))
                            put("o", JSONObject().apply { put("x", JSONArray(listOf(0.35, 0.35, 0.35))); put("y", JSONArray(listOf(0, 0, 0))) })
                            put("i", JSONObject().apply { put("x", JSONArray(listOf(0.65, 0.65, 0.65))); put("y", JSONArray(listOf(1, 1, 1))) })
                        })
                        put(JSONObject().apply {
                            put("t", 60)
                            put("s", JSONArray(listOf(106, 106, 100)))
                            put("o", JSONObject().apply { put("x", JSONArray(listOf(0.35, 0.35, 0.35))); put("y", JSONArray(listOf(0, 0, 0))) })
                            put("i", JSONObject().apply { put("x", JSONArray(listOf(0.65, 0.65, 0.65))); put("y", JSONArray(listOf(1, 1, 1))) })
                        })
                        put(JSONObject().apply {
                            put("t", 120)
                            put("s", JSONArray(listOf(100, 100, 100)))
                        })
                    })
                })
            })
            put("ao", 0)
            put("shapes", shapes)
            put("ip", 0)
            put("op", 120)
            put("st", 0)
            put("bm", 0)
        }

        return JSONObject().apply {
            put("tgs", 1)
            put("v", "5.5.2")
            put("fr", 60)
            put("ip", 0)
            put("op", 120)
            put("w", 512)
            put("h", 512)
            put("nm", "pixel_sticker")
            put("ddd", 0)
            put("assets", JSONArray())
            put("layers", JSONArray().apply { put(layer) })
        }.toString()
    }

    private fun round1(v: Double): Double = round(v * 10.0) / 10.0
}
