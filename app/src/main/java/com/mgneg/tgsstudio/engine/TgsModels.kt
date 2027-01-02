package com.mgneg.tgsstudio.engine

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class TgsProject(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "my_sticker",
    val durationFrames: Int = 180,
    val colorFilter: TgsColorFilter = TgsColorFilter.ORIGINAL,
    val layers: List<TgsLayer> = emptyList(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
) {
    companion object {
        const val CANVAS_SIZE = 512
        const val FPS = 60
        const val MAX_FRAMES = 180
        const val MAX_TGS_BYTES = 64 * 1024

        fun fromJson(jsonStr: String): TgsProject = runCatching {
            val obj = JSONObject(jsonStr)
            val layersArr = obj.optJSONArray("layers") ?: JSONArray()
            val parsedLayers = buildList {
                for (i in 0 until layersArr.length()) {
                    val lObj = layersArr.optJSONObject(i) ?: continue
                    TgsLayer.fromJson(lObj)?.let { add(it) }
                }
            }
            val filterName = obj.optString("colorFilter", TgsColorFilter.ORIGINAL.name)
            val filter = TgsColorFilter.entries.firstOrNull { it.name == filterName } ?: TgsColorFilter.ORIGINAL
            TgsProject(
                id = obj.optString("id", UUID.randomUUID().toString()),
                name = obj.optString("name", "my_sticker"),
                durationFrames = obj.optInt("durationFrames", 180).coerceIn(30, MAX_FRAMES),
                colorFilter = filter,
                layers = parsedLayers,
                updatedAtEpochMs = obj.optLong("updatedAtEpochMs", System.currentTimeMillis())
            )
        }.getOrElse { TgsPresets.cyberTerminal() }
    }

    fun toJson(): String = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("durationFrames", durationFrames)
        put("colorFilter", colorFilter.name)
        put("updatedAtEpochMs", System.currentTimeMillis())
        put("layers", JSONArray(layers.map { it.toJson() }))
    }.toString()
}

enum class BackgroundShapeType(val labelAr: String, val labelEn: String) {
    SQUIRCLE("مربع مستدير", "Squircle"),
    CIRCLE("دائرة", "Circle"),
    HEXAGON("سداسي", "Hexagon"),
    OCTAGON("ثماني", "Octagon"),
    STAR("نجمة", "Star"),
    HEART("قلب", "Heart"),
    DIAMOND("معين", "Diamond"),
    NONE("بدون خلفية", "Transparent");

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn
}

enum class BuiltInIcon(
    val labelAr: String,
    val labelEn: String,
    val isExtendedPack: Boolean = false
) {
    TERMINAL("ترمينال >_", "Terminal >_"),
    CROWN("تاج", "Crown"),
    BOLT("برق", "Bolt"),
    HEART("قلب", "Heart"),
    STAR("نجمة", "Star"),
    CODE("كود </>", "Code </>"),
    PLAY("تشغيل", "Play"),
    CHECK("صح ✓", "Check ✓"),
    FIRE("نار", "Fire"),
    DIAMOND("ألماسة", "Diamond"),
    MUSIC("موسيقى", "Music"),
    ROCKET("صاروخ", "Rocket"),
    SHIELD("درع", "Shield"),
    SPARKLES("بريق", "Sparkles"),
    VERIFIED("توثيق", "Verified"),
    GHOST("شبح", "Ghost"),
    // Extended Vector Pack (unlocked via Library Manager)
    TELEGRAM("تليجرام ✈", "Telegram ✈", isExtendedPack = true),
    CRESCENT("هلال ونجمة", "Crescent", isExtendedPack = true),
    GAMEPAD("ذراع ألعاب", "Gamepad", isExtendedPack = true),
    TROPHY("كأس البطولة", "Trophy", isExtendedPack = true),
    INFINITY("لانهاية ∞", "Infinity ∞", isExtendedPack = true),
    MAGIC_WAND("عصا سحرية", "Magic Wand", isExtendedPack = true),
    CAMERA("كاميرا", "Camera", isExtendedPack = true),
    BELL("جرس إشعار", "Bell", isExtendedPack = true),
    CUSTOM_SVG("ملف SVG مخصص", "Custom SVG");

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn
}

