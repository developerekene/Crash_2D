package com.devekene.crash.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devekene.crash.game.GameUiState
import com.devekene.crash.game.HighwayGeometry
import com.devekene.crash.game.TrafficVehicle
import com.devekene.crash.game.VehicleType
import com.devekene.crash.ui.theme.CrashFlashRed
import com.devekene.crash.ui.theme.CrispWhite
import com.devekene.crash.ui.theme.HazardAmber
import com.devekene.crash.ui.theme.MidnightAsphalt
import com.devekene.crash.ui.theme.MotoNeonLime
import com.devekene.crash.ui.theme.NitroCyan
import com.devekene.crash.ui.theme.RacingCrimson
import com.devekene.crash.ui.theme.RacingCrimsonDark
import com.devekene.crash.ui.theme.RoadAsphalt
import com.devekene.crash.ui.theme.RoadAsphaltDark
import com.devekene.crash.ui.theme.RoadShoulder
import com.devekene.crash.ui.theme.TrafficBlue
import com.devekene.crash.ui.theme.TrafficEmerald
import com.devekene.crash.ui.theme.TrafficGold
import com.devekene.crash.ui.theme.TrafficSilver
import com.devekene.crash.ui.theme.TrafficViolet
import com.devekene.crash.ui.theme.TruckCabOrange
import com.devekene.crash.ui.theme.TruckTrailerSlate
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun HighwayCanvas(
    state: GameUiState,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val shakeX = if (state.screenShake > 0f) {
                sin(state.screenShake * 55f) * state.screenShake * 14.dp.toPx()
            } else 0f
            val shakeY = if (state.screenShake > 0f) {
                sin(state.screenShake * 41f) * state.screenShake * 10.dp.toPx()
            } else 0f

            withTransform({
                translate(left = shakeX, top = shakeY)
            }) {
                drawHighwayBackground(w, h, state.roadScrollProgress, state.speedKmh)

                // Draw oncoming traffic vehicles (Cars, Trucks, Motorcycles)
                for (vehicle in state.traffic) {
                    drawTrafficVehicle(vehicle, w, h)
                }

                // Draw player's crimson sports car
                val playerX = (HighwayGeometry.laneCenterX(state.playerLanePosition) +
                    state.playerBumpOffset * 0.15f) * w
                val playerY = HighwayGeometry.PLAYER_Y_CENTER * h
                val playerW = w * HighwayGeometry.LANE_WIDTH * HighwayGeometry.PLAYER_WIDTH_RATIO_OF_LANE
                val playerH = h * HighwayGeometry.PLAYER_HEIGHT_NORMALIZED
                drawPlayerSportsCar(
                    centerX = playerX,
                    centerY = playerY,
                    carWidth = playerW,
                    carHeight = playerH,
                    tiltDegrees = state.playerTiltDegrees,
                    isHighSpeed = state.multiplier >= 3
                )

                // Draw particles (exhaust, sparks, explosion debris)
                for (p in state.particles) {
                    val progress = (p.lifeSeconds / p.maxLifeSeconds).coerceIn(0f, 1f)
                    val alpha = (1f - progress) * p.color.alpha
                    drawCircle(
                        color = p.color.copy(alpha = alpha),
                        radius = p.radiusDp.dp.toPx() * (1f - progress * 0.35f),
                        center = Offset(p.xNormalized * w, p.yNormalized * h)
                    )
                }
            }

            if (state.crashFlashAlpha > 0f) {
                drawRect(
                    color = CrashFlashRed.copy(alpha = state.crashFlashAlpha * 0.45f),
                    size = size
                )
            }
        }

        // Crisp floating near-miss popups
        androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }
            for (popup in state.popups) {
                val alpha = (1f - (popup.ageSeconds / 0.85f)).coerceIn(0f, 1f)
                Text(
                    text = popup.text,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    ),
                    color = popup.color.copy(alpha = alpha),
                    modifier = Modifier.offset {
                        IntOffset(
                            x = (popup.xNormalized * widthPx - 64.dp.toPx()).roundToInt(),
                            y = (popup.yNormalized * heightPx).roundToInt()
                        )
                    }
                )
            }
        }
    }
}

