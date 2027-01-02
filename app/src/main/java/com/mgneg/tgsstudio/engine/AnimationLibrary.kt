package com.mgneg.tgsstudio.engine

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.round
import kotlin.math.sin

enum class AnimationCategory(val labelAr: String, val labelEn: String) {
    IN("دخول (20)", "In (20)"),
    OUT("خروج (20)", "Out (20)"),
    LOOP("مستمر (20)", "Loop (20)"),
    COMBO("كومبو CapCut (20)", "CapCut Combo (20)"),
    STROKE("مسار وخاص (20)", "Path & FX (20)");

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn
}

data class AnimationSpec(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val category: AnimationCategory,
    val usesTrim: Boolean = false
) {
    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn
}

/**
 * 100 CapCut-inspired ready-to-use vector animations, compiled into
 * 100% Telegram TGS-compliant Lottie keyframes (no unsupported expressions/blur).
 */
object AnimationLibrary {

    val all: List<AnimationSpec> = listOf(
        // === 1. IN (20) ===
        AnimationSpec("none", "بدون حركة", "None", AnimationCategory.IN),
        AnimationSpec("in_fade", "ظهور ناعم", "Fade In", AnimationCategory.IN),
        AnimationSpec("in_zoom", "تكبير دخول", "Zoom In", AnimationCategory.IN),
        AnimationSpec("in_pop", "انبثاق Pop", "Pop In", AnimationCategory.IN),
        AnimationSpec("in_bounce", "دخول مرتد", "Bounce In", AnimationCategory.IN),
        AnimationSpec("in_drop", "سقوط من أعلى", "Drop Down", AnimationCategory.IN),
        AnimationSpec("in_rise", "صعود من أسفل", "Rise Up", AnimationCategory.IN),
        AnimationSpec("in_slide_left", "انزلاق يسار", "Slide Left", AnimationCategory.IN),
        AnimationSpec("in_slide_right", "انزلاق يمين", "Slide Right", AnimationCategory.IN),
        AnimationSpec("in_spin", "دوران دخول", "Spin In", AnimationCategory.IN),
        AnimationSpec("in_flip_x", "قلب أفقي", "Flip X", AnimationCategory.IN),
        AnimationSpec("in_flip_y", "قلب رأسي", "Flip Y", AnimationCategory.IN),
        AnimationSpec("in_elastic", "مطاطي Elastic", "Elastic", AnimationCategory.IN),
        AnimationSpec("in_whip_left", "سحب سريع يسار", "Whip Left", AnimationCategory.IN),
        AnimationSpec("in_whip_right", "سحب سريع يمين", "Whip Right", AnimationCategory.IN),
        AnimationSpec("in_spiral", "حلزوني دخول", "Spiral In", AnimationCategory.IN),
        AnimationSpec("in_rubber", "تمدد مطاطي", "Rubber Band", AnimationCategory.IN),
        AnimationSpec("in_flash", "وميض دخول", "Flash In", AnimationCategory.IN),
        AnimationSpec("in_expand_h", "توسع أفقي", "Expand H", AnimationCategory.IN),
        AnimationSpec("in_expand_v", "توسع رأسي", "Expand V", AnimationCategory.IN),

        // === 2. OUT (20) ===
        AnimationSpec("out_fade", "اختفاء ناعم", "Fade Out", AnimationCategory.OUT),
        AnimationSpec("out_zoom", "تكبير واختفاء", "Zoom Out", AnimationCategory.OUT),
        AnimationSpec("out_pop", "انكماش Pop", "Pop Out", AnimationCategory.OUT),
        AnimationSpec("out_drop_fade", "سقوط واختفاء", "Drop Fade", AnimationCategory.OUT),
        AnimationSpec("out_fly_up", "طيران لأعلى", "Fly Up", AnimationCategory.OUT),
        AnimationSpec("out_slide_left", "خروج يسار", "Slide Out L", AnimationCategory.OUT),
        AnimationSpec("out_slide_right", "خروج يمين", "Slide Out R", AnimationCategory.OUT),
        AnimationSpec("out_spin", "دوران خروج", "Spin Out", AnimationCategory.OUT),
        AnimationSpec("out_shrink", "تلاشي للداخل", "Shrink", AnimationCategory.OUT),
        AnimationSpec("out_implode", "انفجار داخلي", "Implode", AnimationCategory.OUT),
        AnimationSpec("out_whip_left", "سحب خروج يسار", "Whip Out L", AnimationCategory.OUT),
        AnimationSpec("out_whip_right", "سحب خروج يمين", "Whip Out R", AnimationCategory.OUT),
        AnimationSpec("out_spiral", "حلزوني خروج", "Spiral Out", AnimationCategory.OUT),
        AnimationSpec("out_flip", "قلب خروج", "Flip Out", AnimationCategory.OUT),
        AnimationSpec("out_blink", "وميض واختفاء", "Blink Out", AnimationCategory.OUT),
        AnimationSpec("out_fall_tilt", "سقوط مائل", "Tilt Fall", AnimationCategory.OUT),
        AnimationSpec("out_rise_fade", "صعود وتلاشي", "Rise Fade", AnimationCategory.OUT),
        AnimationSpec("out_collapse_h", "طي أفقي", "Collapse H", AnimationCategory.OUT),
        AnimationSpec("out_collapse_v", "طي رأسي", "Collapse V", AnimationCategory.OUT),
        AnimationSpec("out_glitch", "تقطع خروج", "Glitch Out", AnimationCategory.OUT),

        // === 3. LOOP (20) ===
        AnimationSpec("loop_pulse", "نبض ناعم", "Soft Pulse", AnimationCategory.LOOP),
        AnimationSpec("loop_heartbeat", "نبضة قلب", "Heartbeat", AnimationCategory.LOOP),
        AnimationSpec("loop_spin_cw", "دوران 360° يمين", "Spin 360° CW", AnimationCategory.LOOP),
        AnimationSpec("loop_spin_ccw", "دوران 360° يسار", "Spin 360° CCW", AnimationCategory.LOOP),
        AnimationSpec("loop_float", "طفو ناعم", "Soft Float", AnimationCategory.LOOP),
        AnimationSpec("loop_float_fast", "طفو سريع", "Fast Float", AnimationCategory.LOOP),
        AnimationSpec("loop_swing", "بندول ناعم", "Pendulum", AnimationCategory.LOOP),
        AnimationSpec("loop_wiggle", "اهتزاز مرح", "Playful Wiggle", AnimationCategory.LOOP),
        AnimationSpec("loop_shake_soft", "رعشة خفيفة", "Soft Shake", AnimationCategory.LOOP),
        AnimationSpec("loop_shake_hard", "رعشة قوية", "Hard Shake", AnimationCategory.LOOP),
        AnimationSpec("loop_jelly", "جيلي Jelly", "Jelly Loop", AnimationCategory.LOOP),
        AnimationSpec("loop_breathe", "تنفس شفافية", "Breathe Alpha", AnimationCategory.LOOP),
        AnimationSpec("loop_neon_blink", "وميض نيون", "Neon Blink", AnimationCategory.LOOP),
        AnimationSpec("loop_strobe", "فلاش ستروب", "Strobe Flash", AnimationCategory.LOOP),
        AnimationSpec("loop_orbit", "مدار دائري", "Circular Orbit", AnimationCategory.LOOP),
        AnimationSpec("loop_figure8", "مسار ∞", "Figure 8 ∞", AnimationCategory.LOOP),
        AnimationSpec("loop_tilt_rock", "تأرجح مائل", "Tilt Rock", AnimationCategory.LOOP),
        AnimationSpec("loop_zoom_breath", "تكبير وتصغير", "Zoom Breathe", AnimationCategory.LOOP),
        AnimationSpec("loop_squish", "ضغط وتمدد", "Squish", AnimationCategory.LOOP),
        AnimationSpec("loop_hover", "تحليق متزن", "Steady Hover", AnimationCategory.LOOP),

        // === 4. COMBO CAPCUT (20) ===
        AnimationSpec("combo_drop_rebound", "سقوط وارتداد", "Drop Rebound", AnimationCategory.COMBO),
        AnimationSpec("combo_zoom_punch", "لكمة زووم", "Zoom Punch", AnimationCategory.COMBO),
        AnimationSpec("combo_tiktok_shake", "هزة تيك توك", "TikTok Shake", AnimationCategory.COMBO),
        AnimationSpec("combo_pendulum_in", "بندول دخول", "Pendulum In", AnimationCategory.COMBO),
        AnimationSpec("combo_elastic_pop", "انبثاق مطاطي", "Elastic Pop", AnimationCategory.COMBO),
        AnimationSpec("combo_spin_pop", "دوران + انبثاق", "Spin + Pop", AnimationCategory.COMBO),
        AnimationSpec("combo_glitch_twitch", "تقطع سايبر", "Cyber Twitch", AnimationCategory.COMBO),
        AnimationSpec("combo_cyber_flicker", "وميض سايبر", "Cyber Flicker", AnimationCategory.COMBO),
        AnimationSpec("combo_bounce_spin", "ارتداد ودوران", "Bounce Spin", AnimationCategory.COMBO),
        AnimationSpec("combo_wave_dance", "رقصة الموجة", "Wave Dance", AnimationCategory.COMBO),
        AnimationSpec("combo_shockwave", "موجة صدمة", "Shockwave", AnimationCategory.COMBO),
        AnimationSpec("combo_whip_zoom", "زووم خاطف", "Whip Zoom", AnimationCategory.COMBO),
        AnimationSpec("combo_flip_land", "شقلبة وهبوط", "Flip Land", AnimationCategory.COMBO),
        AnimationSpec("combo_levitate", "ارتفاع سحري", "Levitate", AnimationCategory.COMBO),
        AnimationSpec("combo_rubber_loop", "مطاط مستمر", "Rubber Loop", AnimationCategory.COMBO),
        AnimationSpec("combo_double_beat", "نبض مزدوج", "Double Beat", AnimationCategory.COMBO),
        AnimationSpec("combo_jello", "ارتجاج جيلي", "Jello Quake", AnimationCategory.COMBO),
        AnimationSpec("combo_cinema", "كشف سينمائي", "Cinema Reveal", AnimationCategory.COMBO),
        AnimationSpec("combo_energy", "شحنة طاقة", "Energy Charge", AnimationCategory.COMBO),
        AnimationSpec("combo_spiral_dance", "رقصة حلزونية", "Spiral Dance", AnimationCategory.COMBO),

        // === 5. STROKE & SPECIAL (20) ===
        AnimationSpec("trim_draw_fast", "رسم سريع", "Fast Draw", AnimationCategory.STROKE, usesTrim = true),
        AnimationSpec("trim_draw_slow", "رسم بطيء", "Slow Draw", AnimationCategory.STROKE, usesTrim = true),
        AnimationSpec("trim_reverse", "مسح عكسي", "Reverse Erase", AnimationCategory.STROKE, usesTrim = true),
        AnimationSpec("trim_center_out", "رسم من المنتصف", "Center Draw", AnimationCategory.STROKE, usesTrim = true),
        AnimationSpec("trim_chase", "مطاردة نيون", "Neon Chase", AnimationCategory.STROKE, usesTrim = true),
        AnimationSpec("trim_double_sweep", "لمعة مزدوجة", "Double Sweep", AnimationCategory.STROKE, usesTrim = true),
        AnimationSpec("trim_tracer", "متتبع ضوئي", "Light Tracer", AnimationCategory.STROKE, usesTrim = true),
        AnimationSpec("trim_type_pop", "ظهور كتابي", "Type Reveal", AnimationCategory.STROKE, usesTrim = true),
        AnimationSpec("trim_scan", "مسح ليزر", "Laser Scan", AnimationCategory.STROKE, usesTrim = true),
        AnimationSpec("trim_laser_cut", "قطع ليزر", "Laser Cut", AnimationCategory.STROKE, usesTrim = true),
        AnimationSpec("trim_dash_march", "خطوط متحركة", "Dash March", AnimationCategory.STROKE, usesTrim = true),
        AnimationSpec("trim_pulse_draw", "رسم نابض", "Pulse Draw", AnimationCategory.STROKE, usesTrim = true),
        AnimationSpec("spec_echo_fade", "صدى ناعم", "Echo Fade", AnimationCategory.STROKE),
        AnimationSpec("spec_ghost", "طيف متلاشي", "Ghost Fade", AnimationCategory.STROKE),
        AnimationSpec("spec_radar", "رادار دوار", "Radar Sweep", AnimationCategory.STROKE, usesTrim = true),
        AnimationSpec("spec_sparkle", "بريق نجمي", "Starlight", AnimationCategory.STROKE),
        AnimationSpec("spec_cyber_shift", "إزاحة سايبر", "Cyber Shift", AnimationCategory.STROKE),
        AnimationSpec("spec_tilt_3d", "إمالة 3D", "3D Tilt", AnimationCategory.STROKE),
        AnimationSpec("spec_zoom_shake", "زووم + هزة", "Zoom + Shake", AnimationCategory.STROKE),
        AnimationSpec("spec_dramatic", "توقف درامي", "Dramatic Hold", AnimationCategory.STROKE)
    )