enum class FontStyleOption(val labelAr: String, val labelEn: String) {
    SANS_BOLD("عريض (Sans)", "Sans Bold"),
    MONOSPACE("أحادي (Mono)", "Monospace"),
    SERIF_BOLD("كلاسيكي (Serif)", "Serif Bold"),
    CUSTOM_TTF("خط مخصص (TTF/OTF)", "Custom Font (TTF/OTF)");

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn
}

data class LayerMotion(
    val animationId: String = "none",
    val startFrame: Int = 0,
    val endFrame: Int = 180,
    val intensity: Float = 1.0f
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("animationId", animationId)
        put("startFrame", startFrame)
        put("endFrame", endFrame)
        put("intensity", intensity.toDouble())
    }

    companion object {
        fun fromJson(obj: JSONObject?): LayerMotion {
            if (obj == null) return LayerMotion()
            return LayerMotion(
                animationId = obj.optString("animationId", "none"),
                startFrame = obj.optInt("startFrame", 0),
                endFrame = obj.optInt("endFrame", 180),
                intensity = obj.optDouble("intensity", 1.0).toFloat()
            )
        }
    }
}

data class StrokePathPoint(
    val x: Float,
    val y: Float
)

data class FreehandStroke(
    val points: List<StrokePathPoint>,
    val colorArgb: Long = 0xFFF6F2FF,
    val glowColorArgb: Long = 0xFFB5A1FF,
    val strokeWidth: Float = 12f,
    val hasGlow: Boolean = true
)

sealed interface TgsLayer {
    val id: String
    val name: String
    val visible: Boolean
    val locked: Boolean
    val flipX: Boolean
    val flipY: Boolean
    val posX: Float
    val posY: Float
    val scale: Float
    val rotation: Float
    val opacity: Float
    val motion: LayerMotion

    fun duplicate(): TgsLayer
    fun toJson(): JSONObject

    data class BackgroundShape(
        override val id: String = UUID.randomUUID().toString(),
        override val locked: Boolean = false,
        override val flipX: Boolean = false,
        override val flipY: Boolean = false,
        override val name: String = "الخلفية",
        override val visible: Boolean = true,
        override val posX: Float = 256f,
        override val posY: Float = 256f,
        override val scale: Float = 1.0f,
        override val rotation: Float = 0f,
        override val opacity: Float = 100f,
        override val motion: LayerMotion = LayerMotion("none"),
        val shapeType: BackgroundShapeType = BackgroundShapeType.SQUIRCLE,
        val fillColorArgb: Long = 0xFF0E0C20,
        val innerGlassColorArgb: Long = 0xFF181536,
        val rimColorArgb: Long = 0xFFA38FF5,
        val rimHighlightArgb: Long = 0xFFF1ECFF,
        val hasRimGlow: Boolean = true,
        val hasRotatingSweep: Boolean = true,
        val hasScanlines: Boolean = true,
        val sizePx: Float = 424f
    ) : TgsLayer {
        override fun duplicate(): TgsLayer = copy(
            id = UUID.randomUUID().toString(),
            name = "$name +",
            posX = (posX + 18f).coerceAtMost(460f),
            posY = (posY + 18f).coerceAtMost(460f)
        )

        override fun toJson(): JSONObject = baseJson("bg").apply {
            put("shapeType", shapeType.name)
            put("fillColorArgb", fillColorArgb)
            put("innerGlassColorArgb", innerGlassColorArgb)
            put("rimColorArgb", rimColorArgb)
            put("rimHighlightArgb", rimHighlightArgb)
            put("hasRimGlow", hasRimGlow)
            put("hasRotatingSweep", hasRotatingSweep)
            put("hasScanlines", hasScanlines)
            put("sizePx", sizePx.toDouble())
        }
    }

