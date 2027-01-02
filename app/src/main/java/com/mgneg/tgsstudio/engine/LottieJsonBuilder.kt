package com.mgneg.tgsstudio.engine

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.round
import kotlin.math.sin

/**
 * Pure-Kotlin Telegram TGS / Lottie 5.5.2 JSON Builder.
 * Supports arbitrary user layers, shapes, vector text, imported SVGs,
 * extended vector icon packs, freehand drawings, and 100 CapCut-style animations.
 */
object LottieJsonBuilder {

    fun build(project: TgsProject): String {
        val op = project.durationFrames.coerceIn(30, TgsProject.MAX_FRAMES)
        val layersJson = JSONArray()
        var ind = 1

        // Lottie draws layers top-down (index 0 is frontmost), so we reverse our bottom-up list
        for (layer in project.layers.reversed()) {
            if (!layer.visible) continue
            val builtLayers = buildLayer(layer, ind, op)
            for (obj in builtLayers) {
                layersJson.put(obj)
                ind++
            }
        }

        val root = JSONObject().apply {
            put("tgs", 1)
            put("v", "5.5.2")
            put("fr", TgsProject.FPS)
            put("ip", 0)
            put("op", op)
            put("w", TgsProject.CANVAS_SIZE)
            put("h", TgsProject.CANVAS_SIZE)
            put("nm", project.name.ifBlank { "TgsStudio" })
            put("ddd", 0)
            put("assets", JSONArray())
            put("layers", layersJson)
        }

        return LottieColorFilterEngine.applyFilterToJson(root.toString(), project.colorFilter)
    }

    private fun buildLayer(layer: TgsLayer, startInd: Int, op: Int): List<JSONObject> {
        return when (layer) {
            is TgsLayer.BackgroundShape -> buildBackgroundLayer(layer, startInd, op)
            is TgsLayer.IconShape -> listOf(buildIconLayer(layer, startInd, op))
            is TgsLayer.TextVector -> listOf(buildTextLayer(layer, startInd, op))
            is TgsLayer.FreehandDrawing -> listOf(buildFreehandLayer(layer, startInd, op))
        }
    }