    fun byId(id: String): AnimationSpec = all.firstOrNull { it.id == id } ?: all.first()

    fun byCategory(cat: AnimationCategory): List<AnimationSpec> = all.filter { it.category == cat }

    fun buildTrimIfNeeded(motion: LayerMotion, op: Int): JSONObject? {
        val spec = byId(motion.animationId)
        if (!spec.usesTrim) return null
        val safeOp = op.coerceAtLeast(24)
        val s = motion.startFrame.coerceIn(0, safeOp - 12)
        val e = motion.endFrame.coerceIn(s + 12, safeOp)
        val mid = (s + e) / 2

        return when (spec.id) {
            "trim_draw_fast" -> trimObj(0.0, animNum(listOf(0 to 0.0, s to 0.0, (s + (e - s) / 3).coerceAtLeast(s + 8) to 100.0, safeOp to 100.0)), 0.0)
            "trim_draw_slow", "trim_type_pop", "trim_pulse_draw" -> trimObj(0.0, animNum(listOf(0 to 0.0, s to 0.0, e to 100.0, safeOp to 100.0)), 0.0)
            "trim_reverse" -> trimObj(0.0, animNum(listOf(0 to 100.0, s to 100.0, e to 0.0, safeOp to 0.0)), 0.0)
            "trim_center_out" -> trimObj(
                animNum(listOf(0 to 50.0, s to 50.0, e to 0.0, safeOp to 0.0)),
                animNum(listOf(0 to 50.0, s to 50.0, e to 100.0, safeOp to 100.0)),
                0.0
            )
            "trim_chase", "trim_tracer", "spec_radar" -> trimObj(0.0, 32.0, animNum(listOf(0 to 0.0, safeOp to 360.0)))
            "trim_double_sweep" -> trimObj(0.0, 22.0, animNum(listOf(0 to 0.0, safeOp to 720.0)))
            "trim_scan", "trim_laser_cut" -> trimObj(
                animNum(listOf(0 to 0.0, mid to 0.0, e to 100.0, safeOp to 100.0)),
                animNum(listOf(0 to 0.0, s to 0.0, mid to 100.0, safeOp to 100.0)),
                0.0
            )
            "trim_dash_march" -> trimObj(0.0, 55.0, animNum(listOf(0 to 0.0, safeOp to 360.0)))
            else -> trimObj(0.0, animNum(listOf(0 to 0.0, s to 0.0, e to 100.0, safeOp to 100.0)), 0.0)
        }
    }

