package com.mgneg.tgsstudio.engine

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.round

/**
 * 20 PicsArt/CapCut-inspired vector color filters (16 built-in + 4 HDR Cinema LUT pack).
 * Transforms normalized RGBA colors directly inside the Lottie JSON tree,
 * guaranteeing 100% Telegram .tgs compatibility and zero file-size overhead.
 */
enum class TgsColorFilter(
    val labelAr: String,
    val labelEn: String,
    val isHdrPack: Boolean = false
) {
    ORIGINAL("أصلي", "Original"),
    CYBERPUNK("سايبربانك", "Cyberpunk"),
    NEON_LIME("نيون لايم", "Neon Lime"),
    VAPORWAVE("فيبورويف", "Vaporwave"),
    GOLD_LUXURY("ذهبي فاخر", "Gold Luxury"),
    NOIR_BW("أبيض وأسود", "Noir B&W"),
    SEPIA_VINTAGE("فينتاج", "Vintage Sepia"),
    ICE_FROST("ثلجي", "Ice Frost"),
    MATRIX_GREEN("ماتريكس", "Matrix Green"),
    FIRE_EMBER("ناري", "Fire Ember"),
    PASTEL_SOFT("باستيل ناعم", "Soft Pastel"),
    INVERT("نيجاتيف", "Invert"),
    HIGH_CONTRAST("تباين عالي", "High Contrast"),
    SUNSET_WARM("غروب دافئ", "Warm Sunset"),
    OCEAN_DEEP("محيط عميق", "Deep Ocean"),
    TOXIC_PURPLE("بنفسجي مشع", "Toxic Purple"),
    // HDR Cinema LUT Module Pack
    ROYAL_EMERALD("زمردي ملكي HDR", "Royal Emerald HDR", isHdrPack = true),
    ROSE_QUARTZ("روز كوارتز HDR", "Rose Quartz HDR", isHdrPack = true),
    SOLAR_FLARE("توهج شمسي HDR", "Solar Flare HDR", isHdrPack = true),
    ARCTIC_AURORA("شفق قطبي HDR", "Arctic Aurora HDR", isHdrPack = true);

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn

    fun applyToRgba(r: Double, g: Double, b: Double): Triple<Double, Double, Double> {
        val lum = 0.299 * r + 0.587 * g + 0.114 * b
        val (nr, ng, nb) = when (this) {
            ORIGINAL -> Triple(r, g, b)
            CYBERPUNK -> Triple((r * 1.15 + 0.12), (g * 0.65), (b * 1.25 + 0.15))
            NEON_LIME -> Triple((r * 0.72 + lum * 0.35), (g * 1.25 + 0.14), (b * 0.35))
            VAPORWAVE -> Triple((r * 1.1 + 0.18), (g * 0.78 + 0.08), (b * 1.2 + 0.15))
            GOLD_LUXURY -> Triple((lum * 1.25 + 0.12), (lum * 0.96 + 0.05), (lum * 0.35))
            NOIR_BW -> Triple(lum, lum, lum)
            SEPIA_VINTAGE -> Triple((r * 0.393 + g * 0.769 + b * 0.189), (r * 0.349 + g * 0.686 + b * 0.168), (r * 0.272 + g * 0.534 + b * 0.131))
            ICE_FROST -> Triple((r * 0.7 + 0.1), (g * 1.05 + 0.12), (b * 1.25 + 0.18))
            MATRIX_GREEN -> Triple((lum * 0.15), (lum * 1.25 + 0.08), (lum * 0.28))
            FIRE_EMBER -> Triple((r * 1.3 + 0.15), (g * 0.72 + 0.05), (b * 0.25))
            PASTEL_SOFT -> Triple((r * 0.65 + 0.32), (g * 0.65 + 0.32), (b * 0.65 + 0.32))
            INVERT -> Triple(1.0 - r, 1.0 - g, 1.0 - b)
            HIGH_CONTRAST -> Triple(contrast(r), contrast(g), contrast(b))
            SUNSET_WARM -> Triple((r * 1.2 + 0.12), (g * 0.88 + 0.06), (b * 0.62))
            OCEAN_DEEP -> Triple((r * 0.35), (g * 0.95 + 0.08), (b * 1.25 + 0.1))
            TOXIC_PURPLE -> Triple((r * 0.95 + 0.14), (g * 0.45), (b * 1.3 + 0.18))
            ROYAL_EMERALD -> Triple((r * 0.32 + 0.04), (g * 1.22 + 0.12), (b * 0.88 + 0.08))
            ROSE_QUARTZ -> Triple((r * 1.22 + 0.16), (g * 0.72 + 0.08), (b * 0.98 + 0.12))
            SOLAR_FLARE -> Triple((contrast(r) * 1.25 + 0.1), (contrast(g) * 0.92 + 0.04), (b * 0.38))
            ARCTIC_AURORA -> Triple((r * 0.55 + 0.08), (g * 1.18 + 0.1), (b * 1.28 + 0.14))
        }
        return Triple(clamp(nr), clamp(ng), clamp(nb))
    }

    private fun contrast(v: Double): Double = ((v - 0.5) * 1.45) + 0.5
    private fun clamp(v: Double): Double = round(v.coerceIn(0.0, 1.0) * 1000.0) / 1000.0
}

object LottieColorFilterEngine {

    /**
     * Applies any TgsColorFilter to an entire Lottie JSON string (supports both static and keyframed colors).
     */
    fun applyFilterToJson(lottieJson: String, filter: TgsColorFilter): String {
        if (filter == TgsColorFilter.ORIGINAL) return lottieJson
        return runCatching {
            val root = JSONObject(lottieJson)
            transformNode(root, filter)
            root.toString()
        }.getOrDefault(lottieJson)
    }

    private fun transformNode(node: Any?, filter: TgsColorFilter) {
        when (node) {
            is JSONObject -> {
                val ty = node.optString("ty", "")
                if ((ty == "fl" || ty == "st") && node.has("c")) {
                    val cObj = node.optJSONObject("c")
                    if (cObj != null) {
                        if (cObj.optInt("a", 0) == 0) {
                            val kArr = cObj.optJSONArray("k")
                            applyToColorArray(kArr, filter)
                        } else {
                            // Also handle animated color keyframes ("a": 1)
                            val kArr = cObj.optJSONArray("k")
                            if (kArr != null) {
                                for (i in 0 until kArr.length()) {
                                    val kf = kArr.optJSONObject(i) ?: continue
                                    applyToColorArray(kf.optJSONArray("s"), filter)
                                    applyToColorArray(kf.optJSONArray("e"), filter)
                                }
                            }
                        }
                    }
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    transformNode(node.opt(keys.next()), filter)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    transformNode(node.opt(i), filter)
                }
            }
        }
    }

    private fun applyToColorArray(kArr: JSONArray?, filter: TgsColorFilter) {
        if (kArr != null && kArr.length() >= 3) {
            val (nr, ng, nb) = filter.applyToRgba(
                kArr.optDouble(0, 0.0),
                kArr.optDouble(1, 0.0),
                kArr.optDouble(2, 0.0)
            )
            kArr.put(0, nr)
            kArr.put(1, ng)
            kArr.put(2, nb)
        }
    }
}