    private fun buildBackgroundLayer(
        layer: TgsLayer.BackgroundShape,
        startInd: Int,
        op: Int
    ): List<JSONObject> {
        if (layer.shapeType == BackgroundShapeType.NONE) return emptyList()

        val result = mutableListOf<JSONObject>()
        var ind = startInd
        val ks = AnimationLibrary.buildTransform(layer, op)
        val sxSign = if (layer.flipX) -1.0 else 1.0
        val sySign = if (layer.flipY) -1.0 else 1.0

        // Optional scanlines overlay inside background
        if (layer.hasScanlines) {
            val scanItems = mutableListOf<JSONObject>()
            val half = (layer.sizePx * 0.44).toInt()
            var y = -half
            while (y <= half) {
                val hw = if (abs(y) > half * 0.72) (half * 0.72) else half.toDouble()
                scanItems.add(makePath("SL_$y", listOf(-hw to y.toDouble(), hw to y.toDouble()), closed = false))
                y += 24
            }
            scanItems.add(makeStroke("ScanStroke", layer.rimHighlightArgb.toLottieRgba(), 4.0, opacity = 11.0))

            val scanKs = makeTransform(
                posAnim = animProp(
                    listOf(
                        kf(0, doubleArrayOf(layer.posX.toDouble(), (layer.posY - 12f).toDouble(), 0.0)),
                        kf(op, doubleArrayOf(layer.posX.toDouble(), (layer.posY + 12f).toDouble(), 0.0))
                    )
                ),
                scale = doubleArrayOf(layer.scale * 100.0 * sxSign, layer.scale * 100.0 * sySign),
                rot = layer.rotation.toDouble(),
                opacity = layer.opacity.toDouble()
            )
            result.add(makeShapeLayer(ind++, "${layer.name}_Scanlines", scanKs, listOf(groupItem("Scanlines", scanItems)), op))
        }

        // Rim glow & rotating sweep
        if (layer.hasRimGlow || layer.hasRotatingSweep) {
            val rimShapes = mutableListOf<JSONObject>()
            val rimColor = layer.rimColorArgb.toLottieRgba()
            val rimHi = layer.rimHighlightArgb.toLottieRgba()

            if (layer.hasRotatingSweep) {
                rimShapes.add(
                    groupItem(
                        "Sweep1",
                        listOf(
                            makeBackgroundGeometry(layer.shapeType, layer.sizePx),
                            makeStroke("SweepCore", rimHi, 14.0, opacity = 95.0),
                            makeTrim("Trim1", 0.0, 24.0, animProp(listOf(kf(0, 0.0), kf(op, 360.0))))
                        )
                    )
                )
                rimShapes.add(
                    groupItem(
                        "Sweep2",
                        listOf(
                            makeBackgroundGeometry(layer.shapeType, layer.sizePx),
                            makeStroke("SweepOpp", rimColor, 18.0, opacity = 65.0),
                            makeTrim("Trim2", 0.0, 22.0, animProp(listOf(kf(0, 180.0), kf(op, 540.0))))
                        )
                    )
                )
            }
            if (layer.hasRimGlow) {
                rimShapes.add(
                    groupItem(
                        "RimGlowWide",
                        listOf(
                            makeBackgroundGeometry(layer.shapeType, layer.sizePx),
                            makeStroke("GlowWide", rimColor, 32.0, opacity = 22.0)
                        )
                    )
                )
                rimShapes.add(
                    groupItem(
                        "RimCore",
                        listOf(
                            makeBackgroundGeometry(layer.shapeType, layer.sizePx),
                            makeStroke("Core", rimHi, 8.0, opacity = 75.0)
                        )
                    )
                )
            }
            result.add(makeShapeLayer(ind++, "${layer.name}_Rim", JSONObject(ks.toString()), rimShapes, op))
        }

        // Base body fill + inner glass depth
        val bodyShapes = listOf(
            groupItem(
                "InnerGlass",
                listOf(
                    makeBackgroundGeometry(layer.shapeType, layer.sizePx * 0.90f),
                    makeFill("InnerFill", layer.innerGlassColorArgb.toLottieRgba(), opacity = 38.0)
                )
            ),
            groupItem(
                "BaseBody",
                listOf(
                    makeBackgroundGeometry(layer.shapeType, layer.sizePx),
                    makeFill("BodyFill", layer.fillColorArgb.toLottieRgba(), opacity = 100.0)
                )
            )
        )
        result.add(makeShapeLayer(ind, layer.name, ks, bodyShapes, op))
        return result
    }

