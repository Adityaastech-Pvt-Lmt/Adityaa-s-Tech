package com.example.ui.canvas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.data.CarBodyStyle
import com.example.data.CarSpec
import com.example.game.TrafficCar
import com.example.game.TrafficType
import kotlin.math.sin

fun DrawScope.drawPlayerCar(
    car: CarSpec,
    center: Offset,
    widthPx: Float,
    heightPx: Float,
    rotationDeg: Float,
    nitroActive: Boolean,
    hasShield: Boolean,
    flickerAlpha: Float,
    timeSec: Float,
    showHeadlightCones: Boolean = true,
) {
    rotate(degrees = rotationDeg, pivot = center) {
        val left = center.x - widthPx * 0.5f
        val top = center.y - heightPx * 0.5f

        // Ground headlight cones
        if (showHeadlightCones) {
            val coneLen = heightPx * if (nitroActive) 3.4f else 2.65f
            for (side in listOf(-1f, 1f)) {
                val hx = center.x + side * widthPx * 0.28f
                val hy = top + heightPx * 0.08f
                val conePath = Path().apply {
                    moveTo(hx - widthPx * 0.10f, hy)
                    lineTo(hx + widthPx * 0.10f, hy)
                    lineTo(hx + side * widthPx * 0.36f + widthPx * 0.32f, hy - coneLen)
                    lineTo(hx + side * widthPx * 0.36f - widthPx * 0.32f, hy - coneLen)
                    close()
                }
                drawPath(
                    path = conePath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0x66FFF4CC),
                            Color(0x1FFFF0B5),
                            Color.Transparent,
                        ),
                        startY = hy,
                        endY = hy - coneLen,
                    ),
                )
            }
        }

        // Contact drop shadow
        drawRoundRect(
            color = Color(0x99000000),
            topLeft = Offset(left - widthPx * 0.06f, top + heightPx * 0.06f),
            size = Size(widthPx * 1.12f, heightPx * 0.98f),
            cornerRadius = CornerRadius(widthPx * 0.24f, widthPx * 0.24f),
        )

        // Subtle underglow
        val underglowColor = if (nitroActive) Color(0xFF00E5FF) else car.accentGlow
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    underglowColor.copy(alpha = if (nitroActive) 0.48f else 0.20f),
                    Color.Transparent,
                ),
                center = Offset(center.x, center.y + heightPx * 0.06f),
                radius = widthPx * 0.95f,
            ),
            topLeft = Offset(center.x - widthPx * 0.85f, center.y - heightPx * 0.55f),
            size = Size(widthPx * 1.7f, heightPx * 1.25f),
        )

        // Wheels
        val wheelW = widthPx * 0.16f
        val wheelH = heightPx * 0.21f
        val wheelColor = Color(0xFF101319)
        drawRoundRect(wheelColor, Offset(left - wheelW * 0.35f, top + heightPx * 0.14f), Size(wheelW, wheelH), CornerRadius(6f, 6f))
        drawRoundRect(wheelColor, Offset(left + widthPx - wheelW * 0.65f, top + heightPx * 0.14f), Size(wheelW, wheelH), CornerRadius(6f, 6f))
        drawRoundRect(wheelColor, Offset(left - wheelW * 0.35f, top + heightPx * 0.65f), Size(wheelW, wheelH), CornerRadius(6f, 6f))
        drawRoundRect(wheelColor, Offset(left + widthPx - wheelW * 0.65f, top + heightPx * 0.65f), Size(wheelW, wheelH), CornerRadius(6f, 6f))

        // Exhaust flames
        val flamePulse = 0.78f + sin(timeSec * 42f) * 0.22f
        val flameLen = heightPx * (if (nitroActive) 0.44f else 0.14f) * flamePulse
        val outerFlameColor = if (nitroActive) Color(0xFF00E5FF) else Color(0xFFFF6D2E)
        val innerFlameColor = if (nitroActive) Color(0xFFFFFFFF) else Color(0xFFFFE57F)
        for (side in listOf(-1f, 1f)) {
            val ex = center.x + side * widthPx * 0.20f
            val ey = top + heightPx * 0.96f
            val outer = Path().apply {
                moveTo(ex - widthPx * 0.085f, ey)
                lineTo(ex + widthPx * 0.085f, ey)
                lineTo(ex, ey + flameLen)
                close()
            }
            drawPath(outer, color = outerFlameColor.copy(alpha = flickerAlpha * if (nitroActive) 0.95f else 0.62f))
            val inner = Path().apply {
                moveTo(ex - widthPx * 0.045f, ey)
                lineTo(ex + widthPx * 0.045f, ey)
                lineTo(ex, ey + flameLen * 0.62f)
                close()
            }
            drawPath(inner, color = innerFlameColor.copy(alpha = flickerAlpha * 0.9f))
        }

        // Main chassis shell
        val bodyPath = Path().apply {
            moveTo(center.x - widthPx * 0.34f, top)
            quadraticTo(center.x, top - heightPx * 0.06f, center.x + widthPx * 0.34f, top)
            lineTo(center.x + widthPx * 0.48f, top + heightPx * 0.22f)
            lineTo(center.x + widthPx * 0.50f, top + heightPx * 0.74f)
            lineTo(center.x + widthPx * 0.44f, top + heightPx * 0.96f)
            lineTo(center.x - widthPx * 0.44f, top + heightPx * 0.96f)
            lineTo(center.x - widthPx * 0.50f, top + heightPx * 0.74f)
            lineTo(center.x - widthPx * 0.48f, top + heightPx * 0.22f)
            close()
        }
        drawPath(
            path = bodyPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    car.primaryColor.copy(alpha = flickerAlpha),
                    car.primaryColor.copy(alpha = flickerAlpha * 0.86f),
                ),
                startY = top,
                endY = top + heightPx,
            ),
        )

        // Subtle side highlight bevels
        drawRoundRect(
            color = Color.White.copy(alpha = 0.18f * flickerAlpha),
            topLeft = Offset(left + widthPx * 0.08f, top + heightPx * 0.20f),
            size = Size(widthPx * 0.08f, heightPx * 0.56f),
            cornerRadius = CornerRadius(8f, 8f),
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.18f * flickerAlpha),
            topLeft = Offset(left + widthPx * 0.84f, top + heightPx * 0.20f),
            size = Size(widthPx * 0.08f, heightPx * 0.56f),
            cornerRadius = CornerRadius(8f, 8f),
        )

        // Center racing stripe(s)
        when (car.bodyStyle) {
            CarBodyStyle.GT_COUPE, CarBodyStyle.HYPER_X -> {
                drawRect(
                    color = car.stripeColor.copy(alpha = 0.92f * flickerAlpha),
                    topLeft = Offset(center.x - widthPx * 0.095f, top + heightPx * 0.01f),
                    size = Size(widthPx * 0.075f, heightPx * 0.94f),
                )
                drawRect(
                    color = car.stripeColor.copy(alpha = 0.92f * flickerAlpha),
                    topLeft = Offset(center.x + widthPx * 0.02f, top + heightPx * 0.01f),
                    size = Size(widthPx * 0.075f, heightPx * 0.94f),
                )
            }
            CarBodyStyle.WEDGE_RS, CarBodyStyle.AERO_PROTOTYPE -> {
                drawRect(
                    color = car.stripeColor.copy(alpha = 0.85f * flickerAlpha),
                    topLeft = Offset(center.x - widthPx * 0.11f, top + heightPx * 0.01f),
                    size = Size(widthPx * 0.22f, heightPx * 0.92f),
                )
            }
        }

        // Front aerodynamic splitter
        drawRoundRect(
            color = car.secondaryColor.copy(alpha = flickerAlpha),
            topLeft = Offset(center.x - widthPx * 0.36f, top + heightPx * 0.02f),
            size = Size(widthPx * 0.72f, heightPx * 0.08f),
            cornerRadius = CornerRadius(6f, 6f),
        )

        // Windshield & greenhouse cockpit
        val glassPath = Path().apply {
            moveTo(center.x - widthPx * 0.31f, top + heightPx * 0.28f)
            lineTo(center.x + widthPx * 0.31f, top + heightPx * 0.28f)
            lineTo(center.x + widthPx * 0.24f, top + heightPx * 0.56f)
            lineTo(center.x - widthPx * 0.24f, top + heightPx * 0.56f)
            close()
        }
        drawPath(
            path = glassPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF0A1424).copy(alpha = flickerAlpha),
                    Color(0xFF1A2D46).copy(alpha = flickerAlpha),
                ),
                startY = top + heightPx * 0.28f,
                endY = top + heightPx * 0.56f,
            ),
        )
        // Specular windshield glint
        val glintPath = Path().apply {
            moveTo(center.x - widthPx * 0.22f, top + heightPx * 0.30f)
            lineTo(center.x - widthPx * 0.06f, top + heightPx * 0.30f)
            lineTo(center.x - widthPx * 0.14f, top + heightPx * 0.44f)
            lineTo(center.x - widthPx * 0.26f, top + heightPx * 0.44f)
            close()
        }
        drawPath(glintPath, color = Color.White.copy(alpha = 0.28f * flickerAlpha))

        // Roof panel
        drawRoundRect(
            color = car.secondaryColor.copy(alpha = flickerAlpha),
            topLeft = Offset(center.x - widthPx * 0.24f, top + heightPx * 0.46f),
            size = Size(widthPx * 0.48f, heightPx * 0.21f),
            cornerRadius = CornerRadius(widthPx * 0.10f, widthPx * 0.10f),
        )

        // Rear deck louvered glass
        val rearGlass = Path().apply {
            moveTo(center.x - widthPx * 0.24f, top + heightPx * 0.67f)
            lineTo(center.x + widthPx * 0.24f, top + heightPx * 0.67f)
            lineTo(center.x + widthPx * 0.30f, top + heightPx * 0.80f)
            lineTo(center.x - widthPx * 0.30f, top + heightPx * 0.80f)
            close()
        }
        drawPath(rearGlass, color = Color(0xFF0E1624).copy(alpha = flickerAlpha))

        // Side mirrors
        drawRoundRect(car.primaryColor.copy(alpha = flickerAlpha), Offset(left - widthPx * 0.09f, top + heightPx * 0.32f), Size(widthPx * 0.13f, heightPx * 0.065f), CornerRadius(4f, 4f))
        drawRoundRect(car.primaryColor.copy(alpha = flickerAlpha), Offset(left + widthPx - widthPx * 0.04f, top + heightPx * 0.32f), Size(widthPx * 0.13f, heightPx * 0.065f), CornerRadius(4f, 4f))

        // Rear carbon GT wing spoiler
        drawRoundRect(
            color = car.secondaryColor.copy(alpha = flickerAlpha),
            topLeft = Offset(left - widthPx * 0.04f, top + heightPx * 0.84f),
            size = Size(widthPx * 1.08f, heightPx * 0.09f),
            cornerRadius = CornerRadius(4f, 4f),
        )
        // Wing endplates
        drawRect(car.accentGlow.copy(alpha = 0.85f * flickerAlpha), Offset(left - widthPx * 0.04f, top + heightPx * 0.82f), Size(widthPx * 0.06f, heightPx * 0.13f))
        drawRect(car.accentGlow.copy(alpha = 0.85f * flickerAlpha), Offset(left + widthPx * 0.98f, top + heightPx * 0.82f), Size(widthPx * 0.06f, heightPx * 0.13f))

        // Headlights
        val hlColor = Color(0xFFFFF8D9).copy(alpha = flickerAlpha)
        drawRoundRect(hlColor, Offset(center.x - widthPx * 0.38f, top + heightPx * 0.05f), Size(widthPx * 0.18f, heightPx * 0.06f), CornerRadius(4f, 4f))
        drawRoundRect(hlColor, Offset(center.x + widthPx * 0.20f, top + heightPx * 0.05f), Size(widthPx * 0.18f, heightPx * 0.06f), CornerRadius(4f, 4f))

        // Glowing taillights bar
        drawRoundRect(
            color = Color(0xFFFF2442).copy(alpha = flickerAlpha),
            topLeft = Offset(center.x - widthPx * 0.40f, top + heightPx * 0.92f),
            size = Size(widthPx * 0.24f, heightPx * 0.045f),
            cornerRadius = CornerRadius(3f, 3f),
        )
        drawRoundRect(
            color = Color(0xFFFF2442).copy(alpha = flickerAlpha),
            topLeft = Offset(center.x + widthPx * 0.16f, top + heightPx * 0.92f),
            size = Size(widthPx * 0.24f, heightPx * 0.045f),
            cornerRadius = CornerRadius(3f, 3f),
        )

        // Shield energy bubble
        if (hasShield) {
            val pulse = 0.82f + sin(timeSec * 8f) * 0.18f
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x112EE59D),
                        Color(0x552EE59D),
                        Color(0xAA2EE59D),
                    ),
                    center = center,
                    radius = heightPx * 0.72f,
                ),
                topLeft = Offset(center.x - widthPx * 0.72f * pulse, center.y - heightPx * 0.62f * pulse),
                size = Size(widthPx * 1.44f * pulse, heightPx * 1.24f * pulse),
            )
        }
    }
}

