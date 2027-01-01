package com.mgneg.tgsstudio.engine

import java.util.UUID

data class TgsProject(
    val name: String = "my_sticker",
    val durationFrames: Int = 180,
    val colorFilter: TgsColorFilter = TgsColorFilter.ORIGINAL,
    val layers: List<TgsLayer> = emptyList()
) {
    companion object {
        const val CANVAS_SIZE = 512
        const val FPS = 60
        const val MAX_FRAMES = 180
        const val MAX_TGS_BYTES = 64 * 1024
    }
}

enum class BackgroundShapeType(val labelAr: String) {
    SQUIRCLE("مربع مستدير"),
    CIRCLE("دائرة"),
    HEXAGON("سداسي"),
    STAR("نجمة"),
    HEART("قلب"),
    DIAMOND("معين"),
    NONE("بدون خلفية")
}

enum class BuiltInIcon(val labelAr: String) {
    TERMINAL("ترمينال >_"),
    CROWN("تاج"),
    BOLT("برق"),
    HEART("قلب"),
    STAR("نجمة"),
    CODE("كود </>"),
    PLAY("تشغيل"),
    CHECK("صح ✓"),
    FIRE("نار"),
    DIAMOND("ألماسة"),
    MUSIC("موسيقى"),
    ROCKET("صاروخ"),
    SHIELD("درع"),
    SPARKLES("بريق"),
    VERIFIED("توثيق"),
    GHOST("شبح"),
    CUSTOM_SVG("ملف SVG مخصص")
}

enum class FontStyleOption(val labelAr: String) {
    SANS_BOLD("عريض (Sans)"),
    MONOSPACE("أحادي (Mono)"),
    SERIF_BOLD("كلاسيكي (Serif)"),
    CUSTOM_TTF("خط مخصص (TTF/OTF)")
}

data class LayerMotion(
    val animationId: String = "none",
    val startFrame: Int = 0,
    val endFrame: Int = 180,
    val intensity: Float = 1.0f
)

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
            name = "$name (نسخة)",
            posX = (posX + 18f).coerceAtMost(460f),
            posY = (posY + 18f).coerceAtMost(460f)
        )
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
            name = "$name (نسخة)",
            posX = (posX + 24f).coerceAtMost(460f),
            posY = (posY + 24f).coerceAtMost(460f)
        )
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
            name = "$name (نسخة)",
            posY = (posY + 42f).coerceAtMost(460f)
        )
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
            name = "$name (نسخة)",
            posX = (posX + 20f).coerceAtMost(460f),
            posY = (posY + 20f).coerceAtMost(460f)
        )
    }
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
