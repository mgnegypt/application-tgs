package com.mgneg.tgsstudio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.mgneg.tgsstudio.engine.FreehandStroke
import com.mgneg.tgsstudio.engine.StrokePathPoint

/**
 * Interactive 512x512 Freehand Drawing Pad with bilingual AR/EN & Dark/Light theme support.
 */
@Composable
fun FreehandDrawingPad(
    existingStrokes: List<FreehandStroke>,
    onStrokeFinished: (FreehandStroke) -> Unit,
    onUndo: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    var brushColor by remember { mutableLongStateOf(0xFF00E5FF) }
    var glowColor by remember { mutableLongStateOf(0xFFB5A1FF) }
    var brushWidth by remember { mutableFloatStateOf(14f) }
    var enableGlow by remember { mutableStateOf(true) }
    var activePoints by remember { mutableStateOf<List<StrokePathPoint>>(emptyList()) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = tr(
                "ارسم بيدك أي شكل في خيالك (يتحول تلقائياً لـ Vector داخل TGS)",
                "Draw freehand shapes (auto-vectorized into animated TGS paths)"
            ),
            style = MaterialTheme.typography.bodySmall,
            color = palette.textMuted
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF121024))
                .border(1.5.dp, palette.royalPurple, RoundedCornerShape(18.dp))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(brushColor, glowColor, brushWidth, enableGlow) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                val sx = (offset.x / size.width) * 512f
                                val sy = (offset.y / size.height) * 512f
                                activePoints = listOf(StrokePathPoint(sx, sy))
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val sx = (change.position.x / size.width).coerceIn(0f, 1f) * 512f
                                val sy = (change.position.y / size.height).coerceIn(0f, 1f) * 512f
                                activePoints = activePoints + StrokePathPoint(sx, sy)
                            },
                            onDragEnd = {
                                if (activePoints.size >= 2) {
                                    onStrokeFinished(
                                        FreehandStroke(
                                            points = activePoints,
                                            colorArgb = brushColor,
                                            glowColorArgb = glowColor,
                                            strokeWidth = brushWidth,
                                            hasGlow = enableGlow
                                        )
                                    )
                                }
                                activePoints = emptyList()
                            },
                            onDragCancel = { activePoints = emptyList() }
                        )
                    }
            ) {
                val scaleX = size.width / 512f
                val scaleY = size.height / 512f

                drawLine(
                    color = Color.White.copy(alpha = 0.08f),
                    start = Offset(size.width / 2f, 0f),
                    end = Offset(size.width / 2f, size.height),
                    strokeWidth = 1f
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.08f),
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 1f
                )

                fun drawStroke(pts: List<StrokePathPoint>, color: Long, width: Float) {
                    if (pts.size < 2) return
                    val path = Path().apply {
                        moveTo(pts.first().x * scaleX, pts.first().y * scaleY)
                        for (i in 1 until pts.size) {
                            lineTo(pts[i].x * scaleX, pts[i].y * scaleY)
                        }
                    }
                    drawPath(
                        path = path,
                        color = Color(color),
                        style = Stroke(
                            width = width * scaleX,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                existingStrokes.forEach { st ->
                    if (st.hasGlow) {
                        drawStroke(st.points, st.glowColorArgb, st.strokeWidth + 10f)
                    }
                    drawStroke(st.points, st.colorArgb, st.strokeWidth)
                }
                if (activePoints.size >= 2) {
                    drawStroke(activePoints, brushColor, brushWidth)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onUndo,
                enabled = existingStrokes.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) {
                Text(tr("تراجع عن خط", "Undo Stroke"))
            }
            OutlinedButton(
                onClick = onClear,
                enabled = existingStrokes.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) {
                Text(tr("مسح الكل", "Clear All"))
            }
        }

        ColorSwatchRow(
            label = tr("لون الفرشاة", "Brush Color"),
            selectedArgb = brushColor,
            onSelect = { brushColor = it }
        )

        ColorSwatchRow(
            label = tr("لون التوهج", "Glow Color"),
            selectedArgb = glowColor,
            onSelect = { glowColor = it }
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = tr("سمك الخط: ${brushWidth.toInt()}", "Stroke Width: ${brushWidth.toInt()}"),
                style = MaterialTheme.typography.labelMedium,
                color = palette.textPrimary
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = tr("توهج نيون", "Neon Glow"),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textPrimary
                )
                Spacer(Modifier.width(6.dp))
                Switch(checked = enableGlow, onCheckedChange = { enableGlow = it })
            }
        }
        Slider(
            value = brushWidth,
            onValueChange = { brushWidth = it },
            valueRange = 4f..36f
        )
    }
}
