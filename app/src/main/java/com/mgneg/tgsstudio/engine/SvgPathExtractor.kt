package com.mgneg.tgsstudio.engine

import android.graphics.Matrix
import android.graphics.Path
import android.graphics.RectF
import android.util.Xml
import androidx.core.graphics.PathParser
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import kotlin.math.max

/**
 * Extracts vector paths from any user-selected .svg file and normalizes them
 * into centered Lottie contours fitting inside the 512x512 TGS canvas.
 */
object SvgPathExtractor {

    /**
     * Reads `<path d="..."/>` elements from an SVG InputStream.
     */
    fun extractPathDataList(inputStream: InputStream): List<String> {
        val paths = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(inputStream, null)

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG) {
                when (parser.name.lowercase()) {
                    "path" -> {
                        val d = parser.getAttributeValue(null, "d")
                        if (!d.isNullOrBlank()) paths.add(d)
                    }
                    "circle" -> {
                        val cx = parser.getAttributeValue(null, "cx")?.toFloatOrNull() ?: 0f
                        val cy = parser.getAttributeValue(null, "cy")?.toFloatOrNull() ?: 0f
                        val r = parser.getAttributeValue(null, "r")?.toFloatOrNull() ?: 0f
                        if (r > 0f) {
                            paths.add("M ${cx - r},$cy a $r,$r 0 1,0 ${2 * r},0 a $r,$r 0 1,0 ${-2 * r},0 Z")
                        }
                    }
                    "rect" -> {
                        val x = parser.getAttributeValue(null, "x")?.toFloatOrNull() ?: 0f
                        val y = parser.getAttributeValue(null, "y")?.toFloatOrNull() ?: 0f
                        val w = parser.getAttributeValue(null, "width")?.toFloatOrNull() ?: 0f
                        val h = parser.getAttributeValue(null, "height")?.toFloatOrNull() ?: 0f
                        if (w > 0f && h > 0f) {
                            paths.add("M $x,$y h $w v $h h ${-w} Z")
                        }
                    }
                    "polygon", "polyline" -> {
                        val pts = parser.getAttributeValue(null, "points")?.trim()
                        if (!pts.isNullOrBlank()) {
                            val tokens = pts.split(Regex("[\\s,]+")).filter { it.isNotBlank() }
                            if (tokens.size >= 4) {
                                val sb = StringBuilder("M ${tokens[0]},${tokens[1]}")
                                var i = 2
                                while (i + 1 < tokens.size) {
                                    sb.append(" L ${tokens[i]},${tokens[i + 1]}")
                                    i += 2
                                }
                                if (parser.name.equals("polygon", ignoreCase = true)) {
                                    sb.append(" Z")
                                }
                                paths.add(sb.toString())
                            }
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        return paths
    }

    /**
     * Converts a list of SVG `d` strings into centered, normalized Lottie contours.
     */
    fun svgPathDataToContours(
        pathDataList: List<String>,
        targetSizePx: Float = 240f
    ): List<VectorContour> {
        if (pathDataList.isEmpty()) return emptyList()

        val combined = Path()
        val parsedPaths = mutableListOf<Path>()

        for (d in pathDataList) {
            try {
                val p = PathParser.createPathFromPathData(d)
                parsedPaths.add(p)
                combined.addPath(p)
            } catch (_: Exception) {
                // Skip malformed SVG path segments
            }
        }

        val bounds = RectF()
        combined.computeBounds(bounds, true)
        if (bounds.isEmpty) return emptyList()

        val maxDim = max(bounds.width(), bounds.height()).coerceAtLeast(1f)
        val scale = targetSizePx / maxDim
        val matrix = Matrix().apply {
            postTranslate(-bounds.centerX(), -bounds.centerY())
            postScale(scale, scale)
        }

        val contours = mutableListOf<VectorContour>()
        for (p in parsedPaths) {
            p.transform(matrix)
            contours.addAll(AndroidPathConverter.pathToContours(p, stepPx = 5.0f, simplifyTolerance = 1.2f))
        }
        return contours
    }
}
