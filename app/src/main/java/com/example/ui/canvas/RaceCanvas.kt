package com.example.ui.canvas

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.game.PickupType
import com.example.game.RaceWorldState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun RaceCanvas(
    world: RaceWorldState,
    frameTick: Long,
    modifier: Modifier = Modifier,
) {
    val popupPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setShadowLayer(8f, 0f, 3f, android.graphics.Color.BLACK)
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        // Reading frameTick invalidates the Canvas each vsync frame cleanly
        @Suppress("UNUSED_VARIABLE")
        val tick = frameTick
        val w = size.width
        val h = size.height

        // Responsive road width (clean on phones, centered highway on tablets)
        val roadHalfW = (w * 0.42f).coerceAtMost(310f * density)
        val roadCenterBase = w * 0.5f

        val shakeX = if (world.shakeIntensity > 0.01f) {
            (Random.nextFloat() * 2f - 1f) * world.shakeIntensity * 14f * density
        } else 0f
        val shakeY = if (world.shakeIntensity > 0.01f) {
            (Random.nextFloat() * 2f - 1f) * world.shakeIntensity * 10f * density
        } else 0f

        fun roadCenterAt(yNorm: Float): Float {
            // Road bends more visibly near the top of the screen, straightens toward player
            val factor = (1f - yNorm).coerceIn(0f, 1.15f)
            return roadCenterBase + world.currentCurve * factor * factor * roadHalfW * 0.58f + shakeX
        }

        fun toScreenX(roadNormX: Float, yNorm: Float): Float =
            roadCenterAt(yNorm) + roadNormX * roadHalfW

        fun toScreenY(yNorm: Float): Float = yNorm * h + shakeY

        val track = world.track

        // 1. Outer shoulder gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(track.shoulderOuter, track.shoulderOuter.copy(alpha = 0.92f), track.shoulderOuter),
            ),
            size = size,
        )

        // Atmospheric horizon glow at top
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(track.fogTint, Color.Transparent),
                startY = 0f,
                endY = h * 0.28f,
            ),
            size = size,
        )

        // 2. Curved asphalt surface strips
        val segments = 18
        val segH = h / segments
        for (i in 0..segments) {
            val y0Norm = (i * segH) / h - 0.01f
            val y1Norm = ((i + 1) * segH) / h + 0.01f
            val cx0 = roadCenterAt(y0Norm)
            val cx1 = roadCenterAt(y1Norm)
            val y0 = toScreenY(y0Norm)
            val y1 = toScreenY(y1Norm)
            val shoulderExtra = roadHalfW * 0.14f

            // Inner gravel/concrete shoulder
            val shoulderPath = Path().apply {
                moveTo(cx0 - roadHalfW - shoulderExtra, y0)
                lineTo(cx0 + roadHalfW + shoulderExtra, y0)
                lineTo(cx1 + roadHalfW + shoulderExtra, y1)
                lineTo(cx1 - roadHalfW - shoulderExtra, y1)
                close()
            }
            drawPath(shoulderPath, color = track.shoulderInner)

            // Main paved road
            val roadPath = Path().apply {
                moveTo(cx0 - roadHalfW, y0)
                lineTo(cx0 + roadHalfW, y0)
                lineTo(cx1 + roadHalfW, y1)
                lineTo(cx1 - roadHalfW, y1)
                close()
            }
            val toneShift = if ((i + (world.roadScroll * 6f).toInt()) % 2 == 0) track.roadBase else track.roadCenterTint.copy(alpha = 0.94f)
            drawPath(roadPath, color = toneShift)

            // Subtle wet-highway vertical sheen for Tokyo
            if (track.hasRain) {
                val sheen = Path().apply {
                    moveTo(cx0 - roadHalfW * 0.45f, y0)
                    lineTo(cx0 + roadHalfW * 0.45f, y0)
                    lineTo(cx1 + roadHalfW * 0.45f, y1)
                    lineTo(cx1 - roadHalfW * 0.45f, y1)
                    close()
                }
                drawPath(sheen, color = track.accent.copy(alpha = 0.045f))
            }
        }

        // 3. Alternating rumble curbs & guardrails
        val curbSegments = 20
        val curbSpacing = 1.0f / curbSegments
        val curbScrollOffset = (world.roadScroll * 0.45f) % curbSpacing
        val curbWidth = roadHalfW * 0.085f
        for (i in -1..curbSegments) {
            val y0Norm = i * curbSpacing + curbScrollOffset
            val y1Norm = y0Norm + curbSpacing
            val phaseIdx = (i - (world.roadScroll * 0.45f / curbSpacing).toInt())
            val curbColor = if (phaseIdx % 2 == 0) track.rumbleA else track.rumbleB
            val y0 = toScreenY(y0Norm)
            val y1 = toScreenY(y1Norm)
            val cx0 = roadCenterAt(y0Norm)
            val cx1 = roadCenterAt(y1Norm)

            // Left curb
            val leftCurb = Path().apply {
                moveTo(cx0 - roadHalfW - curbWidth, y0)
                lineTo(cx0 - roadHalfW, y0)
                lineTo(cx1 - roadHalfW, y1)
                lineTo(cx1 - roadHalfW - curbWidth, y1)
                close()
            }
            drawPath(leftCurb, color = curbColor)

            // Right curb
            val rightCurb = Path().apply {
                moveTo(cx0 + roadHalfW, y0)
                lineTo(cx0 + roadHalfW + curbWidth, y0)
                lineTo(cx1 + roadHalfW + curbWidth, y1)
                lineTo(cx1 + roadHalfW, y1)
                close()
            }
            drawPath(rightCurb, color = curbColor)

            // Guardrail lines
            drawLine(
                color = track.guardrail.copy(alpha = 0.72f),
                start = Offset(cx0 - roadHalfW - curbWidth * 1.65f, y0),
                end = Offset(cx1 - roadHalfW - curbWidth * 1.65f, y1),
                strokeWidth = 3f * density,
            )
            drawLine(
                color = track.guardrail.copy(alpha = 0.72f),
                start = Offset(cx0 + roadHalfW + curbWidth * 1.65f, y0),
                end = Offset(cx1 + roadHalfW + curbWidth * 1.65f, y1),
                strokeWidth = 3f * density,
            )
        }

        // 4. Lane edge lines & dashed dividers (4 lanes -> 3 inner dividers at -0.5, 0.0, +0.5)
        for (edge in listOf(-0.97f, 0.97f)) {
            val edgePath = Path().apply {
                moveTo(toScreenX(edge, 0f), 0f)
                for (s in 1..10) {
                    val yn = s / 10f
                    lineTo(toScreenX(edge, yn), toScreenY(yn))
                }
            }
            drawPath(edgePath, color = track.edgeLine.copy(alpha = 0.72f), style = Stroke(width = 3.2f * density))
        }

        val dashSpacing = 0.14f
        val dashLen = 0.068f
        val dashScroll = (world.roadScroll * 0.45f) % dashSpacing
        for (divider in listOf(-0.5f, 0f, 0.5f)) {
            val isCenter = divider == 0f
            val strokeW = if (isCenter) 3.8f * density else 2.6f * density
            val alpha = if (isCenter) 0.92f else 0.58f
            var yNorm = -dashSpacing + dashScroll
            while (yNorm < 1.15f) {
                val yEnd = yNorm + dashLen
                drawLine(
                    color = track.laneDash.copy(alpha = alpha),
                    start = Offset(toScreenX(divider, yNorm), toScreenY(yNorm)),
                    end = Offset(toScreenX(divider, yEnd), toScreenY(yEnd)),
                    strokeWidth = strokeW,
                )
                yNorm += dashSpacing
            }
        }

        // 5. Skid marks
        for (sm in world.skidMarks) {
            drawLine(
                color = Color.Black.copy(alpha = sm.alpha.coerceIn(0f, 0.5f)),
                start = Offset(toScreenX(sm.x1, sm.y1), toScreenY(sm.y1)),
                end = Offset(toScreenX(sm.x2, sm.y2), toScreenY(sm.y2)),
                strokeWidth = 5f * density,
            )
        }

        // 6. Boost Pads
        for (pad in world.boostPads) {
            val px = toScreenX(pad.x, pad.y)
            val py = toScreenY(pad.y)
            val padW = roadHalfW * 0.34f
            val padH = h * 0.072f
            drawRoundRect(
                color = Color(0x2800E5FF),
                topLeft = Offset(px - padW * 0.5f, py - padH * 0.5f),
                size = Size(padW, padH),
                cornerRadius = CornerRadius(10f, 10f),
            )
            // Animated glowing chevrons
            for (c in 0..2) {
                val anim = ((world.roadTime * 3.5f + c * 0.33f) % 1f)
                val cy = py + padH * 0.35f - anim * padH * 0.72f
                val chev = Path().apply {
                    moveTo(px - padW * 0.34f, cy + padH * 0.14f)
                    lineTo(px, cy - padH * 0.08f)
                    lineTo(px + padW * 0.34f, cy + padH * 0.14f)
                }
                drawPath(
                    chev,
                    color = Color(0xFF00E5FF).copy(alpha = (1f - anim) * 0.92f),
                    style = Stroke(width = 4f * density),
                )
            }
        }

        // 7. Pickups (Coins, Nitro, Shield)
        for (p in world.pickups) {
            val px = toScreenX(p.x, p.y)
            val py = toScreenY(p.y)
            val baseR = roadHalfW * 0.082f
            val bob = sin(p.spinPhase) * 3f * density
            when (p.type) {
                PickupType.COIN -> {
                    val spinW = (abs(cos(p.spinPhase)) * 0.65f + 0.35f) * baseR
                    drawOval(
                        color = Color(0x44FFB020),
                        topLeft = Offset(px - baseR * 1.4f, py - baseR * 1.4f + bob),
                        size = Size(baseR * 2.8f, baseR * 2.8f),
                    )
                    drawOval(
                        color = Color(0xFFFFB81C),
                        topLeft = Offset(px - spinW, py - baseR + bob),
                        size = Size(spinW * 2f, baseR * 2f),
                    )
                    drawOval(
                        color = Color(0xFFFFEC99),
                        topLeft = Offset(px - spinW * 0.52f, py - baseR * 0.55f + bob),
                        size = Size(spinW * 1.04f, baseR * 1.1f),
                    )
                }
                PickupType.NITRO -> {
                    drawCircle(Color(0x3800E5FF), baseR * 1.85f, Offset(px, py + bob))
                    drawRoundRect(
                        color = Color(0xFF00E5FF),
                        topLeft = Offset(px - baseR * 0.65f, py - baseR * 0.95f + bob),
                        size = Size(baseR * 1.3f, baseR * 1.9f),
                        cornerRadius = CornerRadius(8f, 8f),
                    )
                    drawRect(
                        color = Color.White.copy(alpha = 0.85f),
                        topLeft = Offset(px - baseR * 0.35f, py - baseR * 0.35f + bob),
                        size = Size(baseR * 0.7f, baseR * 0.7f),
                    )
                }
                PickupType.SHIELD -> {
                    drawCircle(Color(0x382EE59D), baseR * 1.9f, Offset(px, py + bob))
                    val shieldPath = Path().apply {
                        moveTo(px, py - baseR * 1.05f + bob)
                        lineTo(px + baseR * 0.92f, py - baseR * 0.45f + bob)
                        lineTo(px + baseR * 0.68f, py + baseR * 0.62f + bob)
                        lineTo(px, py + baseR * 1.08f + bob)
                        lineTo(px - baseR * 0.68f, py + baseR * 0.62f + bob)
                        lineTo(px - baseR * 0.92f, py - baseR * 0.45f + bob)
                        close()
                    }
                    drawPath(shieldPath, color = Color(0xFF2EE59D))
                    drawPath(shieldPath, color = Color.White, style = Stroke(width = 2.4f * density))
                }
            }
        }

        // 8. Road Hazards (Construction Cones)
        for (hz in world.hazards) {
            if (hz.hit) continue
            val hx = toScreenX(hz.x, hz.y)
            val hy = toScreenY(hz.y)
            val r = roadHalfW * 0.085f
            drawCircle(Color(0x66000000), r * 1.15f, Offset(hx, hy + 4f))
            drawRoundRect(
                color = Color(0xFFFF6D1F),
                topLeft = Offset(hx - r, hy - r),
                size = Size(r * 2f, r * 2f),
                cornerRadius = CornerRadius(6f, 6f),
            )
            drawCircle(Color(0xFFF8FAFC), r * 0.56f, Offset(hx, hy))
            drawCircle(Color(0xFFFF4D2D), r * 0.25f, Offset(hx, hy))
        }

        // 9. Traffic Cars
        for (tc in world.traffic) {
            val tx = toScreenX(tc.x, tc.y)
            val ty = toScreenY(tc.y)
            val carW = tc.halfWidthNorm * 2f * roadHalfW
            val carH = tc.halfHeightNorm * 2f * h
            drawTrafficCar(tc, Offset(tx, ty), carW, carH, world.roadTime)
        }

        // 10. Particles (exhaust, sparks, bursts)
        for (p in world.particles) {
            val ratio = (p.life / p.maxLife).coerceIn(0f, 1f)
            val px = toScreenX(p.x, p.y)
            val py = toScreenY(p.y)
            drawCircle(
                color = p.color.copy(alpha = ratio * if (p.additiveGlow) 0.92f else 0.72f),
                radius = p.sizePx * density * (0.4f + ratio * 0.6f) * 0.45f,
                center = Offset(px, py),
            )
        }

        // 11. Player Car
        val playerScreenX = toScreenX(world.playerX, world.playerY)
        val playerScreenY = toScreenY(world.playerY)
        val playerCarW = roadHalfW * 0.24f
        val playerCarH = (playerCarW * 2.04f).coerceAtMost(h * 0.145f)
        val flickerAlpha = if (world.invulnerableTimer > 0f) {
            if ((world.roadTime * 18f).toInt() % 2 == 0) 0.42f else 0.96f
        } else 1f
        drawPlayerCar(
            car = world.car,
            center = Offset(playerScreenX, playerScreenY),
            widthPx = playerCarW,
            heightPx = playerCarH,
            rotationDeg = world.playerSteerAngle * 14f,
            nitroActive = world.nitroActive || world.boostPadTimer > 0f,
            hasShield = world.hasShield,
            flickerAlpha = flickerAlpha,
            timeSec = world.roadTime,
            showHeadlightCones = true,
        )

        // 12. Roadside Scenery Props (Trees, Palms, Streetlamps)
        for (prop in world.scenery) {
            val cx = roadCenterAt(prop.y)
            val py = toScreenY(prop.y)
            val px = cx + prop.side * (roadHalfW * (1.26f + prop.offsetExtra))
            if (prop.kind == 1) {
                // Streetlamp pole & warm/cyan light pool
                val lightColor = track.lampColor
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(lightColor.copy(alpha = 0.26f), Color.Transparent),
                        center = Offset(px - prop.side * roadHalfW * 0.14f, py),
                        radius = roadHalfW * 0.48f,
                    ),
                    radius = roadHalfW * 0.48f,
                    center = Offset(px - prop.side * roadHalfW * 0.14f, py),
                )
                drawLine(
                    color = Color(0xFF6B7788),
                    start = Offset(px, py),
                    end = Offset(px - prop.side * roadHalfW * 0.12f, py),
                    strokeWidth = 3f * density,
                )
                drawCircle(lightColor, 4.5f * density, Offset(px - prop.side * roadHalfW * 0.12f, py))
            } else {
                // Stylized top-down tree canopy
                val r = roadHalfW * 0.13f * prop.scale
                drawCircle(Color(0x55000000), r, Offset(px + 5f, py + 7f))
                drawCircle(track.treeTint, r, Offset(px, py))
                drawCircle(track.treeTint.copy(alpha = 0.72f).let { Color(
                    (it.red + 0.08f).coerceAtMost(1f),
                    (it.green + 0.11f).coerceAtMost(1f),
                    (it.blue + 0.06f).coerceAtMost(1f),
                    1f,
                ) }, r * 0.62f, Offset(px - r * 0.18f, py - r * 0.18f))
            }
        }

        // 13. Overhead Highway Gantries (Alpine & Tokyo)
        if (track.hasGantries) {
            val gantryY = (world.gantryScroll % 1.35f) - 0.15f
            if (gantryY in -0.05f..1.05f) {
                val cx = roadCenterAt(gantryY)
                val gy = toScreenY(gantryY)
                drawRect(
                    color = Color(0xAA0C131F),
                    topLeft = Offset(cx - roadHalfW * 1.24f, gy - 12f * density),
                    size = Size(roadHalfW * 2.48f, 16f * density),
                )
                drawLine(
                    color = track.accent.copy(alpha = 0.72f),
                    start = Offset(cx - roadHalfW * 1.15f, gy - 4f * density),
                    end = Offset(cx + roadHalfW * 1.15f, gy - 4f * density),
                    strokeWidth = 2.4f * density,
                )
            }
        }

        // 14. Rain streaks (Tokyo) & High-Speed Edge Lines
        if (track.hasRain) {
            for (drop in world.rainDrops) {
                val rx = drop.x * w
                val ry = drop.y * h
                drawLine(
                    color = Color(0x44A8F0FF),
                    start = Offset(rx, ry),
                    end = Offset(rx + world.currentCurve * 8f * density, ry + drop.length * h),
                    strokeWidth = 1.6f * density,
                )
            }
        }

        if (world.nitroActive || world.boostPadTimer > 0f || world.speed > 1.05f) {
            val lineIntensity = when {
                world.nitroActive || world.boostPadTimer > 0f -> 0.55f
                else -> ((world.speed - 1.05f) / 0.45f).coerceIn(0f, 0.32f)
            }
            val lineColor = if (world.nitroActive || world.boostPadTimer > 0f) Color(0xFF00E5FF) else Color.White
            for (i in 0..10) {
                val phase = (world.speedLinePhase * 0.25f + i * 0.13f) % 1f
                val side = if (i % 2 == 0) 0.04f + (i % 3) * 0.04f else 0.96f - (i % 3) * 0.04f
                val sy = phase * h
                val len = (40f + i % 4 * 25f) * density
                drawLine(
                    color = lineColor.copy(alpha = lineIntensity * (1f - abs(phase - 0.5f) * 1.6f).coerceIn(0f, 1f)),
                    start = Offset(side * w, sy),
                    end = Offset(side * w, sy + len),
                    strokeWidth = 2.2f * density,
                )
            }
        }

        // 15. Floating Popups (Near Miss, Checkpoint, Nitro +)
        for (pop in world.popups) {
            val ratio = (pop.life / pop.maxLife).coerceIn(0f, 1f)
            val px = toScreenX(pop.x, pop.y)
            val py = toScreenY(pop.y)
            popupPaint.textSize = 15f * density * pop.scale
            popupPaint.color = pop.color.copy(alpha = ratio).toArgb()
            drawContext.canvas.nativeCanvas.drawText(pop.text, px, py, popupPaint)
        }

        // 16. Impact / Checkpoint Screen Flash Overlay
        if (world.flashAlpha > 0.01f) {
            drawRect(
                color = world.flashColor.copy(alpha = world.flashAlpha),
                size = size,
            )
        }
    }
}
