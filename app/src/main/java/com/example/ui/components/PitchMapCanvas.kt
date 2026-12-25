package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BatterHand
import com.example.data.local.DeliveryEntity
import com.example.data.local.DeliveryOutcome
import com.example.data.local.LengthZone
import com.example.data.local.PitchGeometry
import com.example.data.local.PitchViewMode
import com.example.data.local.TargetPreset
import com.example.domain.BowlingAnalytics
import com.example.ui.PendingPitchTap
import com.example.ui.theme.BailWood
import com.example.ui.theme.FloodlightGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PitchClayBottom
import com.example.ui.theme.PitchClayMid
import com.example.ui.theme.PitchClayTop
import com.example.ui.theme.PitchCrease
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchScuff
import com.example.ui.theme.SeamCrimson
import com.example.ui.theme.SkyPace
import com.example.ui.theme.StumpWood
import com.example.ui.theme.TurfStripeDark
import com.example.ui.theme.TurfStripeLight
import com.example.ui.theme.VioletExtra
import java.util.Locale
import kotlin.math.hypot

fun outcomeColor(outcome: DeliveryOutcome): Color = when {
    outcome.isWicket -> SeamCrimson
    outcome == DeliveryOutcome.FOUR || outcome == DeliveryOutcome.SIX -> FloodlightGold
    outcome == DeliveryOutcome.DOT -> SkyPace
    !outcome.isLegal -> VioletExtra
    else -> PitchEmerald
}

