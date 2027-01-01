package com.mgneg.tgsstudio.engine

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.round
import kotlin.math.sin

enum class AnimationCategory(val labelAr: String) {
    IN("دخول (20)"),
    OUT("خروج (20)"),
    LOOP("مستمر (20)"),
    COMBO("كومبو CapCut (20)"),
    STROKE("مسار وخاص (20)")
}

data class AnimationSpec(
    val id: String,
    val labelAr: String,
    val category: AnimationCategory,
    val usesTrim: Boolean = false
)

/**
 * 100 CapCut-inspired ready-to-use vector animations, all compiled into
 * 100% Telegram TGS-compliant Lottie keyframes (no unsupported expressions/blur).
 */
object AnimationLibrary {

    val all: List<AnimationSpec> = listOf(
        // === 1. IN (20) ===
        AnimationSpec("none", "بدون حركة", AnimationCategory.IN),
        AnimationSpec("in_fade", "ظهور ناعم", AnimationCategory.IN),
        AnimationSpec("in_zoom", "تكبير دخول", AnimationCategory.IN),
        AnimationSpec("in_pop", "انبثاق Pop", AnimationCategory.IN),
        AnimationSpec("in_bounce", "دخول مرتد", AnimationCategory.IN),
        AnimationSpec("in_drop", "سقوط من أعلى", AnimationCategory.IN),
        AnimationSpec("in_rise", "صعود من أسفل", AnimationCategory.IN),
        AnimationSpec("in_slide_left", "انزلاق يسار", AnimationCategory.IN),
        AnimationSpec("in_slide_right", "انزلاق يمين", AnimationCategory.IN),
        AnimationSpec("in_spin", "دوران دخول", AnimationCategory.IN),
        AnimationSpec("in_flip_x", "قلب أفقي", AnimationCategory.IN),
        AnimationSpec("in_flip_y", "قلب رأسي", AnimationCategory.IN),
        AnimationSpec("in_elastic", "مطاطي Elastic", AnimationCategory.IN),
        AnimationSpec("in_whip_left", "سحب سريع يسار", AnimationCategory.IN),
        AnimationSpec("in_whip_right", "سحب سريع يمين", AnimationCategory.IN),
        AnimationSpec("in_spiral", "حلزوني دخول", AnimationCategory.IN),
        AnimationSpec("in_rubber", "تمدد مطاطي", AnimationCategory.IN),
        AnimationSpec("in_flash", "وميض دخول", AnimationCategory.IN),
        AnimationSpec("in_expand_h", "توسع أفقي", AnimationCategory.IN),
        AnimationSpec("in_expand_v", "توسع رأسي", AnimationCategory.IN),

        // === 2. OUT (20) ===
        AnimationSpec("out_fade", "اختفاء ناعم", AnimationCategory.OUT),
        AnimationSpec("out_zoom", "تكبير واختفاء", AnimationCategory.OUT),
        AnimationSpec("out_pop", "انكماش Pop", AnimationCategory.OUT),
        AnimationSpec("out_drop_fade", "سقوط واختفاء", AnimationCategory.OUT),
        AnimationSpec("out_fly_up", "طيران لأعلى", AnimationCategory.OUT),
        AnimationSpec("out_slide_left", "خروج يسار", AnimationCategory.OUT),
        AnimationSpec("out_slide_right", "خروج يمين", AnimationCategory.OUT),
        AnimationSpec("out_spin", "دوران خروج", AnimationCategory.OUT),
        AnimationSpec("out_shrink", "تلاشي للداخل", AnimationCategory.OUT),
        AnimationSpec("out_implode", "انفجار داخلي", AnimationCategory.OUT),
        AnimationSpec("out_whip_left", "سحب خروج يسار", AnimationCategory.OUT),
        AnimationSpec("out_whip_right", "سحب خروج يمين", AnimationCategory.OUT),
        AnimationSpec("out_spiral", "حلزوني خروج", AnimationCategory.OUT),
        AnimationSpec("out_flip", "قلب خروج", AnimationCategory.OUT),
        AnimationSpec("out_blink", "وميض واختفاء", AnimationCategory.OUT),
        AnimationSpec("out_fall_tilt", "سقوط مائل", AnimationCategory.OUT),
        AnimationSpec("out_rise_fade", "صعود وتلاشي", AnimationCategory.OUT),
        AnimationSpec("out_collapse_h", "طي أفقي", AnimationCategory.OUT),
        AnimationSpec("out_collapse_v", "طي رأسي", AnimationCategory.OUT),
        AnimationSpec("out_glitch", "تقطع خروج", AnimationCategory.OUT),

        // === 3. LOOP (20) ===
        AnimationSpec("loop_pulse", "نبض ناعم", AnimationCategory.LOOP),
        AnimationSpec("loop_heartbeat", "نبضة قلب", AnimationCategory.LOOP),
        AnimationSpec("loop_spin_cw", "دوران 360° يمين", AnimationCategory.LOOP),
        AnimationSpec("loop_spin_ccw", "دوران 360° يسار", AnimationCategory.LOOP),
        AnimationSpec("loop_float", "طفو ناعم", AnimationCategory.LOOP),
        AnimationSpec("loop_float_fast", "طفو سريع", AnimationCategory.LOOP),
        AnimationSpec("loop_swing", "بندول ناعم", AnimationCategory.LOOP),
        AnimationSpec("loop_wiggle", "اهتزاز مرح", AnimationCategory.LOOP),
        AnimationSpec("loop_shake_soft", "رعشة خفيفة", AnimationCategory.LOOP),
        AnimationSpec("loop_shake_hard", "رعشة قوية", AnimationCategory.LOOP),
        AnimationSpec("loop_jelly", "جيلي Jelly", AnimationCategory.LOOP),
        AnimationSpec("loop_breathe", "تنفس شفافية", AnimationCategory.LOOP),
        AnimationSpec("loop_neon_blink", "وميض نيون", AnimationCategory.LOOP),
        AnimationSpec("loop_strobe", "فلاش ستروب", AnimationCategory.LOOP),
        AnimationSpec("loop_orbit", "مدار دائري", AnimationCategory.LOOP),
        AnimationSpec("loop_figure8", "مسار ∞", AnimationCategory.LOOP),
        AnimationSpec("loop_tilt_rock", "تأرجح مائل", AnimationCategory.LOOP),
        AnimationSpec("loop_zoom_breath", "تكبير وتصغير", AnimationCategory.LOOP),
        AnimationSpec("loop_squish", "ضغط وتمدد", AnimationCategory.LOOP),
        AnimationSpec("loop_hover", "تحليق متزن", AnimationCategory.LOOP),

        // === 4. COMBO CAPCUT (20) ===
        AnimationSpec("combo_drop_rebound", "سقوط وارتداد", AnimationCategory.COMBO),
        AnimationSpec("combo_zoom_punch", "لكمة زووم", AnimationCategory.COMBO),
        AnimationSpec("combo_tiktok_shake", "هزة تيك توك", AnimationCategory.COMBO),
        AnimationSpec("combo_pendulum_in", "بندول دخول", AnimationCategory.COMBO),
        AnimationSpec("combo_elastic_pop", "انبثاق مطاطي", AnimationCategory.COMBO),
        AnimationSpec("combo_spin_pop", "دوران + انبثاق", AnimationCategory.COMBO),
        AnimationSpec("combo_glitch_twitch", "تقطع سايبر", AnimationCategory.COMBO),
        AnimationSpec("combo_cyber_flicker", "وميض سايبر", AnimationCategory.COMBO),
        AnimationSpec("combo_bounce_spin", "ارتداد ودوران", AnimationCategory.COMBO),
        AnimationSpec("combo_wave_dance", "رقصة الموجة", AnimationCategory.COMBO),
        AnimationSpec("combo_shockwave", "موجة صدمة", AnimationCategory.COMBO),
        AnimationSpec("combo_whip_zoom", "زووم خاطف", AnimationCategory.COMBO),
        AnimationSpec("combo_flip_land", "شقلبة وهبوط", AnimationCategory.COMBO),
        AnimationSpec("combo_levitate", "ارتفاع سحري", AnimationCategory.COMBO),
        AnimationSpec("combo_rubber_loop", "مطاط مستمر", AnimationCategory.COMBO),
        AnimationSpec("combo_double_beat", "نبض مزدوج", AnimationCategory.COMBO),
        AnimationSpec("combo_jello", "ارتجاج جيلي", AnimationCategory.COMBO),
        AnimationSpec("combo_cinema", "كشف سينمائي", AnimationCategory.COMBO),
        AnimationSpec("combo_energy", "شحنة طاقة", AnimationCategory.COMBO),
        AnimationSpec("combo_spiral_dance", "رقصة حلزونية", AnimationCategory.COMBO),

        // === 5. STROKE & SPECIAL (20) ===
        AnimationSpec("trim_draw_fast", "رسم سريع", AnimationCategory.STROKE, usesTrim = true),
        AnimationSpec("trim_draw_slow", "رسم بطيء", AnimationCategory.STROKE, usesTrim = true),
        AnimationSpec("trim_reverse", "مسح عكسي", AnimationCategory.STROKE, usesTrim = true),
        AnimationSpec("trim_center_out", "رسم من المنتصف", AnimationCategory.STROKE, usesTrim = true),
        AnimationSpec("trim_chase", "مطاردة نيون", AnimationCategory.STROKE, usesTrim = true),
        AnimationSpec("trim_double_sweep", "لمعة مزدوجة", AnimationCategory.STROKE, usesTrim = true),
        AnimationSpec("trim_tracer", "متتبع ضوئي", AnimationCategory.STROKE, usesTrim = true),
        AnimationSpec("trim_type_pop", "ظهور كتابي", AnimationCategory.STROKE, usesTrim = true),
        AnimationSpec("trim_scan", "مسح ليزر", AnimationCategory.STROKE, usesTrim = true),
        AnimationSpec("trim_laser_cut", "قطع ليزر", AnimationCategory.STROKE, usesTrim = true),
        AnimationSpec("trim_dash_march", "خطوط متحركة", AnimationCategory.STROKE, usesTrim = true),
        AnimationSpec("trim_pulse_draw", "رسم نابض", AnimationCategory.STROKE, usesTrim = true),
        AnimationSpec("spec_echo_fade", "صدى ناعم", AnimationCategory.STROKE),
        AnimationSpec("spec_ghost", "طيف متلاشي", AnimationCategory.STROKE),
        AnimationSpec("spec_radar", "رادار دوار", AnimationCategory.STROKE, usesTrim = true),
        AnimationSpec("spec_sparkle", "بريق نجمي", AnimationCategory.STROKE),
        AnimationSpec("spec_cyber_shift", "إزاحة سايبر", AnimationCategory.STROKE),
        AnimationSpec("spec_tilt_3d", "إمالة 3D", AnimationCategory.STROKE),
        AnimationSpec("spec_zoom_shake", "زووم + هزة", AnimationCategory.STROKE),
        AnimationSpec("spec_dramatic", "توقف درامي", AnimationCategory.STROKE)
    )

