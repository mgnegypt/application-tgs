package com.mgneg.tgsstudio.engine

import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RectF
import android.graphics.Typeface
import java.io.File
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.round

data class VectorContour(
    val points: List<Pair<Double, Double>>,
    val closed: Boolean
)

/**
 * Converts Android graphics Paths (from Paint.getTextPath or SVG PathParser)
 * into compact Lottie vector contours centered around (0, 0).
 * Supports custom .ttf / .otf fonts loaded from device storage.
 */
object AndroidPathConverter {

    fun textToContours(
        text: String,
        fontSizePx: Float,
        fontStyle: FontStyleOption,
        customFontPath: String? = null,
        maxWidthPx: Float = 440f
    ): List<VectorContour> {
        if (text.isBlank()) return emptyList()

        val resolvedTypeface = resolveTypeface(fontStyle, customFontPath)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = fontSizePx.coerceIn(18f, 180f)
            typeface = resolvedTypeface
        }

        val path = Path()
        paint.getTextPath(text, 0, text.length, 0f, 0f, path)

        val bounds = RectF()
        path.computeBounds(bounds, true)
        if (bounds.isEmpty) return emptyList()

        val matrix = Matrix()
        val scale = if (bounds.width() > maxWidthPx) maxWidthPx / bounds.width() else 1f
        matrix.postTranslate(-bounds.centerX(), -bounds.centerY())
        if (scale < 1f) {
            matrix.postScale(scale, scale)
        }
        path.transform(matrix)

        return pathToContours(path, stepPx = 4.0f, simplifyTolerance = 0.85f)
    }

    private fun resolveTypeface(fontStyle: FontStyleOption, customFontPath: String?): Typeface {
        if (fontStyle == FontStyleOption.CUSTOM_TTF && !customFontPath.isNullOrBlank()) {
            val file = File(customFontPath)
            if (file.exists()) {
                runCatching { Typeface.createFromFile(file) }.getOrNull()?.let { return it }
            }
        }
        return when (fontStyle) {
            FontStyleOption.SANS_BOLD, FontStyleOption.CUSTOM_TTF -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            FontStyleOption.MONOSPACE -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            FontStyleOption.SERIF_BOLD -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
    }

    fun pathToContours(
        path: Path,
        stepPx: Float = 4.5f,
        simplifyTolerance: Float = 1.0f
    ): List<VectorContour> {
        val result = mutableListOf<VectorContour>()
        val pm = PathMeasure(path, false)
        val pos = FloatArray(2)

        do {
            val length = pm.length
            if (length < 1.5f) continue

            val rawPts = mutableListOf<Pair<Double, Double>>()
            val effectiveStep = (length / 48f).coerceIn(stepPx, 14f)
            var d = 0f
            while (d < length) {
                if (pm.getPosTan(d, pos, null)) {
                    rawPts.add(round1(pos[0].toDouble()) to round1(pos[1].toDouble()))
                }
                d += effectiveStep
            }
            if (pm.getPosTan(length, pos, null)) {
                rawPts.add(round1(pos[0].toDouble()) to round1(pos[1].toDouble()))
            }

            val simplified = rdpSimplify(rawPts, simplifyTolerance.toDouble())
            if (simplified.size >= 2) {
                result.add(VectorContour(simplified, pm.isClosed))
            }
        } while (pm.nextContour())

        return result
    }

    fun simplifyFreehandStroke(
        points: List<StrokePathPoint>,
        tolerance: Double = 2.0
    ): List<Pair<Double, Double>> {
        if (points.size < 2) return emptyList()
        val centered = points.map {
            round1((it.x - 256f).toDouble()) to round1((it.y - 256f).toDouble())
        }
        return rdpSimplify(centered, tolerance)
    }

    private fun round1(v: Double): Double = round(v * 10.0) / 10.0

    private fun rdpSimplify(
        pts: List<Pair<Double, Double>>,
        epsilon: Double
    ): List<Pair<Double, Double>> {
        if (pts.size <= 2) return pts
        var maxDist = 0.0
        var index = 0
        val start = pts.first()
        val end = pts.last()

        for (i in 1 until pts.lastIndex) {
            val d = perpendicularDistance(pts[i], start, end)
            if (d > maxDist) {
                maxDist = d
                index = i
            }
        }

        return if (maxDist > epsilon) {
            val left = rdpSimplify(pts.subList(0, index + 1), epsilon)
            val right = rdpSimplify(pts.subList(index, pts.size), epsilon)
            left.dropLast(1) + right
        } else {
            listOf(start, end)
        }
    }

    private fun perpendicularDistance(
        p: Pair<Double, Double>,
        a: Pair<Double, Double>,
        b: Pair<Double, Double>
    ): Double {
        val dx = b.first - a.first
        val dy = b.second - a.second
        val len = hypot(dx, dy)
        if (len < 1e-6) return hypot(p.first - a.first, p.second - a.second)
        return abs(dy * p.first - dx * p.second + b.first * a.second - b.second * a.first) / len
    }
}