@Composable
fun InteractivePitchMapCanvas(
    deliveries: List<DeliveryEntity>,
    viewMode: PitchViewMode,
    batterHand: BatterHand,
    targetPreset: TargetPreset,
    showTargetZone: Boolean,
    selectedDeliveryId: Long?,
    pendingTap: PendingPitchTap?,
    onDeliveryClick: (Long) -> Unit,
    onPitchTap: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val outlineColor = MaterialTheme.colorScheme.outline

    val labelStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFD8F3E6),
        )
    }
    val pitchBandStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1F2D27).copy(alpha = 0.72f),
            letterSpacing = 0.8.sp,
        )
    }
    val markerTextStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
        )
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(TurfStripeDark)
            .border(1.dp, outlineColor, RoundedCornerShape(20.dp))
            .testTag("interactive_pitch_map")
            .semantics {
                contentDescription = "Interactive cricket pitch map. Tap anywhere on the pitch to log a delivery."
            },
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(deliveries, viewMode) {
                    detectTapGestures { offset ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val rect = computePitchRect(w, h)

                        // 1. Check if tapping an existing ball marker in BALLS mode
                        if (viewMode == PitchViewMode.BALLS) {
                            val hitRadius = 22.dp.toPx()
                            val hit = deliveries
                                .reversed()
                                .firstOrNull { d ->
                                    val bx = rect.left + d.pitchX * rect.width
                                    val by = rect.top + d.pitchY * rect.height
                                    hypot(offset.x - bx, offset.y - by) <= hitRadius
                                }
                            if (hit != null) {
                                onDeliveryClick(hit.id)
                                return@detectTapGestures
                            }
                        }

                        // 2. Otherwise map tap inside the pitch strip (or slightly outside onto edge) to log new delivery
                        val nx = ((offset.x - rect.left) / rect.width).coerceIn(0.05f, 0.95f)
                        val ny = ((offset.y - rect.top) / rect.height).coerceIn(0.04f, 0.96f)
                        onPitchTap(nx, ny)
                    }
                },
        ) {
            val pitchLeft = size.width * 0.14f
            val pitchRight = size.width * 0.80f
            val pitchTop = size.height * 0.08f
            val pitchBottom = size.height * 0.92f
            val pitchWidth = pitchRight - pitchLeft
            val pitchHeight = pitchBottom - pitchTop

            // 1. Mowed Outfield Turf Stripes
            val stripeCount = 10
            val stripeW = size.width / stripeCount
            for (i in 0 until stripeCount) {
                drawRect(
                    color = if (i % 2 == 0) TurfStripeDark else TurfStripeLight,
                    topLeft = Offset(i * stripeW, 0f),
                    size = Size(stripeW + 1f, size.height),
                )
            }

            // Subtle stadium floodlight vignette
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x2822E58B), Color.Transparent),
                    center = Offset(size.width * 0.47f, size.height * 0.42f),
                    radius = size.width * 0.65f,
                ),
                size = size,
            )

            // 2. Orientation header labels (OFF SIDE / STUMPS / LEG SIDE)
            val leftSideLabel = if (batterHand == BatterHand.RHB) "OFF SIDE" else "LEG SIDE"
            val rightSideLabel = if (batterHand == BatterHand.RHB) "LEG SIDE" else "OFF SIDE"
            drawTextAt(
                textMeasurer,
                leftSideLabel,
                Offset(pitchLeft + 4f, pitchTop * 0.25f),
                labelStyle.copy(color = Color(0xFFA7F3D0).copy(alpha = 0.85f)),
            )
            drawTextAt(
                textMeasurer,
                "BATTER (${batterHand.code})",
                Offset(pitchLeft + pitchWidth * 0.5f - 34.dp.toPx(), pitchTop * 0.25f),
                labelStyle.copy(color = Color.White),
            )
            drawTextAt(
                textMeasurer,
                rightSideLabel,
                Offset(pitchRight - 46.dp.toPx(), pitchTop * 0.25f),
                labelStyle.copy(color = Color(0xFFA7F3D0).copy(alpha = 0.85f)),
            )

            // Bottom label
            drawTextAt(
                textMeasurer,
                "BOWLER'S END · TAP PITCH TO PLOT",
                Offset(pitchLeft + pitchWidth * 0.5f - 82.dp.toPx(), pitchBottom + 10.dp.toPx()),
                labelStyle.copy(color = Color(0xFF9AB4A8)),
            )

            // 3. Sun-baked Clay Pitch Strip
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(PitchClayTop, PitchClayMid, PitchClayBottom),
                    startY = pitchTop,
                    endY = pitchBottom,
                ),
                topLeft = Offset(pitchLeft, pitchTop),
                size = Size(pitchWidth, pitchHeight),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            )

            // Worn good-length scuff patches for realism
            drawOval(
                color = PitchScuff.copy(alpha = 0.16f),
                topLeft = Offset(pitchLeft + pitchWidth * 0.24f, pitchTop + pitchHeight * 0.30f),
                size = Size(pitchWidth * 0.52f, pitchHeight * 0.22f),
            )
            drawOval(
                color = PitchScuff.copy(alpha = 0.14f),
                topLeft = Offset(pitchLeft + pitchWidth * 0.32f, pitchTop + pitchHeight * 0.04f),
                size = Size(pitchWidth * 0.36f, pitchHeight * 0.10f),
            )

            // 4. Vertical Line Corridor Sightlines (Stumps + 4th/5th Stump + Wide tramlines)
            val dashed = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            val centerX = pitchLeft + pitchWidth * 0.5f
            val stumpHalfSpan = pitchWidth * 0.055f

            // Stump corridor subtle band
            drawRect(
                color = Color(0xFF0A1D15).copy(alpha = 0.08f),
                topLeft = Offset(centerX - stumpHalfSpan, pitchTop),
                size = Size(stumpHalfSpan * 2f, pitchHeight),
            )

            // Middle / Off / Leg lines
            listOf(-1f, 0f, 1f).forEach { idx ->
                val x = centerX + idx * stumpHalfSpan
                drawLine(
                    color = Color.White.copy(alpha = if (idx == 0f) 0.40f else 0.22f),
                    start = Offset(x, pitchTop),
                    end = Offset(x, pitchBottom),
                    strokeWidth = if (idx == 0f) 1.5f else 1f,
                    pathEffect = dashed,
                )
            }

            // Wide tramlines
            listOf(0.16f, 0.84f).forEach { fx ->
                val x = pitchLeft + pitchWidth * fx
                drawLine(
                    color = PitchCrease.copy(alpha = 0.42f),
                    start = Offset(x, pitchTop),
                    end = Offset(x, pitchTop + pitchHeight * 0.14f),
                    strokeWidth = 2f,
                )
                drawLine(
                    color = PitchCrease.copy(alpha = 0.42f),
                    start = Offset(x, pitchTop),
                    end = Offset(x, pitchBottom),
                    strokeWidth = 1f,
                    pathEffect = dashed,
                )
            }

            // 5. Horizontal Length Zone Dividers & Right-Side Ruler Labels
            val zoneStops = listOf(
                Triple(0.0f, 2.2f / PitchGeometry.VISIBLE_LENGTH_METERS, LengthZone.YORKER),
                Triple(2.2f / PitchGeometry.VISIBLE_LENGTH_METERS, 4.8f / PitchGeometry.VISIBLE_LENGTH_METERS, LengthZone.FULL),
                Triple(4.8f / PitchGeometry.VISIBLE_LENGTH_METERS, 8.0f / PitchGeometry.VISIBLE_LENGTH_METERS, LengthZone.GOOD),
                Triple(8.0f / PitchGeometry.VISIBLE_LENGTH_METERS, 11.2f / PitchGeometry.VISIBLE_LENGTH_METERS, LengthZone.SHORT),
                Triple(11.2f / PitchGeometry.VISIBLE_LENGTH_METERS, 1.0f, LengthZone.BOUNCER),
            )

            zoneStops.forEach { (startF, endF, zone) ->
                val y0 = pitchTop + startF * pitchHeight
                val y1 = pitchTop + endF * pitchHeight
                val midY = (y0 + y1) * 0.5f

                // Optional zone heat fill when in ZONES mode
                if (viewMode == PitchViewMode.ZONES) {
                    val zoneBalls = deliveries.filter { PitchGeometry.lengthZoneOf(it.pitchY) == zone }
                    val pct = if (deliveries.isNotEmpty()) zoneBalls.size * 100f / deliveries.size else 0f
                    val alpha = (0.08f + (pct / 100f) * 0.55f).coerceAtMost(0.65f)
                    val zoneTint = when (zone) {
                        LengthZone.YORKER -> SkyPace
                        LengthZone.FULL -> PitchEmerald
                        LengthZone.GOOD -> FloodlightGold
                        LengthZone.SHORT -> SeamCrimson
                        else -> VioletExtra
                    }
                    drawRect(
                        color = zoneTint.copy(alpha = alpha),
                        topLeft = Offset(pitchLeft, y0),
                        size = Size(pitchWidth, y1 - y0),
                    )
                    val summaryText = "${zoneBalls.size} balls · ${String.format(Locale.US, "%.0f%%", pct)}"
                    drawTextAt(
                        textMeasurer,
                        summaryText,
                        Offset(pitchLeft + 10.dp.toPx(), midY - 6.dp.toPx()),
                        pitchBandStyle.copy(color = Color(0xFF0A1D15), fontSize = 10.sp),
                    )
                }

                // Divider line
                if (startF > 0f) {
                    drawLine(
                        color = Color(0xFF0D221B).copy(alpha = 0.25f),
                        start = Offset(pitchLeft, y0),
                        end = Offset(pitchRight, y0),
                        strokeWidth = 1.5f,
                    )
                }

                // Right ruler label + meter tick
                drawLine(
                    color = PitchEmerald.copy(alpha = 0.45f),
                    start = Offset(pitchRight + 2.dp.toPx(), y1),
                    end = Offset(pitchRight + 8.dp.toPx(), y1),
                    strokeWidth = 1.5f,
                )
                val meterVal = when (zone) {
                    LengthZone.YORKER -> "2.2m"
                    LengthZone.FULL -> "4.8m"
                    LengthZone.GOOD -> "8.0m"
                    LengthZone.SHORT -> "11.2m"
                    else -> "14.5m"
                }
                drawTextAt(
                    textMeasurer,
                    zone.shortLabel.uppercase(),
                    Offset(pitchRight + 10.dp.toPx(), midY - 8.dp.toPx()),
                    labelStyle.copy(
                        color = when (zone) {
                            LengthZone.GOOD -> FloodlightGold
                            LengthZone.YORKER -> SkyPace
                            else -> Color(0xFFCFE6DC)
                        },
                        fontSize = 8.5.sp,
                    ),
                )
                drawTextAt(
                    textMeasurer,
                    meterVal,
                    Offset(pitchRight + 10.dp.toPx(), midY + 3.dp.toPx()),
                    labelStyle.copy(color = Color(0xFF7CA092), fontSize = 8.sp),
                )
            }

            // 6. Crisp Popping Creases & Return Creases
            val creaseStroke = 2.6.dp.toPx()
            val batterPopY = pitchTop + pitchHeight * 0.085f
            drawLine(PitchCrease, Offset(pitchLeft - 4.dp.toPx(), batterPopY), Offset(pitchRight + 4.dp.toPx(), batterPopY), creaseStroke)
            drawLine(PitchCrease, Offset(pitchLeft, pitchTop), Offset(pitchRight, pitchTop), 2.dp.toPx())

            val bowlerPopY = pitchBottom - pitchHeight * 0.05f
            drawLine(PitchCrease, Offset(pitchLeft - 4.dp.toPx(), bowlerPopY), Offset(pitchRight + 4.dp.toPx(), bowlerPopY), creaseStroke)

            // 7. Wooden Stumps + Bails at Batter's & Bowler's ends
            drawStumps(centerX, pitchTop + 2.dp.toPx(), stumpHalfSpan * 2f)
            drawStumps(centerX, pitchBottom - 4.dp.toPx(), stumpHalfSpan * 2f)

            // 8. Target Accuracy Zone Reticle
            if (showTargetZone) {
                val minX = if (batterHand == BatterHand.RHB) targetPreset.minX else 1f - targetPreset.maxX
                val maxX = if (batterHand == BatterHand.RHB) targetPreset.maxX else 1f - targetPreset.minX
                val tx = pitchLeft + minX * pitchWidth
                val ty = pitchTop + targetPreset.minY * pitchHeight
                val tw = (maxX - minX) * pitchWidth
                val th = (targetPreset.maxY - targetPreset.minY) * pitchHeight

                drawRoundRect(
                    color = PitchEmerald.copy(alpha = 0.16f),
                    topLeft = Offset(tx, ty),
                    size = Size(tw, th),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                )
                drawRoundRect(
                    color = PitchEmerald.copy(alpha = 0.88f),
                    topLeft = Offset(tx, ty),
                    size = Size(tw, th),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f),
                    ),
                )
            }

            // 9. Pitch Data Layer: Heatmap OR Ball Markers
            if (viewMode == PitchViewMode.HEATMAP) {
                deliveries.forEach { d ->
                    val bx = pitchLeft + d.pitchX * pitchWidth
                    val by = pitchTop + d.pitchY * pitchHeight
                    val radius = 34.dp.toPx()
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                SeamCrimson.copy(alpha = 0.34f),
                                FloodlightGold.copy(alpha = 0.24f),
                                PitchEmerald.copy(alpha = 0.12f),
                                Color.Transparent,
                            ),
                            center = Offset(bx, by),
                            radius = radius,
                        ),
                        center = Offset(bx, by),
                        radius = radius,
                    )
                }
                // Tiny crisp cores on top of heatmap
                deliveries.forEach { d ->
                    val bx = pitchLeft + d.pitchX * pitchWidth
                    val by = pitchTop + d.pitchY * pitchHeight
                    drawCircle(
                        color = Color.White.copy(alpha = 0.65f),
                        radius = 2.5.dp.toPx(),
                        center = Offset(bx, by),
                    )
                }
            } else {
                deliveries.forEach { d ->
                    val outcome = BowlingAnalytics.outcomeOf(d)
                    val color = outcomeColor(outcome)
                    val bx = pitchLeft + d.pitchX * pitchWidth
                    val by = pitchTop + d.pitchY * pitchHeight
                    val isSelected = d.id == selectedDeliveryId

                    // Subtle halo glow
                    drawCircle(
                        color = color.copy(alpha = if (isSelected) 0.45f else 0.26f),
                        radius = if (isSelected) 16.dp.toPx() else 10.5.dp.toPx(),
                        center = Offset(bx, by),
                    )

                    // Solid cricket pitch ball dot
                    val ballRadius = if (outcome.isWicket) 8.5.dp.toPx() else if (isSelected) 8.5.dp.toPx() else 6.8.dp.toPx()
                    drawCircle(
                        color = color,
                        radius = ballRadius,
                        center = Offset(bx, by),
                    )
                    drawCircle(
                        color = if (isSelected) Color.White else Color(0xFF0A1D15).copy(alpha = 0.55f),
                        radius = ballRadius,
                        center = Offset(bx, by),
                        style = Stroke(width = if (isSelected) 2.5.dp.toPx() else 1.dp.toPx()),
                    )

                    if (outcome.isWicket) {
                        drawTextAt(
                            textMeasurer,
                            "W",
                            Offset(bx - 3.dp.toPx(), by - 6.dp.toPx()),
                            markerTextStyle,
                        )
                    } else if (outcome.isBoundary) {
                        drawTextAt(
                            textMeasurer,
                            outcome.code,
                            Offset(bx - 2.6.dp.toPx(), by - 5.5.dp.toPx()),
                            markerTextStyle.copy(color = Color(0xFF201500), fontSize = 8.sp),
                        )
                    }
                }
            }

            // 10. Live Tap Crosshair Reticle
            if (pendingTap != null) {
                val tx = pitchLeft + pendingTap.pitchX * pitchWidth
                val ty = pitchTop + pendingTap.pitchY * pitchHeight
                drawLine(Color.White.copy(alpha = 0.7f), Offset(tx, pitchTop), Offset(tx, pitchBottom), 1.dp.toPx(), pathEffect = dashed)
                drawLine(Color.White.copy(alpha = 0.7f), Offset(pitchLeft, ty), Offset(pitchRight, ty), 1.dp.toPx(), pathEffect = dashed)
                drawCircle(PitchEmerald.copy(alpha = 0.25f), radius = 18.dp.toPx(), center = Offset(tx, ty))
                drawCircle(Color.White, radius = 6.dp.toPx(), center = Offset(tx, ty))
                drawCircle(PitchEmerald, radius = 3.dp.toPx(), center = Offset(tx, ty))
            }

            // 11. Pitch Border Accent
            drawRoundRect(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(pitchLeft, pitchTop),
                size = Size(pitchWidth, pitchHeight),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                style = Stroke(width = 1.2.dp.toPx()),
            )
        }
    }
}