    fun buildTransform(layer: TgsLayer, op: Int): JSONObject {
        val safeOp = op.coerceAtLeast(24)
        val bx = layer.posX.toDouble()
        val by = layer.posY.toDouble()
        val bs = layer.scale * 100.0
        val sxSign = if (layer.flipX) -1.0 else 1.0
        val sySign = if (layer.flipY) -1.0 else 1.0
        val br = layer.rotation.toDouble()
        val bo = layer.opacity.toDouble().coerceIn(0.0, 100.0)
        val m = layer.motion
        val s = m.startFrame.coerceIn(0, safeOp - 12)
        val e = m.endFrame.coerceIn(s + 12, safeOp)
        val mid = (s + e) / 2
        val amp = m.intensity.coerceIn(0.3f, 2.5f).toDouble()
        val id = m.animationId

        fun pos(x: Double = bx, y: Double = by) = doubleArrayOf(x, y, 0.0)
        fun sc(sx: Double = bs, sy: Double = bs) = doubleArrayOf(sx * sxSign, sy * sySign, 100.0)
        fun buildTr(
            posAnim: JSONObject? = null,
            scaleAnim: JSONObject? = null,
            rotAnim: JSONObject? = null,
            opAnim: JSONObject? = null
        ): JSONObject = tr(
            bx = bx,
            by = by,
            bsX = bs * sxSign,
            bsY = bs * sySign,
            br = br,
            opacity = bo,
            posAnim = posAnim,
            scaleAnim = scaleAnim,
            rotAnim = rotAnim,
            opAnim = opAnim
        )

        return when (id) {
            // === IN ===
            "in_fade" -> buildTr(opAnim = animNum(listOf(0 to 0.0, s to 0.0, (s + 24).coerceAtMost(e) to bo, safeOp to bo)))
            "in_zoom" -> buildTr(
                scaleAnim = animVec(listOf(0 to sc(bs * 0.2, bs * 0.2), s to sc(bs * 0.2, bs * 0.2), (s + 22).coerceAtMost(e) to sc(), safeOp to sc())),
                opAnim = animNum(listOf(0 to 0.0, s to 0.0, (s + 10).coerceAtMost(e) to bo, safeOp to bo))
            )
            "in_pop", "in_bounce", "combo_elastic_pop" -> buildTr(
                scaleAnim = animVec(listOf(0 to sc(bs * 0.3, bs * 0.3), s to sc(bs * 0.3, bs * 0.3), (s + 12).coerceAtMost(e) to sc(bs * 1.18, bs * 1.18), (s + 22).coerceAtMost(e) to sc(bs * 0.94, bs * 0.94), (s + 30).coerceAtMost(e) to sc(), safeOp to sc())),
                opAnim = animNum(listOf(0 to 0.0, (s - 1).coerceAtLeast(0) to 0.0, (s + 6).coerceAtMost(e) to bo, safeOp to bo))
            )
            "in_drop" -> buildTr(
                posAnim = animVec(listOf(0 to pos(bx, by - 220 * amp), s to pos(bx, by - 220 * amp), (s + 22).coerceAtMost(e) to pos(), safeOp to pos())),
                opAnim = animNum(listOf(0 to 0.0, s to 0.0, (s + 10).coerceAtMost(e) to bo, safeOp to bo))
            )
            "in_rise" -> buildTr(
                posAnim = animVec(listOf(0 to pos(bx, by + 220 * amp), s to pos(bx, by + 220 * amp), (s + 22).coerceAtMost(e) to pos(), safeOp to pos())),
                opAnim = animNum(listOf(0 to 0.0, s to 0.0, (s + 10).coerceAtMost(e) to bo, safeOp to bo))
            )
            "in_slide_left", "in_whip_left" -> buildTr(
                posAnim = animVec(listOf(0 to pos(bx + 260 * amp, by), s to pos(bx + 260 * amp, by), (s + 18).coerceAtMost(e) to pos(), safeOp to pos())),
                opAnim = animNum(listOf(0 to 0.0, s to 0.0, (s + 8).coerceAtMost(e) to bo, safeOp to bo))
            )
            "in_slide_right", "in_whip_right" -> buildTr(
                posAnim = animVec(listOf(0 to pos(bx - 260 * amp, by), s to pos(bx - 260 * amp, by), (s + 18).coerceAtMost(e) to pos(), safeOp to pos())),
                opAnim = animNum(listOf(0 to 0.0, s to 0.0, (s + 8).coerceAtMost(e) to bo, safeOp to bo))
            )
            "in_spin", "in_spiral" -> buildTr(
                scaleAnim = animVec(listOf(0 to sc(10.0, 10.0), s to sc(10.0, 10.0), (s + 26).coerceAtMost(e) to sc(), safeOp to sc())),
                rotAnim = animNum(listOf(0 to br - 360.0, s to br - 360.0, (s + 26).coerceAtMost(e) to br, safeOp to br)),
                opAnim = animNum(listOf(0 to 0.0, s to 0.0, (s + 10).coerceAtMost(e) to bo, safeOp to bo))
            )
            "in_flip_x", "in_expand_h" -> buildTr(scaleAnim = animVec(listOf(0 to sc(0.0, bs), s to sc(0.0, bs), (s + 20).coerceAtMost(e) to sc(), safeOp to sc())))
            "in_flip_y", "in_expand_v" -> buildTr(scaleAnim = animVec(listOf(0 to sc(bs, 0.0), s to sc(bs, 0.0), (s + 20).coerceAtMost(e) to sc(), safeOp to sc())))
            "in_elastic", "in_rubber" -> buildTr(scaleAnim = animVec(listOf(0 to sc(bs * 1.4, bs * 0.6), s to sc(bs * 1.4, bs * 0.6), (s + 12).coerceAtMost(e) to sc(bs * 0.8, bs * 1.25), (s + 24).coerceAtMost(e) to sc(), safeOp to sc())))
            "in_flash" -> buildTr(opAnim = animNum(listOf(0 to 0.0, s to 0.0, (s + 4).coerceAtMost(e) to bo, (s + 8).coerceAtMost(e) to 15.0, (s + 12).coerceAtMost(e) to bo, safeOp to bo)))

            // === OUT ===
            "out_fade" -> buildTr(opAnim = animNum(listOf(0 to bo, (e - 24).coerceAtLeast(s) to bo, e to 0.0, safeOp to 0.0)))
            "out_zoom", "out_implode" -> buildTr(
                scaleAnim = animVec(listOf(0 to sc(), (e - 22).coerceAtLeast(s) to sc(), e to sc(bs * 1.9, bs * 1.9), safeOp to sc(bs * 1.9, bs * 1.9))),
                opAnim = animNum(listOf(0 to bo, (e - 22).coerceAtLeast(s) to bo, e to 0.0, safeOp to 0.0))
            )
            "out_pop", "out_shrink" -> buildTr(
                scaleAnim = animVec(listOf(0 to sc(), (e - 20).coerceAtLeast(s) to sc(), e to sc(0.0, 0.0), safeOp to sc(0.0, 0.0))),
                opAnim = animNum(listOf(0 to bo, (e - 8).coerceAtLeast(s) to bo, e to 0.0, safeOp to 0.0))
            )
            "out_drop_fade", "out_fall_tilt" -> buildTr(
                posAnim = animVec(listOf(0 to pos(), s to pos(), (s + 22).coerceAtMost(e) to pos(bx, by + 150 * amp), (e - 16).coerceAtLeast((s + 22).coerceAtMost(e)) to pos(bx, by - 24.0), e to pos(), safeOp to pos())),
                rotAnim = animNum(listOf(0 to br, s to br, (s + 22).coerceAtMost(e) to br - 12.0, e to br, safeOp to br)),
                opAnim = animNum(listOf(0 to bo, s to bo, (s + 20).coerceAtMost(e) to 0.0, (e - 16).coerceAtLeast((s + 21).coerceAtMost(e)) to 0.0, e to bo, safeOp to bo))
            )
            "out_fly_up", "out_rise_fade" -> buildTr(
                posAnim = animVec(listOf(0 to pos(), (e - 24).coerceAtLeast(s) to pos(), e to pos(bx, by - 240 * amp), safeOp to pos(bx, by - 240 * amp))),
                opAnim = animNum(listOf(0 to bo, (e - 24).coerceAtLeast(s) to bo, e to 0.0, safeOp to 0.0))
            )
            "out_slide_left", "out_whip_left" -> buildTr(
                posAnim = animVec(listOf(0 to pos(), (e - 20).coerceAtLeast(s) to pos(), e to pos(bx - 280 * amp, by), safeOp to pos(bx - 280 * amp, by))),
                opAnim = animNum(listOf(0 to bo, (e - 18).coerceAtLeast(s) to bo, e to 0.0, safeOp to 0.0))
            )
            "out_slide_right", "out_whip_right" -> buildTr(
                posAnim = animVec(listOf(0 to pos(), (e - 20).coerceAtLeast(s) to pos(), e to pos(bx + 280 * amp, by), safeOp to pos(bx + 280 * amp, by))),
                opAnim = animNum(listOf(0 to bo, (e - 18).coerceAtLeast(s) to bo, e to 0.0, safeOp to 0.0))
            )
            "out_spin", "out_spiral", "out_flip" -> buildTr(
                scaleAnim = animVec(listOf(0 to sc(), (e - 24).coerceAtLeast(s) to sc(), e to sc(0.0, 0.0), safeOp to sc(0.0, 0.0))),
                rotAnim = animNum(listOf(0 to br, (e - 24).coerceAtLeast(s) to br, e to br + 360.0, safeOp to br + 360.0))
            )
            "out_collapse_h" -> buildTr(scaleAnim = animVec(listOf(0 to sc(), (e - 18).coerceAtLeast(s) to sc(), e to sc(0.0, bs), safeOp to sc(0.0, bs))))
            "out_collapse_v" -> buildTr(scaleAnim = animVec(listOf(0 to sc(), (e - 18).coerceAtLeast(s) to sc(), e to sc(bs, 0.0), safeOp to sc(bs, 0.0))))
            "out_blink", "out_glitch" -> buildTr(opAnim = animNum(listOf(0 to bo, (e - 18).coerceAtLeast(s) to bo, (e - 12).coerceAtLeast(s) to 10.0, (e - 6).coerceAtLeast(s) to bo, e to 0.0, safeOp to 0.0)))

            // === LOOP ===
            "loop_pulse", "loop_zoom_breath", "combo_shockwave", "combo_energy" -> buildTr(
                scaleAnim = animVec(listOf(0 to sc(), safeOp / 2 to sc(bs * (1.0 + 0.16 * amp), bs * (1.0 + 0.16 * amp)), safeOp to sc()))
            )
            "loop_heartbeat", "combo_double_beat" -> buildTr(
                scaleAnim = animVec(listOf(0 to sc(), safeOp / 8 to sc(bs * 1.18, bs * 1.18), safeOp / 4 to sc(), (safeOp * 3) / 8 to sc(bs * 1.14, bs * 1.14), safeOp / 2 to sc(), safeOp to sc()))
            )
            "loop_spin_cw" -> buildTr(rotAnim = animNum(listOf(0 to br, safeOp to br + 360.0 * round(amp).coerceAtLeast(1.0))))
            "loop_spin_ccw" -> buildTr(rotAnim = animNum(listOf(0 to br, safeOp to br - 360.0 * round(amp).coerceAtLeast(1.0))))
            "loop_float", "loop_hover", "combo_levitate" -> buildTr(posAnim = animVec(listOf(0 to pos(), safeOp / 2 to pos(bx, by - 26.0 * amp), safeOp to pos())))
            "loop_float_fast", "combo_wave_dance" -> buildTr(posAnim = animVec(listOf(0 to pos(), safeOp / 4 to pos(bx, by - 24 * amp), safeOp / 2 to pos(), (safeOp * 3) / 4 to pos(bx, by + 24 * amp), safeOp to pos())))
            "loop_swing", "loop_tilt_rock", "combo_pendulum_in" -> buildTr(rotAnim = animNum(listOf(0 to br, safeOp / 4 to br + 16 * amp, safeOp / 2 to br, (safeOp * 3) / 4 to br - 16 * amp, safeOp to br)))
            "loop_wiggle", "combo_tiktok_shake", "spec_zoom_shake" -> buildTr(rotAnim = animNum(listOf(0 to br, safeOp / 6 to br + 10 * amp, safeOp / 3 to br - 10 * amp, safeOp / 2 to br + 8 * amp, (safeOp * 2) / 3 to br - 8 * amp, safeOp to br)))
            "loop_shake_soft", "loop_shake_hard", "combo_glitch_twitch", "spec_cyber_shift" -> {
                val dx = if (id.contains("hard")) 18.0 * amp else 9.0 * amp
                buildTr(posAnim = animVec(listOf(0 to pos(), safeOp / 6 to pos(bx - dx, by), safeOp / 3 to pos(bx + dx, by), safeOp / 2 to pos(bx - dx, by), (safeOp * 2) / 3 to pos(bx + dx, by), safeOp to pos())))
            }
            "loop_jelly", "loop_squish", "combo_rubber_loop", "combo_jello" -> buildTr(
                scaleAnim = animVec(listOf(0 to sc(), safeOp / 4 to sc(bs * 1.15, bs * 0.86), safeOp / 2 to sc(bs * 0.88, bs * 1.14), (safeOp * 3) / 4 to sc(bs * 1.08, bs * 0.92), safeOp to sc()))
            )
            "loop_breathe", "spec_echo_fade", "spec_ghost" -> buildTr(opAnim = animNum(listOf(0 to bo, safeOp / 2 to bo * 0.35, safeOp to bo)))
            "loop_neon_blink", "combo_cyber_flicker", "spec_sparkle" -> buildTr(opAnim = animNum(listOf(0 to bo, safeOp / 5 to bo * 0.2, (safeOp * 2) / 5 to bo, (safeOp * 3) / 5 to bo * 0.2, (safeOp * 4) / 5 to bo, safeOp to bo)))
            "loop_strobe" -> buildTr(opAnim = animNum((0..8).map { i -> (safeOp * i / 8) to (if (i % 2 == 0) bo else 15.0) }))
            "loop_orbit", "combo_spiral_dance" -> {
                val rad = 28.0 * amp
                val pts = (0..8).map { i ->
                    val a = (i / 8.0) * 2.0 * PI
                    (safeOp * i / 8) to pos(bx + rad * cos(a), by + rad * sin(a))
                }
                buildTr(posAnim = animVec(pts))
            }
            "loop_figure8" -> {
                val rad = 32.0 * amp
                val pts = (0..8).map { i ->
                    val t = (i / 8.0) * 2.0 * PI
                    (safeOp * i / 8) to pos(bx + rad * sin(t), by + (rad * 0.55) * sin(2 * t))
                }
                buildTr(posAnim = animVec(pts))
            }

            // === COMBO & SPECIAL ===
            "combo_drop_rebound" -> buildTr(posAnim = animVec(listOf(0 to pos(bx, by - 140 * amp), safeOp / 3 to pos(bx, by + 20.0), safeOp / 2 to pos(bx, by - 25.0), (safeOp * 2) / 3 to pos(), safeOp to pos())))
            "combo_zoom_punch", "combo_whip_zoom" -> buildTr(
                scaleAnim = animVec(listOf(0 to sc(), safeOp / 6 to sc(bs * 1.32, bs * 1.32), safeOp / 3 to sc(bs * 0.92, bs * 0.92), safeOp / 2 to sc(), safeOp to sc()))
            )
            "combo_spin_pop", "combo_bounce_spin", "combo_flip_land" -> buildTr(
                scaleAnim = animVec(listOf(0 to sc(bs * 0.4, bs * 0.4), safeOp / 3 to sc(bs * 1.15, bs * 1.15), safeOp / 2 to sc(), safeOp to sc())),
                rotAnim = animNum(listOf(0 to br, safeOp / 2 to br + 360.0, safeOp to br + 360.0))
            )
            "spec_tilt_3d" -> buildTr(
                scaleAnim = animVec(listOf(0 to sc(), safeOp / 2 to sc(bs * 0.72, bs), safeOp to sc())),
                rotAnim = animNum(listOf(0 to br, safeOp / 2 to br + 12.0, safeOp to br))
            )
            "combo_cinema", "spec_dramatic" -> buildTr(
                scaleAnim = animVec(listOf(0 to sc(bs * 0.92, bs * 0.92), mid to sc(bs * 1.06, bs * 1.06), safeOp to sc(bs * 0.92, bs * 0.92)))
            )

            else -> buildTr()
        }
    }