    private fun buildIconLayer(layer: TgsLayer.IconShape, ind: Int, op: Int): JSONObject {
        val ks = AnimationLibrary.buildTransform(layer, op)
        val core = layer.coreColorArgb.toLottieRgba()
        val glow = layer.glowColorArgb.toLottieRgba()
        val sw = layer.strokeWidth.toDouble()

        val shapes = mutableListOf<JSONObject>()

        if (layer.icon == BuiltInIcon.TERMINAL) {
            if (layer.hasSheen) {
                shapes.add(
                    groupItem(
                        "TerminalSheen",
                        listOf(
                            makeRect("FrameRect", 224.0, 212.0, 40.0),
                            makeStroke("SheenStroke", doubleArrayOf(1.0, 1.0, 1.0, 1.0), 22.0, opacity = 80.0),
                            makeTrim("SheenTrim", 0.0, 28.0, animProp(listOf(kf(0, 0.0), kf(op, 360.0))))
                        )
                    )
                )
            }
            if (layer.hasGlow) {
                shapes.add(
                    groupItem(
                        "FrameGlow",
                        listOf(
                            makeRect("FrameRect", 224.0, 212.0, 40.0),
                            makeStroke("Glow", glow, sw + 14.0, opacity = 36.0)
                        )
                    )
                )
            }
            val frameCoreItems = mutableListOf(
                makeRect("FrameRect", 224.0, 212.0, 40.0),
                makeStroke("Core", core, sw, opacity = 100.0)
            )
            AnimationLibrary.buildTrimIfNeeded(layer.motion, op)?.let { frameCoreItems.add(it) }
            shapes.add(groupItem("FrameCore", frameCoreItems))

            val chevron = listOf(-70.0 to -34.0, -32.0 to 0.0, -70.0 to 34.0)
            val cursor = listOf(18.0 to 42.0, 74.0 to 42.0)
            if (layer.hasGlow) {
                shapes.add(groupItem("ChevGlow", listOf(makePath("Chev", chevron, false), makeStroke("G", glow, sw + 10.0, 38.0))))
                shapes.add(groupItem("CurGlow", listOf(makePath("Cur", cursor, false), makeStroke("G", glow, sw + 10.0, 38.0))))
            }
            shapes.add(groupItem("ChevCore", listOf(makePath("Chev", chevron, false), makeStroke("C", core, sw, 100.0))))
            shapes.add(groupItem("CurCore", listOf(makePath("Cur", cursor, false), makeStroke("C", core, sw, 100.0))))
        } else {
            val contours = when (layer.icon) {
                BuiltInIcon.CUSTOM_SVG -> SvgPathExtractor.svgPathDataToContours(layer.customSvgPathData, 240f)
                else -> builtInIconContours(layer.icon)
            }

            if (contours.isNotEmpty()) {
                if (layer.hasGlow) {
                    val glowItems = contours.mapIndexed { i, c -> makePath("ig_$i", c.points, c.closed) }.toMutableList()
                    glowItems.add(makeStroke("IconGlow", glow, sw + 12.0, opacity = 36.0))
                    AnimationLibrary.buildTrimIfNeeded(layer.motion, op)?.let { glowItems.add(it) }
                    shapes.add(groupItem("IconGlowGroup", glowItems))
                }
                val coreItems = contours.mapIndexed { i, c -> makePath("ic_$i", c.points, c.closed) }.toMutableList()
                if (layer.fillMode) {
                    coreItems.add(makeFill("IconFill", core, opacity = 100.0))
                } else {
                    coreItems.add(makeStroke("IconCore", core, sw, opacity = 100.0))
                    AnimationLibrary.buildTrimIfNeeded(layer.motion, op)?.let { coreItems.add(it) }
                }
                shapes.add(groupItem("IconCoreGroup", coreItems))
            }
        }

        return makeShapeLayer(ind, layer.name, ks, shapes, op)
    }

    private fun buildTextLayer(layer: TgsLayer.TextVector, ind: Int, op: Int): JSONObject {
        val ks = AnimationLibrary.buildTransform(layer, op)
        val contours = AndroidPathConverter.textToContours(
            text = layer.text,
            fontSizePx = layer.fontSizePx,
            fontStyle = layer.fontStyle,
            customFontPath = layer.customFontPath
        )
        val core = layer.fillColorArgb.toLottieRgba()
        val glow = layer.glowColorArgb.toLottieRgba()
        val sw = layer.strokeWidth.toDouble()

        val shapes = mutableListOf<JSONObject>()
        if (contours.isNotEmpty()) {
            if (layer.hasGlow) {
                val glowItems = contours.mapIndexed { i, c -> makePath("tg_$i", c.points, c.closed) }.toMutableList()
                glowItems.add(makeStroke("TextGlow", glow, sw + 10.0, opacity = 35.0))
                AnimationLibrary.buildTrimIfNeeded(layer.motion, op)?.let { glowItems.add(it) }
                shapes.add(groupItem("TextGlowGroup", glowItems))
            }
            val coreItems = contours.mapIndexed { i, c -> makePath("tc_$i", c.points, c.closed) }.toMutableList()
            if (layer.strokeOnly) {
                coreItems.add(makeStroke("TextStroke", core, sw, opacity = 100.0))
                AnimationLibrary.buildTrimIfNeeded(layer.motion, op)?.let { coreItems.add(it) }
            } else {
                coreItems.add(makeFill("TextFill", core, opacity = 100.0))
            }
            shapes.add(groupItem("TextCoreGroup", coreItems))
        }

        return makeShapeLayer(ind, layer.name, ks, shapes, op)
    }