private data class PitchRect(val left: Float, val top: Float, val width: Float, val height: Float)

private fun computePitchRect(w: Float, h: Float): PitchRect {
    val left = w * 0.14f
    val right = w * 0.80f
    val top = h * 0.08f
    val bottom = h * 0.92f
    return PitchRect(left, top, right - left, bottom - top)
}

private fun DrawScope.drawStumps(centerX: Float, y: Float, totalSpan: Float) {
    val spacing = totalSpan / 2f
    // Bails
    drawLine(BailWood, Offset(centerX - spacing, y - 1.dp.toPx()), Offset(centerX + spacing, y - 1.dp.toPx()), 2.dp.toPx())
    // 3 Stumps
    listOf(-1f, 0f, 1f).forEach { i ->
        drawCircle(
            color = StumpWood,
            radius = 2.8.dp.toPx(),
            center = Offset(centerX + i * spacing, y),
        )
        drawCircle(
            color = Color(0xFF3E2C0B),
            radius = 2.8.dp.toPx(),
            center = Offset(centerX + i * spacing, y),
            style = Stroke(width = 0.8.dp.toPx()),
        )
    }
}

private fun DrawScope.drawTextAt(
    measurer: TextMeasurer,
    text: String,
    topLeft: Offset,
    style: TextStyle,
) {
    val result = measurer.measure(text, style = style)
    drawText(result, topLeft = topLeft)
}