    private fun tr(
        bx: Double,
        by: Double,
        bsX: Double,
        bsY: Double,
        br: Double,
        opacity: Double,
        posAnim: JSONObject? = null,
        scaleAnim: JSONObject? = null,
        rotAnim: JSONObject? = null,
        opAnim: JSONObject? = null
    ): JSONObject = JSONObject().apply {
        put("o", opAnim ?: staticProp(round1(opacity)))
        put("r", rotAnim ?: staticProp(round1(br)))
        put("p", posAnim ?: staticProp(JSONArray(listOf(round1(bx), round1(by), 0.0))))
        put("a", staticProp(JSONArray(listOf(0.0, 0.0, 0.0))))
        put("s", scaleAnim ?: staticProp(JSONArray(listOf(round1(bsX), round1(bsY), 100.0))))
    }

    private fun staticProp(v: Any) = JSONObject().apply { put("a", 0); put("k", v) }

    private fun animNum(frames: List<Pair<Int, Double>>): JSONObject {
        val dedup = deduplicateFrames(frames)
        val arr = JSONArray()
        dedup.forEachIndexed { i, (t, v) ->
            arr.put(JSONObject().apply {
                put("t", t)
                put("s", JSONArray(listOf(round1(v))))
                if (i < dedup.lastIndex) {
                    put("o", JSONObject().apply { put("x", JSONArray(listOf(0.35))); put("y", JSONArray(listOf(0.0))) })
                    put("i", JSONObject().apply { put("x", JSONArray(listOf(0.65))); put("y", JSONArray(listOf(1.0))) })
                }
            })
        }
        return JSONObject().apply { put("a", 1); put("k", arr) }
    }