    private fun buildFreehandLayer(layer: TgsLayer.FreehandDrawing, ind: Int, op: Int): JSONObject {
        val ks = AnimationLibrary.buildTransform(layer, op)
        val shapes = mutableListOf<JSONObject>()

        layer.strokes.forEachIndexed { idx, stroke ->
            val pts = AndroidPathConverter.simplifyFreehandStroke(stroke.points)
            if (pts.size >= 2) {
                if (stroke.hasGlow) {
                    val gItems = mutableListOf(
                        makePath("fg_$idx", pts, closed = false),
                        makeStroke("FGlow_$idx", stroke.glowColorArgb.toLottieRgba(), stroke.strokeWidth + 12.0, opacity = 36.0)
                    )
                    AnimationLibrary.buildTrimIfNeeded(layer.motion, op)?.let { gItems.add(it) }
                    shapes.add(groupItem("FreeGlow_$idx", gItems))
                }
                val cItems = mutableListOf(
                    makePath("fc_$idx", pts, closed = false),
                    makeStroke("FCore_$idx", stroke.colorArgb.toLottieRgba(), stroke.strokeWidth.toDouble(), opacity = 100.0)
                )
                AnimationLibrary.buildTrimIfNeeded(layer.motion, op)?.let { cItems.add(it) }
                shapes.add(groupItem("FreeCore_$idx", cItems))
            }
        }

        return makeShapeLayer(ind, layer.name, ks, shapes, op)
    }

    // ---- Geometry helpers ----

    private fun makeBackgroundGeometry(type: BackgroundShapeType, sizePx: Float): JSONObject {
        val r = sizePx / 2.0
        return when (type) {
            BackgroundShapeType.SQUIRCLE -> makeRect("BgSquircle", sizePx.toDouble(), sizePx.toDouble(), sizePx * 0.29)
            BackgroundShapeType.CIRCLE -> makeEllipse("BgCircle", sizePx.toDouble(), sizePx.toDouble())
            BackgroundShapeType.HEXAGON -> makePath("BgHex", regularPolygonPoints(6, r, -90.0), closed = true)
            BackgroundShapeType.OCTAGON -> makePath("BgOct", regularPolygonPoints(8, r, -22.5), closed = true)
            BackgroundShapeType.DIAMOND -> makePath("BgDiamond", regularPolygonPoints(4, r, -90.0), closed = true)
            BackgroundShapeType.STAR -> makePath("BgStar", starPoints(5, r, r * 0.48), closed = true)
            BackgroundShapeType.HEART -> makePath("BgHeart", heartPoints(r * 0.92), closed = true)
            BackgroundShapeType.NONE -> makeRect("Empty", 0.0, 0.0, 0.0)
        }
    }