    data class IconShape(
        override val id: String = UUID.randomUUID().toString(),
        override val locked: Boolean = false,
        override val flipX: Boolean = false,
        override val flipY: Boolean = false,
        override val name: String = "أيقونة",
        override val visible: Boolean = true,
        override val posX: Float = 256f,
        override val posY: Float = 256f,
        override val scale: Float = 1.0f,
        override val rotation: Float = 0f,
        override val opacity: Float = 100f,
        override val motion: LayerMotion = LayerMotion("out_drop_fade", 34, 178),
        val icon: BuiltInIcon = BuiltInIcon.TERMINAL,
        val customSvgPathData: List<String> = emptyList(),
        val coreColorArgb: Long = 0xFFF6F2FF,
        val glowColorArgb: Long = 0xFFB5A1FF,
        val strokeWidth: Float = 16f,
        val fillMode: Boolean = false,
        val hasGlow: Boolean = true,
        val hasSheen: Boolean = true
    ) : TgsLayer {
        override fun duplicate(): TgsLayer = copy(
            id = UUID.randomUUID().toString(),
            name = "$name +",
            posX = (posX + 24f).coerceAtMost(460f),
            posY = (posY + 24f).coerceAtMost(460f)
        )

        override fun toJson(): JSONObject = baseJson("icon").apply {
            put("icon", icon.name)
            put("customSvgPathData", JSONArray(customSvgPathData))
            put("coreColorArgb", coreColorArgb)
            put("glowColorArgb", glowColorArgb)
            put("strokeWidth", strokeWidth.toDouble())
            put("fillMode", fillMode)
            put("hasGlow", hasGlow)
            put("hasSheen", hasSheen)
        }
    }

    data class TextVector(
        override val id: String = UUID.randomUUID().toString(),
        override val locked: Boolean = false,
        override val flipX: Boolean = false,
        override val flipY: Boolean = false,
        override val name: String = "نص متحرك",
        override val visible: Boolean = true,
        override val posX: Float = 256f,
        override val posY: Float = 256f,
        override val scale: Float = 1.0f,
        override val rotation: Float = 0f,
        override val opacity: Float = 100f,
        override val motion: LayerMotion = LayerMotion("in_bounce", 56, 164),
        val text: String = "@TgsStudio",
        val fontSizePx: Float = 72f,
        val fontStyle: FontStyleOption = FontStyleOption.SANS_BOLD,
        val customFontPath: String? = null,
        val customFontName: String? = null,
        val fillColorArgb: Long = 0xFFF6F2FF,
        val glowColorArgb: Long = 0xFFB5A1FF,
        val strokeOnly: Boolean = false,
        val strokeWidth: Float = 6f,
        val hasGlow: Boolean = true
    ) : TgsLayer {
        override fun duplicate(): TgsLayer = copy(
            id = UUID.randomUUID().toString(),
            name = "$name +",
            posY = (posY + 42f).coerceAtMost(460f)
        )

        override fun toJson(): JSONObject = baseJson("text").apply {
            put("text", text)
            put("fontSizePx", fontSizePx.toDouble())
            put("fontStyle", fontStyle.name)
            customFontPath?.let { put("customFontPath", it) }
            customFontName?.let { put("customFontName", it) }
            put("fillColorArgb", fillColorArgb)
            put("glowColorArgb", glowColorArgb)
            put("strokeOnly", strokeOnly)
            put("strokeWidth", strokeWidth.toDouble())
            put("hasGlow", hasGlow)
        }
    }

