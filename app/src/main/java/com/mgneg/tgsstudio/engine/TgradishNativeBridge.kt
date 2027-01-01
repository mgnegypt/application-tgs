package com.mgneg.tgsstudio.engine

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.round

/**
 * Bridge to the optional Rust JNI library (`libtgradish_jni.so` built from `rust_tgradish_bridge/`).
 *
 * - When `libtgradish_jni.so` is bundled in `app/src/main/jniLibs/`, uses native Rust + Zopfli
 *   compression (inspired by sliva0/tgradish).
 * - When running before compiling the Rust NDK library, seamlessly falls back to pure-Kotlin
 *   run-length pixel-art vectorization + GZIP level-9 compression so the app works 100% out of the box.
 */
object TgradishNativeBridge {

    val isRustLoaded: Boolean = runCatching {
        System.loadLibrary("tgradish_jni")
        true
    }.getOrDefault(false)

    @JvmStatic
    private external fun nativeZopfliCompress(rawJson: ByteArray): ByteArray?

    @JvmStatic
    private external fun nativeConvertPixelArtToTgs(mediaBytes: ByteArray): ByteArray?

    fun compressOptimal(rawJson: String): ByteArray {
        val utf8 = rawJson.toByteArray(Charsets.UTF_8)
        if (isRustLoaded) {
            runCatching { nativeZopfliCompress(utf8) }.getOrNull()?.let { return it }
        }
        return TgsExporter.compressRawJson(rawJson)
    }

    /**
     * Converts any PNG / WebP / JPEG / GIF frame from the phone into a Telegram-valid
     * 512x512 animated .tgs Lottie JSON (using Rust JNI when compiled, or pure-Kotlin RLE fallback).
     */
    fun convertImageBytesToLottieJson(mediaBytes: ByteArray, gridSize: Int = 24): String? {
        if (isRustLoaded) {
            val tgsBytes = runCatching { nativeConvertPixelArtToTgs(mediaBytes) }.getOrNull()
            if (tgsBytes != null && tgsBytes.isNotEmpty()) {
                return runCatching {
                    java.util.zip.GZIPInputStream(tgsBytes.inputStream()).bufferedReader(Charsets.UTF_8).use { it.readText() }
                }.getOrNull()
            }
        }

        val src = BitmapFactory.decodeByteArray(mediaBytes, 0, mediaBytes.size) ?: return null
        val dim = gridSize.coerceIn(12, 32)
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
                val qr = (((px ushr 16) and 0xFF) / 32) * 32
                val qg = (((px ushr 8) and 0xFF) / 32) * 32
                val qb = ((px and 0xFF) / 32) * 32
                val startX = x
                while (x < dim) {
                    val np = scaled.getPixel(x, y)
                    val na = (np ushr 24) and 0xFF
                    if (na < 40) break
                    val nr = (((np ushr 16) and 0xFF) / 32) * 32
                    val ng = (((np ushr 8) and 0xFF) / 32) * 32
                    val nb = ((np and 0xFF) / 32) * 32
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
                    put("nm", "p_${x}_$y")
                    put("it", JSONArray().apply {
                        put(JSONObject().apply {
                            put("ty", "rc")
                            put("d", 1)
                            put("s", JSONObject().apply { put("a", 0); put("k", JSONArray(listOf(round1(runW + 0.6), round1(cell + 0.6)))) })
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
                            put("s", JSONArray(listOf(108, 108, 100)))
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