    fun byId(id: String): AnimationSpec = all.firstOrNull { it.id == id } ?: all.first()

    fun byCategory(cat: AnimationCategory): List<AnimationSpec> = all.filter { it.category == cat }

    fun buildTrimIfNeeded(motion: LayerMotion, op: Int): JSONObject? {
        val spec = byId(motion.animationId)
        if (!spec.usesTrim) return null
        val s = motion.startFrame.coerceIn(0, op - 12)
        val e = motion.endFrame.coerceIn(s + 12, op)
        val mid = (s + e) / 2

        return when (spec.id) {
            "trim_draw_fast" -> trimObj(0.0, animNum(listOf(0 to 0.0, s to 0.0, (s + (e - s) / 3).coerceAtLeast(s + 8) to 100.0, op to 100.0)), 0.0)
            "trim_draw_slow", "trim_type_pop", "trim_pulse_draw" -> trimObj(0.0, animNum(listOf(0 to 0.0, s to 0.0, e to 100.0, op to 100.0)), 0.0)
            "trim_reverse" -> trimObj(0.0, animNum(listOf(0 to 100.0, s to 100.0, e to 0.0, op to 0.0)), 0.0)
            "trim_center_out" -> trimObj(
                animNum(listOf(0 to 50.0, s to 50.0, e to 0.0, op to 0.0)),
                animNum(listOf(0 to 50.0, s to 50.0, e to 100.0, op to 100.0)),
                0.0
            )
            "trim_chase", "trim_tracer", "spec_radar" -> trimObj(0.0, 32.0, animNum(listOf(0 to 0.0, op to 360.0)))
            "trim_double_sweep" -> trimObj(0.0, 22.0, animNum(listOf(0 to 0.0, op to 720.0)))
            "trim_scan", "trim_laser_cut" -> trimObj(
                animNum(listOf(0 to 0.0, mid to 0.0, e to 100.0, op to 100.0)),
                animNum(listOf(0 to 0.0, s to 0.0, mid to 100.0, op to 100.0)),
                0.0
            )
            "trim_dash_march" -> trimObj(0.0, 55.0, animNum(listOf(0 to 0.0, op to 360.0)))
            else -> trimObj(0.0, animNum(listOf(0 to 0.0, s to 0.0, e to 100.0, op to 100.0)), 0.0)
        }
    }