    private fun animVec(frames: List<Pair<Int, DoubleArray>>): JSONObject {
        val dedup = deduplicateFrames(frames)
        val arr = JSONArray()
        dedup.forEachIndexed { i, (t, v) ->
            val dim = v.size
            arr.put(JSONObject().apply {
                put("t", t)
                put("s", JSONArray(v.map { round1(it) }))
                if (i < dedup.lastIndex) {
                    put("o", JSONObject().apply { put("x", JSONArray(List(dim) { 0.35 })); put("y", JSONArray(List(dim) { 0.0 })) })
                    put("i", JSONObject().apply { put("x", JSONArray(List(dim) { 0.65 })); put("y", JSONArray(List(dim) { 1.0 })) })
                }
            })
        }
        return JSONObject().apply { put("a", 1); put("k", arr) }
    }

    private fun <T> deduplicateFrames(frames: List<Pair<Int, T>>): List<Pair<Int, T>> {
        val out = mutableListOf<Pair<Int, T>>()
        for (f in frames) {
            if (out.isNotEmpty() && out.last().first == f.first) {
                out[out.lastIndex] = f
            } else {
                out.add(f)
            }
        }
        return out
    }

    private fun trimObj(start: Any, end: Any, offset: Any) = JSONObject().apply {
        put("ty", "tm")
        put("nm", "AnimTrim")
        put("s", if (start is JSONObject) start else staticProp(start))
        put("e", if (end is JSONObject) end else staticProp(end))
        put("o", if (offset is JSONObject) offset else staticProp(offset))
        put("m", 1)
    }

    private fun round1(v: Double) = round(v * 10.0) / 10.0
}