    private fun builtInIconContours(icon: BuiltInIcon): List<VectorContour> {
        return when (icon) {
            BuiltInIcon.CROWN -> listOf(
                VectorContour(
                    listOf(
                        -95.0 to 65.0, -110.0 to -45.0, -48.0 to 5.0, 0.0 to -75.0,
                        48.0 to 5.0, 110.0 to -45.0, 95.0 to 65.0
                    ),
                    closed = true
                )
            )
            BuiltInIcon.BOLT -> listOf(
                VectorContour(
                    listOf(
                        18.0 to -105.0, -72.0 to 12.0, -8.0 to 12.0,
                        -24.0 to 105.0, 72.0 to -14.0, 6.0 to -14.0
                    ),
                    closed = true
                )
            )
            BuiltInIcon.HEART -> listOf(VectorContour(heartPoints(105.0), closed = true))
            BuiltInIcon.STAR -> listOf(VectorContour(starPoints(5, 110.0, 50.0), closed = true))
            BuiltInIcon.CODE -> listOf(
                VectorContour(listOf(-48.0 to -52.0, -104.0 to 0.0, -48.0 to 52.0), closed = false),
                VectorContour(listOf(48.0 to -52.0, 104.0 to 0.0, 48.0 to 52.0), closed = false),
                VectorContour(listOf(18.0 to -68.0, -18.0 to 68.0), closed = false)
            )
            BuiltInIcon.PLAY -> listOf(
                VectorContour(listOf(-58.0 to -80.0, 86.0 to 0.0, -58.0 to 80.0), closed = true)
            )
            BuiltInIcon.CHECK -> listOf(
                VectorContour(listOf(-82.0 to 6.0, -24.0 to 64.0, 88.0 to -62.0), closed = false)
            )
            BuiltInIcon.FIRE -> listOf(
                VectorContour(listOf(0.0 to -110.0, 58.0 to -30.0, 74.0 to 40.0, 38.0 to 95.0, 0.0 to 110.0, -48.0 to 90.0, -76.0 to 32.0, -44.0 to -35.0, -18.0 to -10.0), closed = true)
            )
            BuiltInIcon.DIAMOND -> listOf(
                VectorContour(listOf(-62.0 to -70.0, 62.0 to -70.0, 105.0 to -12.0, 0.0 to 105.0, -105.0 to -12.0), closed = true),
                VectorContour(listOf(-105.0 to -12.0, 105.0 to -12.0), closed = false)
            )
            BuiltInIcon.MUSIC -> listOf(
                VectorContour(listOf(-35.0 to 72.0, -35.0 to -76.0, 75.0 to -96.0, 75.0 to 48.0), closed = false),
                VectorContour(regularPolygonPoints(10, 26.0, 0.0).map { (x, y) -> (x - 56.0) to (y + 72.0) }, closed = true),
                VectorContour(regularPolygonPoints(10, 26.0, 0.0).map { (x, y) -> (x + 54.0) to (y + 48.0) }, closed = true)
            )
            BuiltInIcon.ROCKET -> listOf(
                VectorContour(listOf(0.0 to -112.0, 48.0 to -36.0, 48.0 to 56.0, 84.0 to 94.0, 26.0 to 76.0, -26.0 to 76.0, -84.0 to 94.0, -48.0 to 56.0, -48.0 to -36.0), closed = true)
            )
            BuiltInIcon.SHIELD -> listOf(
                VectorContour(listOf(0.0 to -105.0, 90.0 to -68.0, 80.0 to 32.0, 0.0 to 108.0, -80.0 to 32.0, -90.0 to -68.0), closed = true)
            )
            BuiltInIcon.SPARKLES -> listOf(
                VectorContour(starPoints(4, 96.0, 26.0), closed = true),
                VectorContour(starPoints(4, 38.0, 12.0).map { (x, y) -> (x + 76.0) to (y - 72.0) }, closed = true)
            )
            BuiltInIcon.VERIFIED -> listOf(
                VectorContour(starPoints(8, 108.0, 84.0), closed = true),
                VectorContour(listOf(-42.0 to 4.0, -10.0 to 36.0, 48.0 to -30.0), closed = false)
            )
            BuiltInIcon.GHOST -> listOf(
                VectorContour(listOf(-78.0 to 88.0, -78.0 to -30.0, -54.0 to -90.0, 0.0 to -108.0, 54.0 to -90.0, 78.0 to -30.0, 78.0 to 88.0, 44.0 to 62.0, 14.0 to 90.0, -16.0 to 62.0, -46.0 to 90.0), closed = true)
            )
            // Extended Vector Pack contours
            BuiltInIcon.TELEGRAM -> listOf(
                VectorContour(listOf(-108.0 to 4.0, 104.0 to -86.0, 62.0 to 98.0, -12.0 to 38.0, -48.0 to 74.0, -44.0 to 22.0), closed = true),
                VectorContour(listOf(-44.0 to 22.0, 82.0 to -66.0, -12.0 to 38.0), closed = false)
            )
            BuiltInIcon.CRESCENT -> listOf(
                VectorContour(crescentPoints(102.0), closed = true),
                VectorContour(starPoints(5, 34.0, 15.0).map { (x, y) -> (x + 48.0) to (y - 38.0) }, closed = true)
            )
            BuiltInIcon.GAMEPAD -> listOf(
                VectorContour(listOf(-82.0 to -48.0, 82.0 to -48.0, 106.0 to 36.0, 78.0 to 72.0, 38.0 to 32.0, -38.0 to 32.0, -78.0 to 72.0, -106.0 to 36.0), closed = true),
                VectorContour(listOf(-58.0 to -22.0, -58.0 to 10.0), closed = false),
                VectorContour(listOf(-74.0 to -6.0, -42.0 to -6.0), closed = false),
                VectorContour(regularPolygonPoints(8, 12.0, 0.0).map { (x, y) -> (x + 56.0) to (y - 8.0) }, closed = true)
            )
            BuiltInIcon.TROPHY -> listOf(
                VectorContour(listOf(-64.0 to -88.0, 64.0 to -88.0, 52.0 to 4.0, 0.0 to 36.0, -52.0 to 4.0), closed = true),
                VectorContour(listOf(-64.0 to -66.0, -98.0 to -66.0, -88.0 to -12.0, -54.0 to -6.0), closed = false),
                VectorContour(listOf(64.0 to -66.0, 98.0 to -66.0, 88.0 to -12.0, 54.0 to -6.0), closed = false),
                VectorContour(listOf(0.0 to 36.0, 0.0 to 82.0), closed = false),
                VectorContour(listOf(-50.0 to 84.0, 50.0 to 84.0), closed = false)
            )
            BuiltInIcon.INFINITY -> listOf(
                VectorContour(infinityPoints(108.0), closed = true)
            )
            BuiltInIcon.MAGIC_WAND -> listOf(
                VectorContour(listOf(-86.0 to 86.0, 36.0 to -36.0), closed = false),
                VectorContour(starPoints(5, 48.0, 20.0).map { (x, y) -> (x + 54.0) to (y - 54.0) }, closed = true)
            )
            BuiltInIcon.CAMERA -> listOf(
                VectorContour(listOf(-98.0 to -46.0, -46.0 to -46.0, -28.0 to -74.0, 28.0 to -74.0, 46.0 to -46.0, 98.0 to -46.0, 98.0 to 72.0, -98.0 to 72.0), closed = true),
                VectorContour(regularPolygonPoints(16, 40.0, 0.0).map { (x, y) -> x to (y + 12.0) }, closed = true)
            )
            BuiltInIcon.BELL -> listOf(
                VectorContour(listOf(-78.0 to 52.0, -58.0 to 18.0, -54.0 to -36.0, 0.0 to -88.0, 54.0 to -36.0, 58.0 to 18.0, 78.0 to 52.0), closed = true),
                VectorContour(listOf(-22.0 to 76.0, 0.0 to 96.0, 22.0 to 76.0), closed = false)
            )
            else -> emptyList()
        }
    }

