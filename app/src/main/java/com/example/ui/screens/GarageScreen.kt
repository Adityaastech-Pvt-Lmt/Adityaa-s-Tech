package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CarCatalog
import com.example.data.CarSpec
import com.example.data.PersistedProgress
import com.example.data.carById
import com.example.ui.canvas.drawPlayerCar
import com.example.ui.theme.ApexAmber
import com.example.ui.theme.ApexCoral
import com.example.ui.theme.AsphaltCard
import com.example.ui.theme.AsphaltOutline
import com.example.ui.theme.AsphaltSurface
import com.example.ui.theme.CarbonAbyss
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.ShieldEmerald
import com.example.ui.theme.TitaniumMuted
import com.example.ui.theme.TitaniumWhite
import kotlin.math.sin

@Composable
fun GarageScreen(
    progress: PersistedProgress,
    feedbackMessage: String?,
    onBack: () -> Unit,
    onSelectOrUnlockCar: (CarSpec) -> Unit,
    onClearFeedback: () -> Unit,
) {
    BackHandler { onBack() }

    var previewCarId by remember(progress.selectedCarId) { mutableStateOf(progress.selectedCarId) }
    val previewCar = carById(previewCarId)
    val isUnlocked = previewCar.id in progress.unlockedCarIds
    val isSelected = previewCar.id == progress.selectedCarId

    val infinite = rememberInfiniteTransition(label = "garage_preview")
    val animTime by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 62.8318f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 10000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "garage_time",
    )

    val speedBar by animateFloatAsState(previewCar.topSpeedStat / 100f, tween(320), label = "speed_bar")
    val handlingBar by animateFloatAsState(previewCar.handlingStat / 100f, tween(320), label = "handling_bar")
    val nitroBar by animateFloatAsState(previewCar.nitroStat / 100f, tween(320), label = "nitro_bar")

    LaunchedEffect(previewCarId) {
        onClearFeedback()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0E1522), CarbonAbyss, Color(0xFF080C12)),
                )
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 580.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("garage_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = TitaniumWhite,
                        )
                    }
                    Text(
                        text = stringResource(R.string.label_garage_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TitaniumWhite,
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = AsphaltCard,
                    border = BorderStroke(1.dp, AsphaltOutline),
                    modifier = Modifier.padding(end = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.Stars, contentDescription = null, tint = ApexAmber, modifier = Modifier.size(18.dp))
                        Text(
                            text = "%,d".format(progress.coins),
                            style = MaterialTheme.typography.labelLarge,
                            color = TitaniumWhite,
                        )
                    }
                }
            }

            // Interactive Showroom Preview Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(
                    modifier = Modifier.fillMaxSize(),
                ) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.52f
                    val carH = (size.height * 0.56f).coerceAtMost(size.width * 0.85f).coerceIn(140f, 340f)
                    val carW = carH * 0.49f

                    // Showroom spotlight floor grid
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                previewCar.accentGlow.copy(alpha = 0.25f),
                                previewCar.primaryColor.copy(alpha = 0.08f),
                                Color.Transparent,
                            ),
                            center = Offset(cx, cy),
                            radius = carH * 0.95f,
                        ),
                        topLeft = Offset(cx - carH * 0.85f, cy - carH * 0.75f),
                        size = androidx.compose.ui.geometry.Size(carH * 1.7f, carH * 1.5f),
                    )

                    // Subtle rolling dyno lines beneath the car
                    val laneSpan = carW * 2.1f
                    drawLine(
                        color = AsphaltOutline.copy(alpha = 0.55f),
                        start = Offset(cx - laneSpan * 0.5f, 0f),
                        end = Offset(cx - laneSpan * 0.5f, size.height),
                        strokeWidth = 2f * density,
                    )
                    drawLine(
                        color = AsphaltOutline.copy(alpha = 0.55f),
                        start = Offset(cx + laneSpan * 0.5f, 0f),
                        end = Offset(cx + laneSpan * 0.5f, size.height),
                        strokeWidth = 2f * density,
                    )
                    val dashOffset = (animTime * 90f) % 64f
                    var dy = -64f + dashOffset
                    while (dy < size.height + 64f) {
                        drawLine(
                            color = previewCar.accentGlow.copy(alpha = 0.22f),
                            start = Offset(cx, dy),
                            end = Offset(cx, dy + 28f),
                            strokeWidth = 2.5f * density,
                        )
                        dy += 64f
                    }

                    val sway = sin(animTime * 1.1f) * 8f
                    drawPlayerCar(
                        car = previewCar,
                        center = Offset(cx, cy),
                        widthPx = carW,
                        heightPx = carH,
                        rotationDeg = sway,
                        nitroActive = previewCar.id == "phantom_x" || sin(animTime * 2f) > 0.4f,
                        hasShield = false,
                        flickerAlpha = 1f,
                        timeSec = animTime,
                        showHeadlightCones = true,
                    )
                }

                // Car title & class overlay top-left of stage
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 8.dp),
                ) {
                    Text(
                        text = previewCar.classLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = previewCar.accentGlow,
                    )
                    Text(
                        text = previewCar.name,
                        style = MaterialTheme.typography.headlineLarge,
                        color = TitaniumWhite,
                    )
                }
            }

            // Stats + Car Carousel + Action Button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        AsphaltSurface,
                        RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    )
                    .padding(top = 18.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Spec Bars
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CarStatBar(stringResource(R.string.label_speed_stat), speedBar, previewCar.topSpeedStat, ApexCoral)
                    CarStatBar(stringResource(R.string.label_handling_stat), handlingBar, previewCar.handlingStat, ShieldEmerald)
                    CarStatBar(stringResource(R.string.label_nitro_stat), nitroBar, previewCar.nitroStat, NitroCyan)
                }

                // Horizontal car cards
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(CarCatalog, key = { it.id }) { car ->
                        val unlocked = car.id in progress.unlockedCarIds
                        val focused = car.id == previewCar.id
                        val equipped = car.id == progress.selectedCarId
                        Surface(
                            modifier = Modifier
                                .width(126.dp)
                                .height(74.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { previewCarId = car.id }
                                .testTag("garage_car_${car.id}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (focused) car.primaryColor.copy(alpha = 0.20f) else AsphaltCard,
                            border = BorderStroke(
                                width = if (focused) 2.dp else 1.dp,
                                color = if (focused) car.primaryColor else AsphaltOutline,
                            ),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .background(car.primaryColor, CircleShape),
                                    )
                                    when {
                                        equipped -> Icon(Icons.Rounded.CheckCircle, null, tint = ShieldEmerald, modifier = Modifier.size(16.dp))
                                        !unlocked -> Icon(Icons.Rounded.Lock, null, tint = TitaniumMuted, modifier = Modifier.size(15.dp))
                                    }
                                }
                                Column {
                                    Text(
                                        text = car.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TitaniumWhite,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = if (unlocked) car.classLabel else "${car.costCoins} COINS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (unlocked) TitaniumMuted else ApexAmber,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                // Feedback message if unable to unlock
                if (feedbackMessage != null) {
                    Text(
                        text = feedbackMessage,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isUnlocked) ShieldEmerald else ApexAmber,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 20.dp),
                    )
                }

                // Equip / Unlock Button
                val canAfford = progress.coins >= previewCar.costCoins
                Button(
                    onClick = { onSelectOrUnlockCar(previewCar) },
                    enabled = !isSelected,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .height(54.dp)
                        .testTag("garage_action_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when {
                            isSelected -> AsphaltCard
                            isUnlocked -> ShieldEmerald
                            canAfford -> ApexAmber
                            else -> AsphaltCard
                        },
                        contentColor = when {
                            isSelected -> TitaniumMuted
                            isUnlocked || canAfford -> CarbonAbyss
                            else -> TitaniumMuted
                        },
                        disabledContainerColor = AsphaltCard,
                        disabledContentColor = ShieldEmerald,
                    ),
                ) {
                    Text(
                        text = when {
                            isSelected -> stringResource(R.string.action_equipped)
                            isUnlocked -> stringResource(R.string.action_equip)
                            else -> stringResource(R.string.action_unlock_format, previewCar.costCoins)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun CarStatBar(
    label: String,
    fraction: Float,
    value: Int,
    color: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TitaniumMuted,
            modifier = Modifier.width(78.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(AsphaltOutline.copy(alpha = 0.55f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.05f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color),
            )
        }
        Text(
            text = "$value",
            style = MaterialTheme.typography.labelMedium,
            color = TitaniumWhite,
            modifier = Modifier.width(28.dp),
        )
    }
}