    data class FreehandDrawing(
        override val id: String = UUID.randomUUID().toString(),
        override val locked: Boolean = false,
        override val flipX: Boolean = false,
        override val flipY: Boolean = false,
        override val name: String = "رسم حر",
        override val visible: Boolean = true,
        override val posX: Float = 256f,
        override val posY: Float = 256f,
        override val scale: Float = 1.0f,
        override val rotation: Float = 0f,
        override val opacity: Float = 100f,
        override val motion: LayerMotion = LayerMotion("trim_draw_slow", 0, 120),
        val strokes: List<FreehandStroke> = emptyList()
    ) : TgsLayer {
        override fun duplicate(): TgsLayer = copy(
            id = UUID.randomUUID().toString(),
            name = "$name +",
            posX = (posX + 20f).coerceAtMost(460f),
            posY = (posY + 20f).coerceAtMost(460f)
        )

        override fun toJson(): JSONObject = baseJson("freehand").apply {
            val arr = JSONArray()
            strokes.forEach { st ->
                arr.put(JSONObject().apply {
                    put("colorArgb", st.colorArgb)
                    put("glowColorArgb", st.glowColorArgb)
                    put("strokeWidth", st.strokeWidth.toDouble())
                    put("hasGlow", st.hasGlow)
                    put("points", JSONArray(st.points.map { JSONArray(listOf(it.x.toDouble(), it.y.toDouble())) }))
                })
            }
            put("strokes", arr)
        }
    }