    fun buildTransform(layer: TgsLayer, op: Int): JSONObject {
        val bx = layer.posX.toDouble()
        val by = layer.posY.toDouble()
        val bs = layer.scale * 100.0
        val sxSign = if (layer.flipX) -1.0 else 1.0
        val sySign = if (layer.flipY) -1.0 else 1.0
        val br = layer.rotation.toDouble()
        val bo = layer.opacity.toDouble()
        val m = layer.motion
        val s = m.startFrame.coerceIn(0, op - 12)
        val e = m.endFrame.coerceIn(s + 12, op)
        val mid = (s + e) / 2
        val amp = m.intensity.coerceIn(0.3f, 2.5f).toDouble()
        val id = m.animationId

        fun pos(x: Double = bx, y: Double = by) = doubleArrayOf(x, y, 0.0)
        fun sc(sx: Double = bs, sy: Double = bs) = doubleArrayOf(sx * sxSign, sy * sySign, 100.0)

        return when (id) {
            // === IN ===
            "in_fade" -> tr(bx, by, bs, br, opAnim = animNum(listOf(0 to 0.0, s to 0.0, (s + 24).coerceAtMost(e) to bo, op to bo)))
            "in_zoom" -> tr(bx, by, bs, br, scAnim = animVec(listOf(0 to sc(bs * 0.2, bs * 0.2), s to sc(bs * 0.2, bs * 0.2), (s + 22).coerceAtMost(e) to sc(), op to sc())), opAnim = animNum(listOf(0 to 0.0, s to 0.0, (s + 10).coerceAtMost(e) to bo, op to bo)))
            "in_pop", "in_bounce", "combo_elastic_pop" -> tr(bx, by, bs, br, scAnim = animVec(listOf(0 to sc(bs * 0.3, bs * 0.3), s to sc(bs * 0.3, bs * 0.3), (s + 12).coerceAtMost(e) to sc(bs * 1.18, bs * 1.18), (s + 22).coerceAtMost(e) to sc(bs * 0.94, bs * 0.94), (s + 30).coerceAtMost(e) to sc(), op to sc())), opAnim = animNum(listOf(0 to 0.0, (s - 1).coerceAtLeast(0) to 0.0, (s + 6).coerceAtMost(e) to bo, op to bo)))
            "in_drop" -> tr(bx, by, bs, br, posAnim = animVec(listOf(0 to pos(bx, by - 220 * amp), s to pos(bx, by - 220 * amp), (s + 22).coerceAtMost(e) to pos(), op to pos())), opAnim = animNum(listOf(0 to 0.0, s to 0.0, (s + 10).coerceAtMost(e) to bo, op to bo)))
            "in_rise" -> tr(bx, by, bs, br, posAnim = animVec(listOf(0 to pos(bx, by + 220 * amp), s to pos(bx, by + 220 * amp), (s + 22).coerceAtMost(e) to pos(), op to pos())), opAnim = animNum(listOf(0 to 0.0, s to 0.0, (s + 10).coerceAtMost(e) to bo, op to bo)))
            "in_slide_left", "in_whip_left" -> tr(bx, by, bs, br, posAnim = animVec(listOf(0 to pos(bx + 260 * amp, by), s to pos(bx + 260 * amp, by), (s + 18).coerceAtMost(e) to pos(), op to pos())), opAnim = animNum(listOf(0 to 0.0, s to 0.0, (s + 8).coerceAtMost(e) to bo, op to bo)))
            "in_slide_right", "in_whip_right" -> tr(bx, by, bs, br, posAnim = animVec(listOf(0 to pos(bx - 260 * amp, by), s to pos(bx - 260 * amp, by), (s + 18).coerceAtMost(e) to pos(), op to pos())), opAnim = animNum(listOf(0 to 0.0, s to 0.0, (s + 8).coerceAtMost(e) to bo, op to bo)))
            "in_spin", "in_spiral" -> tr(bx, by, bs, br, scAnim = animVec(listOf(0 to sc(10.0, 10.0), s to sc(10.0, 10.0), (s + 26).coerceAtMost(e) to sc(), op to sc())), rotAnim = animNum(listOf(0 to br - 360.0, s to br - 360.0, (s + 26).coerceAtMost(e) to br, op to br)), opAnim = animNum(listOf(0 to 0.0, s to 0.0, (s + 10).coerceAtMost(e) to bo, op to bo)))
            "in_flip_x", "in_expand_h" -> tr(bx, by, bs, br, scAnim = animVec(listOf(0 to sc(0.0, bs), s to sc(0.0, bs), (s + 20).coerceAtMost(e) to sc(), op to sc())))
            "in_flip_y", "in_expand_v" -> tr(bx, by, bs, br, scAnim = animVec(listOf(0 to sc(bs, 0.0), s to sc(bs, 0.0), (s + 20).coerceAtMost(e) to sc(), op to sc())))
            "in_elastic", "in_rubber" -> tr(bx, by, bs, br, scAnim = animVec(listOf(0 to sc(bs * 1.4, bs * 0.6), s to sc(bs * 1.4, bs * 0.6), (s + 12).coerceAtMost(e) to sc(bs * 0.8, bs * 1.25), (s + 24).coerceAtMost(e) to sc(), op to sc())))
            "in_flash" -> tr(bx, by, bs, br, opAnim = animNum(listOf(0 to 0.0, s to 0.0, (s + 4).coerceAtMost(e) to bo, (s + 8).coerceAtMost(e) to 15.0, (s + 12).coerceAtMost(e) to bo, op to bo)))

            // === OUT ===
            "out_fade" -> tr(bx, by, bs, br, opAnim = animNum(listOf(0 to bo, (e - 24).coerceAtLeast(s) to bo, e to 0.0, op to 0.0)))
            "out_zoom", "out_implode" -> tr(bx, by, bs, br, scAnim = animVec(listOf(0 to sc(), (e - 22).coerceAtLeast(s) to sc(), e to sc(bs * 1.9, bs * 1.9), op to sc(bs * 1.9, bs * 1.9))), opAnim = animNum(listOf(0 to bo, (e - 22).coerceAtLeast(s) to bo, e to 0.0, op to 0.0)))
            "out_pop", "out_shrink" -> tr(bx, by, bs, br, scAnim = animVec(listOf(0 to sc(), (e - 20).coerceAtLeast(s) to sc(), e to sc(0.0, 0.0), op to sc(0.0, 0.0))), opAnim = animNum(listOf(0 to bo, (e - 8).coerceAtLeast(s) to bo, e to 0.0, op to 0.0)))
            "out_drop_fade", "out_fall_tilt" -> tr(bx, by, bs, br, posAnim = animVec(listOf(0 to pos(), s to pos(), (s + 22).coerceAtMost(e) to pos(bx, by + 150 * amp), (e - 16).coerceAtLeast(s + 22) to pos(bx, by - 24.0), e to pos(), op to pos())), rotAnim = animNum(listOf(0 to br, s to br, (s + 22).coerceAtMost(e) to br - 12.0, e to br, op to br)), opAnim = animNum(listOf(0 to bo, s to bo, (s + 20).coerceAtMost(e) to 0.0, (e - 16).coerceAtLeast(s + 21) to 0.0, e to bo, op to bo)))
            "out_fly_up", "out_rise_fade" -> tr(bx, by, bs, br, posAnim = animVec(listOf(0 to pos(), (e - 24).coerceAtLeast(s) to pos(), e to pos(bx, by - 240 * amp), op to pos(bx, by - 240 * amp))), opAnim = animNum(listOf(0 to bo, (e - 24).coerceAtLeast(s) to bo, e to 0.0, op to 0.0)))
            "out_slide_left", "out_whip_left" -> tr(bx, by, bs, br, posAnim = animVec(listOf(0 to pos(), (e - 20).coerceAtLeast(s) to pos(), e to pos(bx - 280 * amp, by), op to pos(bx - 280 * amp, by))), opAnim = animNum(listOf(0 to bo, (e - 18).coerceAtLeast(s) to bo, e to 0.0, op to 0.0)))
            "out_slide_right", "out_whip_right" -> tr(bx, by, bs, br, posAnim = animVec(listOf(0 to pos(), (e - 20).coerceAtLeast(s) to pos(), e to pos(bx + 280 * amp, by), op to pos(bx + 280 * amp, by))), opAnim = animNum(listOf(0 to bo, (e - 18).coerceAtLeast(s) to bo, e to 0.0, op to 0.0)))
            "out_spin", "out_spiral", "out_flip" -> tr(bx, by, bs, br, scAnim = animVec(listOf(0 to sc(), (e - 24).coerceAtLeast(s) to sc(), e to sc(0.0, 0.0), op to sc(0.0, 0.0))), rotAnim = animNum(listOf(0 to br, (e - 24).coerceAtLeast(s) to br, e to br + 360.0, op to br + 360.0)))
            "out_collapse_h" -> tr(bx, by, bs, br, scAnim = animVec(listOf(0 to sc(), (e - 18).coerceAtLeast(s) to sc(), e to sc(0.0, bs), op to sc(0.0, bs))))
            "out_collapse_v" -> tr(bx, by, bs, br, scAnim = animVec(listOf(0 to sc(), (e - 18).coerceAtLeast(s) to sc(), e to sc(bs, 0.0), op to sc(bs, 0.0))))
            "out_blink", "out_glitch" -> tr(bx, by, bs, br, opAnim = animNum(listOf(0 to bo, (e - 18).coerceAtLeast(s) to bo, (e - 12).coerceAtLeast(s) to 10.0, (e - 6).coerceAtLeast(s) to bo, e to 0.0, op to 0.0)))

            // === LOOP ===
            "loop_pulse", "loop_zoom_breath", "combo_shockwave", "combo_energy" -> tr(bx, by, bs, br, scAnim = animVec(listOf(0 to sc(), op / 2 to sc(bs * (1.0 + 0.16 * amp), bs * (1.0 + 0.16 * amp)), op to sc())))
            "loop_heartbeat", "combo_double_beat" -> tr(bx, by, bs, br, scAnim = animVec(listOf(0 to sc(), op / 8 to sc(bs * 1.18, bs * 1.18), op / 4 to sc(), (op * 3) / 8 to sc(bs * 1.14, bs * 1.14), op / 2 to sc(), op to sc())))
            "loop_spin_cw" -> tr(bx, by, bs, br, rotAnim = animNum(listOf(0 to br, op to br + 360.0 * round(amp).coerceAtLeast(1.0))))
            "loop_spin_ccw" -> tr(bx, by, bs, br, rotAnim = animNum(listOf(0 to br, op to br - 360.0 * round(amp).coerceAtLeast(1.0))))
            "loop_float", "loop_hover", "combo_levitate" -> tr(bx, by, bs, br, posAnim = animVec(listOf(0 to pos(), op / 2 to pos(bx, by - 26.0 * amp), op to pos())))
            "loop_float_fast", "combo_wave_dance" -> tr(bx, by, bs, br, posAnim = animVec(listOf(0 to pos(), op / 4 to pos(bx, by - 24 * amp), op / 2 to pos(), (op * 3) / 4 to pos(bx, by + 24 * amp), op to pos())))
            "loop_swing", "loop_tilt_rock", "combo_pendulum_in" -> tr(bx, by, bs, br, rotAnim = animNum(listOf(0 to br, op / 4 to br + 16 * amp, op / 2 to br, (op * 3) / 4 to br - 16 * amp, op to br)))
            "loop_wiggle", "combo_tiktok_shake", "spec_zoom_shake" -> tr(bx, by, bs, br, rotAnim = animNum(listOf(0 to br, op / 6 to br + 10 * amp, op / 3 to br - 10 * amp, op / 2 to br + 8 * amp, (op * 2) / 3 to br - 8 * amp, op to br)))
            "loop_shake_soft", "loop_shake_hard", "combo_glitch_twitch", "spec_cyber_shift" -> {
                val dx = if (id.contains("hard")) 18.0 * amp else 9.0 * amp
                tr(bx, by, bs, br, posAnim = animVec(listOf(0 to pos(), op / 6 to pos(bx - dx, by), op / 3 to pos(bx + dx, by), op / 2 to pos(bx - dx, by), (op * 2) / 3 to pos(bx + dx, by), op to pos())))
            }
            "loop_jelly", "loop_squish", "combo_rubber_loop", "combo_jello" -> tr(bx, by, bs, br, scAnim = animVec(listOf(0 to sc(), op / 4 to sc(bs * 1.15, bs * 0.86), op / 2 to sc(bs * 0.88, bs * 1.14), (op * 3) / 4 to sc(bs * 1.08, bs * 0.92), op to sc())))
            "loop_breathe", "spec_echo_fade", "spec_ghost" -> tr(bx, by, bs, br, opAnim = animNum(listOf(0 to bo, op / 2 to bo * 0.35, op to bo)))
            "loop_neon_blink", "combo_cyber_flicker", "spec_sparkle" -> tr(bx, by, bs, br, opAnim = animNum(listOf(0 to bo, op / 5 to bo * 0.2, (op * 2) / 5 to bo, (op * 3) / 5 to bo * 0.2, (op * 4) / 5 to bo, op to bo)))
            "loop_strobe" -> tr(bx, by, bs, br, opAnim = animNum((0..8).map { i -> (op * i / 8) to (if (i % 2 == 0) bo else 15.0) }))
            "loop_orbit", "combo_spiral_dance" -> {
                val rad = 28.0 * amp
                val pts = (0..8).map { i ->
                    val a = (i / 8.0) * 2.0 * PI
                    (op * i / 8) to pos(bx + rad * cos(a), by + rad * sin(a))
                }
                tr(bx, by, bs, br, posAnim = animVec(pts))
            }
            "loop_figure8" -> {
                val rad = 32.0 * amp
                val pts = (0..8).map { i ->
                    val t = (i / 8.0) * 2.0 * PI
                    (op * i / 8) to pos(bx + rad * sin(t), by + (rad * 0.55) * sin(2 * t))
                }
                tr(bx, by, bs, br, posAnim = animVec(pts))
            }

            // === COMBO & SPECIAL ===
            "combo_drop_rebound" -> tr(bx, by, bs, br, posAnim = animVec(listOf(0 to pos(bx, by - 140 * amp), op / 3 to pos(bx, by + 20.0), op / 2 to pos(bx, by - 25.0), (op * 2) / 3 to pos(), op to pos())))
            "combo_zoom_punch", "combo_whip_zoom" -> tr(bx, by, bs, br, scAnim = animVec(listOf(0 to sc(), op / 6 to sc(bs * 1.32, bs * 1.32), op / 3 to sc(bs * 0.92, bs * 0.92), op / 2 to sc(), op to sc())))
            "combo_spin_pop", "combo_bounce_spin", "combo_flip_land" -> tr(bx, by, bs, br, scAnim = animVec(listOf(0 to sc(bs * 0.4, bs * 0.4), op / 3 to sc(bs * 1.15, bs * 1.15), op / 2 to sc(), op to sc())), rotAnim = animNum(listOf(0 to br, op / 2 to br + 360.0, op to br + 360.0)))
            "spec_tilt_3d" -> tr(bx, by, bs, br, scAnim = animVec(listOf(0 to sc(), op / 2 to sc(bs * 0.72, bs), op to sc())), rotAnim = animNum(listOf(0 to br, op / 2 to br + 12.0, op to br)))
            "combo_cinema", "spec_dramatic" -> tr(bx, by, bs, br, scAnim = animVec(listOf(0 to sc(bs * 0.92, bs * 0.92), mid to sc(bs * 1.06, bs * 1.06), op to sc(bs * 0.92, bs * 0.92))))

            else -> tr(bx, by, bs, br, bsX = bs * sxSign, bsY = bs * sySign, opacity = bo)
        }
    }

