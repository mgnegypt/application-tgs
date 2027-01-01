package com.mgneg.tgsstudio.engine

object TgsPresets {

    val allTemplates: List<Pair<String, () -> TgsProject>> = listOf(
        "ترمينال نيون (Cyber)" to ::cyberTerminal,
        "بادج اسم مضيء" to ::neonNameBadge,
        "قلب نابض" to ::pulsingHeart,
        "نجمة دوارة" to ::spinningStar,
        "لوحة فارغة (من الصفر)" to ::blankCanvas
    )

    fun cyberTerminal(): TgsProject = TgsProject(
        name = "cyber_terminal",
        durationFrames = 180,
        layers = listOf(
            TgsLayer.BackgroundShape(
                name = "خلفية زجاجية",
                shapeType = BackgroundShapeType.SQUIRCLE,
                fillColorArgb = 0xFF0E0C20,
                innerGlassColorArgb = 0xFF181536,
                rimColorArgb = 0xFFA38FF5,
                rimHighlightArgb = 0xFFF1ECFF,
                hasRimGlow = true,
                hasRotatingSweep = true,
                hasScanlines = true
            ),
            TgsLayer.IconShape(
                name = "أيقونة الترمينال",
                icon = BuiltInIcon.TERMINAL,
                coreColorArgb = 0xFFF6F2FF,
                glowColorArgb = 0xFFB5A1FF,
                strokeWidth = 16f,
                motion = LayerMotion("out_drop_fade", startFrame = 34, endFrame = 178)
            ),
            TgsLayer.TextVector(
                name = "اسم المستخدم",
                text = "@italy_5",
                fontSizePx = 68f,
                fontStyle = FontStyleOption.MONOSPACE,
                fillColorArgb = 0xFFF6F2FF,
                glowColorArgb = 0xFFB5A1FF,
                motion = LayerMotion("in_bounce", startFrame = 58, endFrame = 162)
            )
        )
    )

    fun neonNameBadge(): TgsProject = TgsProject(
        name = "neon_badge",
        durationFrames = 180,
        layers = listOf(
            TgsLayer.BackgroundShape(
                name = "إطار سداسي",
                shapeType = BackgroundShapeType.HEXAGON,
                fillColorArgb = 0xFF0B192C,
                innerGlassColorArgb = 0xFF142C4A,
                rimColorArgb = 0xFF00E5FF,
                rimHighlightArgb = 0xFFE0FFFF,
                hasRimGlow = true,
                hasRotatingSweep = true,
                hasScanlines = false
            ),
            TgsLayer.TextVector(
                name = "النص الرئيسي",
                text = "محمود",
                fontSizePx = 92f,
                fontStyle = FontStyleOption.SANS_BOLD,
                fillColorArgb = 0xFFFFFFFF,
                glowColorArgb = 0xFF00E5FF,
                motion = LayerMotion("loop_pulse", startFrame = 0, endFrame = 180)
            )
        )
    )

    fun pulsingHeart(): TgsProject = TgsProject(
        name = "pulsing_heart",
        durationFrames = 120,
        layers = listOf(
            TgsLayer.BackgroundShape(
                name = "دائرة خلفية",
                shapeType = BackgroundShapeType.CIRCLE,
                fillColorArgb = 0xFF230A18,
                innerGlassColorArgb = 0xFF3A1027,
                rimColorArgb = 0xFFFF3D81,
                rimHighlightArgb = 0xFFFFC1D9,
                hasRimGlow = true,
                hasRotatingSweep = true,
                hasScanlines = false
            ),
            TgsLayer.IconShape(
                name = "قلب نيون",
                icon = BuiltInIcon.HEART,
                coreColorArgb = 0xFFFF4D8D,
                glowColorArgb = 0xFFFF85B3,
                fillMode = true,
                hasGlow = true,
                motion = LayerMotion("loop_heartbeat", startFrame = 0, endFrame = 120, intensity = 1.2f)
            )
        )
    )

    fun spinningStar(): TgsProject = TgsProject(
        name = "spinning_star",
        durationFrames = 180,
        layers = listOf(
            TgsLayer.IconShape(
                name = "نجمة ذهبية",
                icon = BuiltInIcon.STAR,
                coreColorArgb = 0xFFFFD54F,
                glowColorArgb = 0xFFFFA000,
                strokeWidth = 14f,
                fillMode = false,
                hasGlow = true,
                motion = LayerMotion("loop_spin_cw", startFrame = 0, endFrame = 180)
            )
        )
    )

    fun blankCanvas(): TgsProject = TgsProject(
        name = "custom_sticker",
        durationFrames = 180,
        layers = listOf(
            TgsLayer.FreehandDrawing(
                name = "رسمي الحر",
                motion = LayerMotion("trim_draw_slow", startFrame = 0, endFrame = 120)
            )
        )
    )
}