    private fun crescentPoints(radius: Double): List<Pair<Double, Double>> {
        val outer = (0..18).map { i ->
            val a = Math.toRadians(45.0 + i * (270.0 / 18.0))
            round1(radius * cos(a)) to round1(radius * sin(a))
        }
        val inner = (18 downTo 0).map { i ->
            val a = Math.toRadians(55.0 + i * (250.0 / 18.0))
            round1((radius * 0.75) * cos(a) + radius * 0.34) to round1((radius * 0.75) * sin(a) - radius * 0.08)
        }
        return outer + inner
    }

    private fun infinityPoints(scale: Double): List<Pair<Double, Double>> {
        val steps = 36
        return (0 until steps).map { i ->
            val t = (i.toDouble() / steps) * 2.0 * PI
            val denom = 1.0 + sin(t) * sin(t)
            val x = (scale * cos(t)) / denom
            val y = (scale * 0.85 * sin(t) * cos(t)) / denom
            round1(x) to round1(y)
        }
    }

    private fun regularPolygonPoints(sides: Int, radius: Double, startDeg: Double): List<Pair<Double, Double>> {
        return (0 until sides).map { i ->
            val rad = Math.toRadians(startDeg + i * (360.0 / sides))
            round1(radius * cos(rad)) to round1(radius * sin(rad))
        }
    }