private fun DrawScope.drawHighwayBackground(
    w: Float,
    h: Float,
    scrollProgress: Float,
    speedKmh: Int
) {
    // Shoulders
    drawRect(color = RoadShoulder, size = Size(w, h))

    val roadLeftPx = HighwayGeometry.ROAD_LEFT * w
    val roadRightPx = HighwayGeometry.ROAD_RIGHT * w
    val roadWidthPx = roadRightPx - roadLeftPx
    val laneWidthPx = roadWidthPx / 3f

    // Asphalt gradient
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(RoadAsphaltDark, RoadAsphalt, RoadAsphalt, RoadAsphaltDark),
            startX = roadLeftPx,
            endX = roadRightPx
        ),
        topLeft = Offset(roadLeftPx, 0f),
        size = Size(roadWidthPx, h)
    )

    // Subtle speed streaks on asphalt at higher speeds
    val streakCount = if (speedKmh > 160) 10 else 6
    val streakAlpha = ((speedKmh - 100) / 220f).coerceIn(0.03f, 0.14f)
    for (i in 0 until streakCount) {
        val xFrac = 0.12f + (i * 0.083f) % 0.76f
        val offsetY = ((scrollProgress * 2.2f + i * 0.31f) % 1f) * (h + 120f) - 60f
        drawLine(
            color = NitroCyan.copy(alpha = streakAlpha),
            start = Offset(xFrac * w, offsetY),
            end = Offset(xFrac * w, offsetY + 52.dp.toPx()),
            strokeWidth = 1.5.dp.toPx()
        )
    }

    // Racing red/white rumble curbs on road edges
    val curbWidth = 6.dp.toPx()
    val curbSegment = 44.dp.toPx()
    val curbScroll = scrollProgress * curbSegment * 2f
    var y = -curbSegment * 2f + curbScroll
    var stripeIdx = 0
    while (y < h + curbSegment) {
        val stripeColor = if (stripeIdx % 2 == 0) RacingCrimson else CrispWhite.copy(alpha = 0.9f)
        drawRect(
            color = stripeColor,
            topLeft = Offset(roadLeftPx - curbWidth, y),
            size = Size(curbWidth, curbSegment)
        )
        drawRect(
            color = stripeColor,
            topLeft = Offset(roadRightPx, y),
            size = Size(curbWidth, curbSegment)
        )
        // Outer neon guardrail posts on shoulders
        if (stripeIdx % 2 == 0) {
            drawCircle(
                color = NitroCyan.copy(alpha = 0.35f),
                radius = 3.dp.toPx(),
                center = Offset(roadLeftPx * 0.45f, y + curbSegment * 0.5f)
            )
            drawCircle(
                color = NitroCyan.copy(alpha = 0.35f),
                radius = 3.dp.toPx(),
                center = Offset(roadRightPx + (w - roadRightPx) * 0.55f, y + curbSegment * 0.5f)
            )
        }
        y += curbSegment
        stripeIdx++
    }

    // Dashed lane dividers (2 dividers separating 3 lanes)
    val dashLen = 36.dp.toPx()
    val dashGap = 32.dp.toPx()
    val dashCycle = dashLen + dashGap
    val dashScroll = scrollProgress * dashCycle
    val divider1X = roadLeftPx + laneWidthPx
    val divider2X = roadLeftPx + laneWidthPx * 2f

    var dy = -dashCycle + dashScroll
    while (dy < h + dashCycle) {
        drawRoundRect(
            color = HazardAmber.copy(alpha = 0.85f),
            topLeft = Offset(divider1X - 2.dp.toPx(), dy),
            size = Size(4.dp.toPx(), dashLen),
            cornerRadius = CornerRadius(2.dp.toPx())
        )
        drawRoundRect(
            color = HazardAmber.copy(alpha = 0.85f),
            topLeft = Offset(divider2X - 2.dp.toPx(), dy),
            size = Size(4.dp.toPx(), dashLen),
            cornerRadius = CornerRadius(2.dp.toPx())
        )
        dy += dashCycle
    }
}

