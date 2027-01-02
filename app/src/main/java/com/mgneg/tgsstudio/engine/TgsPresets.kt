package com.mgneg.tgsstudio.engine

import kotlin.random.Random

object TgsPresets {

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
                name = "اسم المطور",
                text = "@mgnegypt",
                posY = 395f,
                fontSizePx = 56f,
                fontStyle = FontStyleOption.MONOSPACE,
                fillColorArgb = 0xFFBAFA2E,
                glowColorArgb = 0xFF6C47FF,
                motion = LayerMotion("in_bounce", startFrame = 42, endFrame = 170)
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

    fun telegramVerifiedPro(): TgsProject = TgsProject(
        name = "telegram_verified",
        durationFrames = 150,
        layers = listOf(
            TgsLayer.BackgroundShape(
                name = "درع ماسي",
                shapeType = BackgroundShapeType.OCTAGON,
                fillColorArgb = 0xFF0A1B2E,
                innerGlassColorArgb = 0xFF133357,
                rimColorArgb = 0xFF00E5FF,
                rimHighlightArgb = 0xFFFFFFFF,
                hasRimGlow = true,
                hasRotatingSweep = true,
                hasScanlines = false
            ),
            TgsLayer.IconShape(
                name = "شارة التوثيق",
                icon = BuiltInIcon.VERIFIED,
                posY = 230f,
                coreColorArgb = 0xFF00E5FF,
                glowColorArgb = 0xFF7C4DFF,
                strokeWidth = 14f,
                fillMode = false,
                hasGlow = true,
                motion = LayerMotion("combo_elastic_pop", startFrame = 8, endFrame = 150)
            ),
            TgsLayer.TextVector(
                name = "لقب موثق",
                text = "VIP PRO",
                posY = 392f,
                fontSizePx = 58f,
                fontStyle = FontStyleOption.SANS_BOLD,
                fillColorArgb = 0xFFF6F2FF,
                glowColorArgb = 0xFF00E5FF,
                motion = LayerMotion("loop_pulse", startFrame = 0, endFrame = 150)
            )
        )
    )

    fun arabicGreetingCard(): TgsProject = TgsProject(
        name = "arabic_greeting",
        durationFrames = 180,
        layers = listOf(
            TgsLayer.BackgroundShape(
                name = "إطار معين",
                shapeType = BackgroundShapeType.DIAMOND,
                fillColorArgb = 0xFF16102B,
                innerGlassColorArgb = 0xFF251A48,
                rimColorArgb = 0xFFFFD54F,
                rimHighlightArgb = 0xFFFFF8E1,
                hasRimGlow = true,
                hasRotatingSweep = true,
                hasScanlines = false
            ),
            TgsLayer.IconShape(
                name = "تاج ملكي",
                icon = BuiltInIcon.CROWN,
                posY = 175f,
                scale = 0.65f,
                coreColorArgb = 0xFFFFD54F,
                glowColorArgb = 0xFFFF7043,
                fillMode = true,
                hasGlow = true,
                motion = LayerMotion("loop_float", startFrame = 0, endFrame = 180)
            ),
            TgsLayer.TextVector(
                name = "تحية عربية",
                text = "أهلاً وسهلاً",
                posY = 305f,
                fontSizePx = 72f,
                fontStyle = FontStyleOption.SANS_BOLD,
                fillColorArgb = 0xFFFFFFFF,
                glowColorArgb = 0xFFFFD54F,
                motion = LayerMotion("combo_zoom_punch", startFrame = 0, endFrame = 180)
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

    /**
     * Smart Magic Remix: generates a fresh color harmony + CapCut motion combination for any project.
     */
    fun magicRemix(current: TgsProject): TgsProject {
        val palettes = listOf(
            Triple(0xFF0E0C20L, 0xFFBAFA2EL, 0xFF6C47FFL),
            Triple(0xFF0B192CL, 0xFF00E5FFL, 0xFFFF3D81L),
            Triple(0xFF1E0B18L, 0xFFFFD54FL, 0xFFFF1744L),
            Triple(0xFF081C15L, 0xFF00E676L, 0xFF66F0E3L),
            Triple(0xFF1A142EL, 0xFFB5A1FFL, 0xFFFF7043L)
        )
        val loopAnims = listOf(
            "loop_pulse", "loop_heartbeat", "loop_float", "loop_swing",
            "combo_zoom_punch", "combo_elastic_pop", "combo_wave_dance", "loop_jelly"
        )
        val (bgCol, accent1, accent2) = palettes[Random.nextInt(palettes.size)]
        val remixedLayers = current.layers.map { layer ->
            val anim = loopAnims[Random.nextInt(loopAnims.size)]
            when (layer) {
                is TgsLayer.BackgroundShape -> layer.copy(
                    fillColorArgb = bgCol,
                    rimColorArgb = accent1,
                    rimHighlightArgb = 0xFFFFFFFFL
                )
                is TgsLayer.IconShape -> layer.copy(
                    coreColorArgb = accent1,
                    glowColorArgb = accent2,
                    motion = layer.motion.copy(animationId = anim)
                )
                is TgsLayer.TextVector -> layer.copy(
                    fillColorArgb = 0xFFFFFFFFL,
                    glowColorArgb = accent1,
                    motion = layer.motion.copy(animationId = anim)
                )
                is TgsLayer.FreehandDrawing -> layer.copy(
                    motion = layer.motion.copy(animationId = "trim_chase")
                )
            }
        }
        return current.copy(layers = remixedLayers)
    }
}