fun DrawScope.drawTrafficCar(
    car: TrafficCar,
    center: Offset,
    widthPx: Float,
    heightPx: Float,
    timeSec: Float,
) {
    val left = center.x - widthPx * 0.5f
    val top = center.y - heightPx * 0.5f

    // Ground shadow
    drawRoundRect(
        color = Color(0x77000000),
        topLeft = Offset(left - 4f, top + 6f),
        size = Size(widthPx + 8f, heightPx + 2f),
        cornerRadius = CornerRadius(widthPx * 0.18f, widthPx * 0.18f),
    )

    // Wheels
    val wheelW = widthPx * 0.14f
    val wheelH = heightPx * 0.18f
    val wheelColor = Color(0xFF0E1117)
    drawRect(wheelColor, Offset(left - wheelW * 0.25f, top + heightPx * 0.16f), Size(wheelW, wheelH))
    drawRect(wheelColor, Offset(left + widthPx - wheelW * 0.75f, top + heightPx * 0.16f), Size(wheelW, wheelH))
    drawRect(wheelColor, Offset(left - wheelW * 0.25f, top + heightPx * 0.68f), Size(wheelW, wheelH))
    drawRect(wheelColor, Offset(left + widthPx - wheelW * 0.75f, top + heightPx * 0.68f), Size(wheelW, wheelH))

    when (car.type) {
        TrafficType.TRUCK -> {
            // Tractor cab
            drawRoundRect(
                color = car.secondaryColor,
                topLeft = Offset(left + widthPx * 0.08f, top),
                size = Size(widthPx * 0.84f, heightPx * 0.26f),
                cornerRadius = CornerRadius(widthPx * 0.14f, widthPx * 0.14f),
            )
            // Windshield
            drawRoundRect(
                color = Color(0xFF102032),
                topLeft = Offset(left + widthPx * 0.16f, top + heightPx * 0.05f),
                size = Size(widthPx * 0.68f, heightPx * 0.11f),
                cornerRadius = CornerRadius(4f, 4f),
            )
            // Long cargo container
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(car.primaryColor, car.primaryColor.copy(alpha = 0.85f), Color.White.copy(alpha = 0.35f)),
                    startX = left,
                    endX = left + widthPx,
                ),
                topLeft = Offset(left, top + heightPx * 0.24f),
                size = Size(widthPx, heightPx * 0.76f),
                cornerRadius = CornerRadius(8f, 8f),
            )
            // Rib lines on trailer
            for (r in 1..4) {
                val ry = top + heightPx * (0.24f + r * 0.15f)
                drawLine(Color.Black.copy(alpha = 0.14f), Offset(left + 4f, ry), Offset(left + widthPx - 4f, ry), 2f)
            }
        }
        else -> {
            val radius = when (car.type) {
                TrafficType.SPORT -> widthPx * 0.28f
                TrafficType.SUV -> widthPx * 0.18f
                else -> widthPx * 0.24f
            }
            drawRoundRect(
                color = car.primaryColor,
                topLeft = Offset(left, top),
                size = Size(widthPx, heightPx),
                cornerRadius = CornerRadius(radius, radius),
            )
            // Windshield
            drawRoundRect(
                color = Color(0xFF0E1828),
                topLeft = Offset(left + widthPx * 0.14f, top + heightPx * 0.24f),
                size = Size(widthPx * 0.72f, heightPx * 0.20f),
                cornerRadius = CornerRadius(6f, 6f),
            )
            // Roof
            val roofTop = if (car.type == TrafficType.SUV) 0.39f else 0.42f
            val roofHeight = if (car.type == TrafficType.SUV) 0.38f else 0.26f
            drawRoundRect(
                color = car.secondaryColor,
                topLeft = Offset(left + widthPx * 0.16f, top + heightPx * roofTop),
                size = Size(widthPx * 0.68f, heightPx * roofHeight),
                cornerRadius = CornerRadius(8f, 8f),
            )
            // Rear glass
            drawRoundRect(
                color = Color(0xFF101C2C),
                topLeft = Offset(left + widthPx * 0.16f, top + heightPx * (roofTop + roofHeight - 0.04f)),
                size = Size(widthPx * 0.68f, heightPx * 0.12f),
                cornerRadius = CornerRadius(5f, 5f),
            )
        }
    }

    // Subtle headlights ahead
    drawRoundRect(Color(0xCCFFF2C2), Offset(left + widthPx * 0.12f, top + 2f), Size(widthPx * 0.18f, heightPx * 0.04f), CornerRadius(3f, 3f))
    drawRoundRect(Color(0xCCFFF2C2), Offset(left + widthPx * 0.70f, top + 2f), Size(widthPx * 0.18f, heightPx * 0.04f), CornerRadius(3f, 3f))

    // Taillights
    val tailGlow = Color(0xFFFF3651)
    drawRoundRect(tailGlow, Offset(left + widthPx * 0.10f, top + heightPx - heightPx * 0.055f), Size(widthPx * 0.22f, heightPx * 0.045f), CornerRadius(3f, 3f))
    drawRoundRect(tailGlow, Offset(left + widthPx * 0.68f, top + heightPx - heightPx * 0.055f), Size(widthPx * 0.22f, heightPx * 0.045f), CornerRadius(3f, 3f))

    // Lane-change amber turn signal blinker
    if (car.blinkerTimer > 0f && (timeSec * 8f).toInt() % 2 == 0) {
        val goingRight = car.targetLaneIndex > car.laneIndex
        val bx = if (goingRight) left + widthPx * 0.80f else left + widthPx * 0.04f
        drawCircle(
            color = Color(0xFFFFB020),
            radius = widthPx * 0.11f,
            center = Offset(bx + widthPx * 0.08f, top + heightPx * 0.94f),
        )
    }
}