private fun DrawScope.drawPlayerSportsCar(
    centerX: Float,
    centerY: Float,
    carWidth: Float,
    carHeight: Float,
    tiltDegrees: Float,
    isHighSpeed: Boolean
) {
    withTransform({
        rotate(degrees = tiltDegrees, pivot = Offset(centerX, centerY))
    }) {
        val left = centerX - carWidth / 2f
        val top = centerY - carHeight / 2f

        // Forward glowing cyan headlight cones
        val beamPath = Path().apply {
            moveTo(left + carWidth * 0.16f, top + carHeight * 0.05f)
            lineTo(left - carWidth * 0.35f, top - carHeight * 1.15f)
            lineTo(left + carWidth * 1.35f, top - carHeight * 1.15f)
            lineTo(left + carWidth * 0.84f, top + carHeight * 0.05f)
            close()
        }
        drawPath(
            path = beamPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, NitroCyan.copy(alpha = 0.19f)),
                startY = top - carHeight * 1.15f,
                endY = top + carHeight * 0.05f
            )
        )

        // Drop shadow
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.45f),
            topLeft = Offset(left + 3.dp.toPx(), top + 5.dp.toPx()),
            size = Size(carWidth, carHeight),
            cornerRadius = CornerRadius(carWidth * 0.28f)
        )

        // Wheels (4 dark tires slightly protruding)
        val tireW = carWidth * 0.14f
        val tireH = carHeight * 0.19f
        val tirePositions = listOf(
            Offset(left - tireW * 0.28f, top + carHeight * 0.16f),
            Offset(left + carWidth - tireW * 0.72f, top + carHeight * 0.16f),
            Offset(left - tireW * 0.28f, top + carHeight * 0.66f),
            Offset(left + carWidth - tireW * 0.72f, top + carHeight * 0.66f)
        )
        tirePositions.forEach { pos ->
            drawRoundRect(
                color = Color(0xFF0A0D14),
                topLeft = pos,
                size = Size(tireW, tireH),
                cornerRadius = CornerRadius(3.dp.toPx())
            )
        }

        // Main crimson sports car body
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(RacingCrimson, RacingCrimsonDark),
                startY = top,
                endY = top + carHeight
            ),
            topLeft = Offset(left, top),
            size = Size(carWidth, carHeight),
            cornerRadius = CornerRadius(carWidth * 0.30f)
        )

        // Twin white racing stripes down the center
        val stripeW = carWidth * 0.11f
        val stripeGap = carWidth * 0.06f
        drawRect(
            color = CrispWhite.copy(alpha = 0.94f),
            topLeft = Offset(centerX - stripeGap * 0.5f - stripeW, top + carHeight * 0.03f),
            size = Size(stripeW, carHeight * 0.94f)
        )
        drawRect(
            color = CrispWhite.copy(alpha = 0.94f),
            topLeft = Offset(centerX + stripeGap * 0.5f, top + carHeight * 0.03f),
            size = Size(stripeW, carHeight * 0.94f)
        )

        // Aerodynamic cockpit & tinted windshield
        drawRoundRect(
            color = MidnightAsphalt,
            topLeft = Offset(left + carWidth * 0.15f, top + carHeight * 0.26f),
            size = Size(carWidth * 0.70f, carHeight * 0.44f),
            cornerRadius = CornerRadius(carWidth * 0.18f)
        )
        // Roof panel
        drawRoundRect(
            color = RacingCrimsonDark,
            topLeft = Offset(left + carWidth * 0.21f, top + carHeight * 0.42f),
            size = Size(carWidth * 0.58f, carHeight * 0.20f),
            cornerRadius = CornerRadius(carWidth * 0.10f)
        )

        // Rear spoiler wing
        drawRoundRect(
            color = Color(0xFF1F2937),
            topLeft = Offset(left - carWidth * 0.04f, top + carHeight * 0.87f),
            size = Size(carWidth * 1.08f, carHeight * 0.08f),
            cornerRadius = CornerRadius(3.dp.toPx())
        )

        // Cyan glowing headlights
        drawRoundRect(
            color = NitroCyan,
            topLeft = Offset(left + carWidth * 0.12f, top + carHeight * 0.03f),
            size = Size(carWidth * 0.20f, carHeight * 0.07f),
            cornerRadius = CornerRadius(3.dp.toPx())
        )
        drawRoundRect(
            color = NitroCyan,
            topLeft = Offset(left + carWidth * 0.68f, top + carHeight * 0.03f),
            size = Size(carWidth * 0.20f, carHeight * 0.07f),
            cornerRadius = CornerRadius(3.dp.toPx())
        )

        // Rear nitro exhaust glow at high multipliers
        if (isHighSpeed) {
            drawCircle(
                color = NitroCyan.copy(alpha = 0.85f),
                radius = carWidth * 0.10f,
                center = Offset(left + carWidth * 0.30f, top + carHeight * 1.01f)
            )
            drawCircle(
                color = NitroCyan.copy(alpha = 0.85f),
                radius = carWidth * 0.10f,
                center = Offset(left + carWidth * 0.70f, top + carHeight * 1.01f)
            )
        }
    }
}