    private fun starPoints(points: Int, outerR: Double, innerR: Double): List<Pair<Double, Double>> {
        val list = mutableListOf<Pair<Double, Double>>()
        for (i in 0 until points * 2) {
            val r = if (i % 2 == 0) outerR else innerR
            val rad = Math.toRadians(-90.0 + i * (180.0 / points))
            list.add(round1(r * cos(rad)) to round1(r * sin(rad)))
        }
        return list
    }

    private fun heartPoints(scale: Double): List<Pair<Double, Double>> {
        val pts = mutableListOf<Pair<Double, Double>>()
        val steps = 32
        for (i in 0 until steps) {
            val t = (i.toDouble() / steps) * 2.0 * PI
            val x = 16.0 * sin(t) * sin(t) * sin(t)
            val y = -(13.0 * cos(t) - 5.0 * cos(2 * t) - 2.0 * cos(3 * t) - cos(4 * t))
            pts.add(round1(x * (scale / 17.0)) to round1(y * (scale / 17.0)))
        }
        return pts
    }

    private fun round1(v: Double): Double = round(v * 10.0) / 10.0

    // ---- Low-level Lottie JSON primitives ----

    private fun makeShapeLayer(
        ind: Int,
        name: String,
        ks: JSONObject,
        shapes: List<JSONObject>,
        op: Int
    ): JSONObject = JSONObject().apply {
        put("ddd", 0)
        put("ind", ind)
        put("ty", 4)
        put("nm", name)
        put("sr", 1)
        put("ks", ks)
        put("ao", 0)
        put("shapes", JSONArray(shapes))
        put("ip", 0)
        put("op", op)
        put("st", 0)
        put("bm", 0)
    }

    private fun staticProp(value: Any): JSONObject = JSONObject().apply {
        put("a", 0)
        put("k", value)
    }

    private data class Keyframe(val frame: Int, val value: Any)

    private fun kf(frame: Int, value: Any) = Keyframe(frame, value)

    private fun animProp(keyframes: List<Keyframe>): JSONObject {
        val arr = JSONArray()
        keyframes.forEachIndexed { idx, kf ->
            val sVal = when (val v = kf.value) {
                is DoubleArray -> JSONArray(v.toList())
                is Number -> JSONArray(listOf(v.toDouble()))
                else -> JSONArray()
            }
            val entry = JSONObject().apply {
                put("t", kf.frame)
                put("s", sVal)
                if (idx < keyframes.lastIndex) {
                    val dim = sVal.length()
                    put("o", JSONObject().apply {
                        put("x", JSONArray(List(dim) { 0.35 }))
                        put("y", JSONArray(List(dim) { 0.0 }))
                    })
                    put("i", JSONObject().apply {
                        put("x", JSONArray(List(dim) { 0.65 }))
                        put("y", JSONArray(List(dim) { 1.0 }))
                    })
                }
            }
            arr.put(entry)
        }
        return JSONObject().apply {
            put("a", 1)
            put("k", arr)
        }
    }