    companion object {
        fun fromJson(obj: JSONObject): TgsLayer? {
            val kind = obj.optString("kind", "")
            val id = obj.optString("id", UUID.randomUUID().toString())
            val name = obj.optString("name", "Layer")
            val visible = obj.optBoolean("visible", true)
            val locked = obj.optBoolean("locked", false)
            val flipX = obj.optBoolean("flipX", false)
            val flipY = obj.optBoolean("flipY", false)
            val posX = obj.optDouble("posX", 256.0).toFloat()
            val posY = obj.optDouble("posY", 256.0).toFloat()
            val scale = obj.optDouble("scale", 1.0).toFloat()
            val rotation = obj.optDouble("rotation", 0.0).toFloat()
            val opacity = obj.optDouble("opacity", 100.0).toFloat()
            val motion = LayerMotion.fromJson(obj.optJSONObject("motion"))

            return when (kind) {
                "bg" -> BackgroundShape(
                    id = id, locked = locked, flipX = flipX, flipY = flipY, name = name, visible = visible,
                    posX = posX, posY = posY, scale = scale, rotation = rotation, opacity = opacity, motion = motion,
                    shapeType = BackgroundShapeType.entries.firstOrNull { it.name == obj.optString("shapeType") } ?: BackgroundShapeType.SQUIRCLE,
                    fillColorArgb = obj.optLong("fillColorArgb", 0xFF0E0C20),
                    innerGlassColorArgb = obj.optLong("innerGlassColorArgb", 0xFF181536),
                    rimColorArgb = obj.optLong("rimColorArgb", 0xFFA38FF5),
                    rimHighlightArgb = obj.optLong("rimHighlightArgb", 0xFFF1ECFF),
                    hasRimGlow = obj.optBoolean("hasRimGlow", true),
                    hasRotatingSweep = obj.optBoolean("hasRotatingSweep", true),
                    hasScanlines = obj.optBoolean("hasScanlines", true),
                    sizePx = obj.optDouble("sizePx", 424.0).toFloat()
                )
                "icon" -> {
                    val svgArr = obj.optJSONArray("customSvgPathData")
                    val svgs = buildList {
                        if (svgArr != null) {
                            for (i in 0 until svgArr.length()) add(svgArr.optString(i))
                        }
                    }
                    IconShape(
                        id = id, locked = locked, flipX = flipX, flipY = flipY, name = name, visible = visible,
                        posX = posX, posY = posY, scale = scale, rotation = rotation, opacity = opacity, motion = motion,
                        icon = BuiltInIcon.entries.firstOrNull { it.name == obj.optString("icon") } ?: BuiltInIcon.TERMINAL,
                        customSvgPathData = svgs,
                        coreColorArgb = obj.optLong("coreColorArgb", 0xFFF6F2FF),
                        glowColorArgb = obj.optLong("glowColorArgb", 0xFFB5A1FF),
                        strokeWidth = obj.optDouble("strokeWidth", 16.0).toFloat(),
                        fillMode = obj.optBoolean("fillMode", false),
                        hasGlow = obj.optBoolean("hasGlow", true),
                        hasSheen = obj.optBoolean("hasSheen", true)
                    )
                }
                "text" -> TextVector(
                    id = id, locked = locked, flipX = flipX, flipY = flipY, name = name, visible = visible,
                    posX = posX, posY = posY, scale = scale, rotation = rotation, opacity = opacity, motion = motion,
                    text = obj.optString("text", "@TgsStudio"),
                    fontSizePx = obj.optDouble("fontSizePx", 72.0).toFloat(),
                    fontStyle = FontStyleOption.entries.firstOrNull { it.name == obj.optString("fontStyle") } ?: FontStyleOption.SANS_BOLD,
                    customFontPath = obj.optString("customFontPath").takeIf { it.isNotBlank() },
                    customFontName = obj.optString("customFontName").takeIf { it.isNotBlank() },
                    fillColorArgb = obj.optLong("fillColorArgb", 0xFFF6F2FF),
                    glowColorArgb = obj.optLong("glowColorArgb", 0xFFB5A1FF),
                    strokeOnly = obj.optBoolean("strokeOnly", false),
                    strokeWidth = obj.optDouble("strokeWidth", 6.0).toFloat(),
                    hasGlow = obj.optBoolean("hasGlow", true)
                )
                "freehand" -> {
                    val stArr = obj.optJSONArray("strokes") ?: JSONArray()
                    val strokes = buildList {
                        for (i in 0 until stArr.length()) {
                            val sObj = stArr.optJSONObject(i) ?: continue
                            val pArr = sObj.optJSONArray("points") ?: JSONArray()
                            val pts = buildList {
                                for (j in 0 until pArr.length()) {
                                    val pair = pArr.optJSONArray(j) ?: continue
                                    add(StrokePathPoint(pair.optDouble(0, 0.0).toFloat(), pair.optDouble(1, 0.0).toFloat()))
                                }
                            }
                            add(
                                FreehandStroke(
                                    points = pts,
                                    colorArgb = sObj.optLong("colorArgb", 0xFFF6F2FF),
                                    glowColorArgb = sObj.optLong("glowColorArgb", 0xFFB5A1FF),
                                    strokeWidth = sObj.optDouble("strokeWidth", 12.0).toFloat(),
                                    hasGlow = sObj.optBoolean("hasGlow", true)
                                )
                            )
                        }
                    }
                    FreehandDrawing(
                        id = id, locked = locked, flipX = flipX, flipY = flipY, name = name, visible = visible,
                        posX = posX, posY = posY, scale = scale, rotation = rotation, opacity = opacity, motion = motion,
                        strokes = strokes
                    )
                }
                else -> null
            }
        }
    }
}

private fun TgsLayer.baseJson(kind: String): JSONObject = JSONObject().apply {
    put("kind", kind)
    put("id", id)
    put("name", name)
    put("visible", visible)
    put("locked", locked)
    put("flipX", flipX)
    put("flipY", flipY)
    put("posX", posX.toDouble())
    put("posY", posY.toDouble())
    put("scale", scale.toDouble())
    put("rotation", rotation.toDouble())
    put("opacity", opacity.toDouble())
    put("motion", motion.toJson())
}

fun Long.toLottieRgba(): DoubleArray {
    val r = ((this shr 16) and 0xFF) / 255.0
    val g = ((this shr 8) and 0xFF) / 255.0
    val b = (this and 0xFF) / 255.0
    return doubleArrayOf(
        Math.round(r * 1000.0) / 1000.0,
        Math.round(g * 1000.0) / 1000.0,
        Math.round(b * 1000.0) / 1000.0,
        1.0
    )
}