private fun DrawScope.drawTrafficVehicle(
    vehicle: TrafficVehicle,
    w: Float,
    h: Float
) {
    val centerX = HighwayGeometry.laneCenterX(vehicle.lane.index.toFloat()) * w
    val centerY = vehicle.yNormalized * h
    val vWidth = w * HighwayGeometry.LANE_WIDTH * vehicle.type.widthRatioOfLane
    val vHeight = h * vehicle.type.heightNormalized
    val left = centerX - vWidth / 2f
    val top = centerY - vHeight / 2f

    // Downward facing headlight cone (approaching traffic proceeds downward)
    val coneAlpha = if (vehicle.type == VehicleType.MOTORCYCLE) 0.20f else 0.14f
    val headlightColor = Color(0xFFFFE599)
    val conePath = Path().apply {
        moveTo(left + vWidth * 0.20f, top + vHeight * 0.96f)
        lineTo(left - vWidth * 0.25f, top + vHeight * 1.55f)
        lineTo(left + vWidth * 1.25f, top + vHeight * 1.55f)
        lineTo(left + vWidth * 0.80f, top + vHeight * 0.96f)
        close()
    }
    drawPath(
        path = conePath,
        brush = Brush.verticalGradient(
            colors = listOf(headlightColor.copy(alpha = coneAlpha), Color.Transparent),
            startY = top + vHeight * 0.96f,
            endY = top + vHeight * 1.55f
        )
    )

    when (vehicle.type) {
        VehicleType.CAR -> drawTrafficCar(left, top, vWidth, vHeight, vehicle.colorIndex)
        VehicleType.TRUCK -> drawTrafficTruck(left, top, vWidth, vHeight)
        VehicleType.MOTORCYCLE -> drawTrafficMotorcycle(centerX, left, top, vWidth, vHeight)
    }
}

private fun DrawScope.drawTrafficCar(
    left: Float,
    top: Float,
    vWidth: Float,
    vHeight: Float,
    colorIndex: Int
) {
    val bodyColor = when (colorIndex % 5) {
        0 -> TrafficBlue
        1 -> TrafficGold
        2 -> TrafficEmerald
        3 -> TrafficViolet
        else -> TrafficSilver
    }

    // Shadow
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.4f),
        topLeft = Offset(left + 3.dp.toPx(), top + 4.dp.toPx()),
        size = Size(vWidth, vHeight),
        cornerRadius = CornerRadius(vWidth * 0.26f)
    )

    // Body
    drawRoundRect(
        color = bodyColor,
        topLeft = Offset(left, top),
        size = Size(vWidth, vHeight),
        cornerRadius = CornerRadius(vWidth * 0.26f)
    )

    // Cabin / windshield (facing down)
    drawRoundRect(
        color = MidnightAsphalt,
        topLeft = Offset(left + vWidth * 0.14f, top + vHeight * 0.30f),
        size = Size(vWidth * 0.72f, vHeight * 0.44f),
        cornerRadius = CornerRadius(vWidth * 0.16f)
    )
    drawRoundRect(
        color = bodyColor.copy(alpha = 0.85f),
        topLeft = Offset(left + vWidth * 0.20f, top + vHeight * 0.36f),
        size = Size(vWidth * 0.60f, vHeight * 0.22f),
        cornerRadius = CornerRadius(vWidth * 0.10f)
    )

    // Warm yellow headlights at bottom front
    drawRoundRect(
        color = Color(0xFFFFF3B0),
        topLeft = Offset(left + vWidth * 0.12f, top + vHeight * 0.90f),
        size = Size(vWidth * 0.22f, vHeight * 0.07f),
        cornerRadius = CornerRadius(2.dp.toPx())
    )
    drawRoundRect(
        color = Color(0xFFFFF3B0),
        topLeft = Offset(left + vWidth * 0.66f, top + vHeight * 0.90f),
        size = Size(vWidth * 0.22f, vHeight * 0.07f),
        cornerRadius = CornerRadius(2.dp.toPx())
    )
    // Red taillights at top rear
    drawRect(
        color = CrashFlashRed,
        topLeft = Offset(left + vWidth * 0.16f, top + vHeight * 0.03f),
        size = Size(vWidth * 0.20f, vHeight * 0.04f)
    )
    drawRect(
        color = CrashFlashRed,
        topLeft = Offset(left + vWidth * 0.64f, top + vHeight * 0.03f),
        size = Size(vWidth * 0.20f, vHeight * 0.04f)
    )
}