    private fun tr(
        bx: Double,
        by: Double,
        bs: Double,
        br: Double,
        bsX: Double = bs,
        bsY: Double = bs,
        opacity: Double = 100.0,
        posAnim: JSONObject? = null,
        scaleAnim: JSONObject? = null,
        rotAnim: JSONObject? = null,
        opAnim: JSONObject? = null
    ): JSONObject = JSONObject().apply {
        put("o", opAnim ?: staticProp(opacity))
        put("r", rotAnim ?: staticProp(br))
        put("p", posAnim ?: staticProp(JSONArray(listOf(bx, by, 0.0))))
        put("a", staticProp(JSONArray(listOf(0.0, 0.0, 0.0))))
        put("s", scaleAnim ?: staticProp(JSONArray(listOf(bsX, bsY, 100.0))))
    }

    private fun staticProp(v: Any) = JSONObject().apply { put("a", 0); put("k", v) }

    private fun animNum(frames: List<Pair<Int, Double>>): JSONObject {
        val arr = JSONArray()
        frames.forEachIndexed { i, (t, v) ->
            arr.put(JSONObject().apply {
                put("t", t)
                put("s", JSONArray(listOf(round1(v))))
                if (i < frames.lastIndex) {
                    put("o", JSONObject().apply { put("x", JSONArray(listOf(0.35))); put("y", JSONArray(listOf(0.0))) })
                    put("i", JSONObject().apply { put("x", JSONArray(listOf(0.65))); put("y", JSONArray(listOf(1.0))) })
                }
            })
        }
        return JSONObject().apply { put("a", 1); put("k", arr) }
    }

    private fun animVec(frames: List<Pair<Int, DoubleArray>>): JSONObject {
        val arr = JSONArray()
        frames.forEachIndexed { i, (t, v) ->
            val dim = v.size
            arr.put(JSONObject().apply {
                put("t", t)
                put("s", JSONArray(v.map { round1(it) }))
                if (i < frames.lastIndex) {
                    put("o", JSONObject().apply { put("x", JSONArray(List(dim) { 0.35 })); put("y", JSONArray(List(dim) { 0.0 })) })
                    put("i", JSONObject().apply { put("x", JSONArray(List(dim) { 0.65 })); put("y", JSONArray(List(dim) { 1.0 })) })
                }
            })
        }
        return JSONObject().apply { put("a", 1); put("k", arr) }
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