    private fun makeTransform(
        pos: DoubleArray = doubleArrayOf(256.0, 256.0),
        scale: DoubleArray = doubleArrayOf(100.0, 100.0),
        rot: Double = 0.0,
        opacity: Double = 100.0,
        posAnim: JSONObject? = null,
        scaleAnim: JSONObject? = null,
        opacityAnim: JSONObject? = null,
        rotAnim: JSONObject? = null
    ): JSONObject = JSONObject().apply {
        put("o", opacityAnim ?: staticProp(opacity))
        put("r", rotAnim ?: staticProp(rot))
        put("p", posAnim ?: staticProp(JSONArray(listOf(pos[0], pos[1], 0.0))))
        put("a", staticProp(JSONArray(listOf(0.0, 0.0, 0.0))))
        put("s", scaleAnim ?: staticProp(JSONArray(listOf(scale[0], scale[1], 100.0))))
    }

    private fun makeRect(nm: String, w: Double, h: Double, radius: Double): JSONObject = JSONObject().apply {
        put("ty", "rc")
        put("nm", nm)
        put("d", 1)
        put("s", staticProp(JSONArray(listOf(w, h))))
        put("p", staticProp(JSONArray(listOf(0.0, 0.0))))
        put("r", staticProp(radius))
    }

    private fun makeEllipse(nm: String, w: Double, h: Double): JSONObject = JSONObject().apply {
        put("ty", "el")
        put("nm", nm)
        put("d", 1)
        put("s", staticProp(JSONArray(listOf(w, h))))
        put("p", staticProp(JSONArray(listOf(0.0, 0.0))))
    }

    private fun makeStroke(
        nm: String,
        rgba: DoubleArray,
        width: Double,
        opacity: Double = 100.0
    ): JSONObject = JSONObject().apply {
        put("ty", "st")
        put("nm", nm)
        put("c", staticProp(JSONArray(rgba.toList())))
        put("o", staticProp(opacity))
        put("w", staticProp(width))
        put("lc", 2)
        put("lj", 2)
        put("ml", 4)
    }

    private fun makeFill(nm: String, rgba: DoubleArray, opacity: Double = 100.0): JSONObject = JSONObject().apply {
        put("ty", "fl")
        put("nm", nm)
        put("c", staticProp(JSONArray(rgba.toList())))
        put("o", staticProp(opacity))
        put("r", 1)
    }

    private fun makePath(nm: String, vertices: List<Pair<Double, Double>>, closed: Boolean): JSONObject {
        val vArr = JSONArray()
        val zArr = JSONArray()
        for ((x, y) in vertices) {
            vArr.put(JSONArray(listOf(x, y)))
            zArr.put(JSONArray(listOf(0, 0)))
        }
        return JSONObject().apply {
            put("ty", "sh")
            put("nm", nm)
            put("ks", JSONObject().apply {
                put("a", 0)
                put("k", JSONObject().apply {
                    put("i", zArr)
                    put("o", JSONObject(JSONObject().put("a", zArr).toString()).getJSONArray("a"))
                    put("v", vArr)
                    put("c", closed)
                })
            })
        }
    }

    private fun makeTrim(nm: String, start: Any, end: Any, offset: Any): JSONObject = JSONObject().apply {
        put("ty", "tm")
        put("nm", nm)
        put("s", if (start is JSONObject) start else staticProp(start))
        put("e", if (end is JSONObject) end else staticProp(end))
        put("o", if (offset is JSONObject) offset else staticProp(offset))
        put("m", 1)
    }

    private fun groupItem(nm: String, items: List<JSONObject>): JSONObject {
        val arr = JSONArray(items)
        arr.put(JSONObject().apply {
            put("ty", "tr")
            put("nm", "Transform")
            put("p", staticProp(JSONArray(listOf(0, 0))))
            put("a", staticProp(JSONArray(listOf(0, 0))))
            put("s", staticProp(JSONArray(listOf(100, 100))))
            put("r", staticProp(0))
            put("o", staticProp(100))
            put("sk", staticProp(0))
            put("sa", staticProp(0))
        })
        return JSONObject().apply {
            put("ty", "gr")
            put("nm", nm)
            put("it", arr)
        }
    }
}