private fun DrawScope.drawTrafficTruck(
    left: Float,
    top: Float,
    vWidth: Float,
    vHeight: Float
) {
    // Shadow
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.48f),
        topLeft = Offset(left + 4.dp.toPx(), top + 5.dp.toPx()),
        size = Size(vWidth, vHeight),
        cornerRadius = CornerRadius(8.dp.toPx())
    )

    // Long cargo trailer (top 72%)
    val trailerH = vHeight * 0.72f
    drawRoundRect(
        color = TruckTrailerSlate,
        topLeft = Offset(left, top),
        size = Size(vWidth, trailerH),
        cornerRadius = CornerRadius(6.dp.toPx())
    )
    // Ribbed trailer roof lines & hazard border
    drawRoundRect(
        color = CrispWhite.copy(alpha = 0.18f),
        topLeft = Offset(left + vWidth * 0.10f, top + trailerH * 0.06f),
        size = Size(vWidth * 0.80f, trailerH * 0.86f),
        cornerRadius = CornerRadius(4.dp.toPx()),
        style = Stroke(width = 2.dp.toPx())
    )
    // Amber hazard stripe at rear of trailer
    drawRect(
        color = HazardAmber,
        topLeft = Offset(left + vWidth * 0.08f, top + trailerH * 0.03f),
        size = Size(vWidth * 0.84f, vHeight * 0.03f)
    )

    // Orange truck cab at bottom front (facing down)
    val cabTop = top + trailerH + vHeight * 0.02f
    val cabH = vHeight * 0.26f
    drawRoundRect(
        color = TruckCabOrange,
        topLeft = Offset(left + vWidth * 0.05f, cabTop),
        size = Size(vWidth * 0.90f, cabH),
        cornerRadius = CornerRadius(8.dp.toPx())
    )
    // Cab windshield
    drawRoundRect(
        color = MidnightAsphalt,
        topLeft = Offset(left + vWidth * 0.14f, cabTop + cabH * 0.46f),
        size = Size(vWidth * 0.72f, cabH * 0.30f),
        cornerRadius = CornerRadius(4.dp.toPx())
    )
    // Headlights
    drawRoundRect(
        color = Color(0xFFFFF3B0),
        topLeft = Offset(left + vWidth * 0.14f, cabTop + cabH * 0.84f),
        size = Size(vWidth * 0.20f, cabH * 0.14f),
        cornerRadius = CornerRadius(2.dp.toPx())
    )
    drawRoundRect(
        color = Color(0xFFFFF3B0),
        topLeft = Offset(left + vWidth * 0.66f, cabTop + cabH * 0.84f),
        size = Size(vWidth * 0.20f, cabH * 0.14f),
        cornerRadius = CornerRadius(2.dp.toPx())
    )
}

private fun DrawScope.drawTrafficMotorcycle(
    centerX: Float,
    left: Float,
    top: Float,
    vWidth: Float,
    vHeight: Float
) {
    // Tires
    drawRoundRect(
        color = Color(0xFF0A0D14),
        topLeft = Offset(centerX - vWidth * 0.16f, top),
        size = Size(vWidth * 0.32f, vHeight),
        cornerRadius = CornerRadius(vWidth * 0.16f)
    )

    // Sleek neon-lime fairing & frame
    drawRoundRect(
        color = MotoNeonLime,
        topLeft = Offset(left + vWidth * 0.16f, top + vHeight * 0.14f),
        size = Size(vWidth * 0.68f, vHeight * 0.72f),
        cornerRadius = CornerRadius(vWidth * 0.32f)
    )

    // Rider shoulders
    drawRoundRect(
        color = Color(0xFF1E293B),
        topLeft = Offset(left, top + vHeight * 0.30f),
        size = Size(vWidth, vHeight * 0.34f),
        cornerRadius = CornerRadius(vWidth * 0.4f)
    )

    // Rider helmet with cyan visor
    drawCircle(
        color = CrispWhite,
        radius = vWidth * 0.28f,
        center = Offset(centerX, top + vHeight * 0.50f)
    )
    drawCircle(
        color = NitroCyan,
        radius = vWidth * 0.16f,
        center = Offset(centerX, top + vHeight * 0.57f)
    )

    // Bright single headlight at front
    drawCircle(
        color = Color(0xFFFFF3B0),
        radius = vWidth * 0.15f,
        center = Offset(centerX, top + vHeight * 0.90f)
    )
}
