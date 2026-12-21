package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameMode
import com.example.data.PersistedProgress
import com.example.data.TrackCatalog
import com.example.data.TrackId
import com.example.data.carById
import com.example.ui.theme.ApexAmber
import com.example.ui.theme.ApexCoral
import com.example.ui.theme.AsphaltCard
import com.example.ui.theme.AsphaltOutline
import com.example.ui.theme.CarbonAbyss
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.TitaniumMuted
import com.example.ui.theme.TitaniumWhite

@Composable
fun HomeScreen(
    progress: PersistedProgress,
    onPlay: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleSound: () -> Unit,
    onSelectTrack: (TrackId) -> Unit,
    onSelectMode: (GameMode) -> Unit,
) {
    val infinite = rememberInfiniteTransition(label = "home_ambient")
    val streakPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "streak_phase",
    )

    val activeCar = carById(progress.selectedCarId)
    val bestForMode = if (progress.selectedMode == GameMode.ENDLESS) {
        progress.bestScore
    } else {
        progress.bestTimeAttackScore
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CarbonAbyss),
    ) {
        // Full-bleed atmospheric racing hero photograph
        Image(
            painter = painterResource(id = R.drawable.img_hero_race),
            contentDescription = stringResource(R.string.cd_hero_background),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Moody vignette scrim for razor-sharp text legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0xCC090D14),
                        0.28f to Color(0x44090D14),
                        0.55f to Color(0x88090D14),
                        0.76f to Color(0xEE090D14),
                        1.0f to Color(0xFF090D14),
                    )
                ),
        )

        // Ambient diagonal speed lines over hero
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            for (i in 0..7) {
                val p = (streakPhase + i * 0.14f) % 1f
                val y = h * (0.08f + i * 0.085f)
                val x = w * (1.15f - p * 1.45f)
                val len = (50f + (i % 3) * 40f) * density
                drawLine(
                    color = (if (i % 2 == 0) ApexCoral else NitroCyan).copy(alpha = 0.22f * (1f - kotlin.math.abs(p - 0.5f) * 1.8f).coerceAtLeast(0f)),
                    start = Offset(x, y),
                    end = Offset(x + len, y - len * 0.18f),
                    strokeWidth = 2f * density,
                )
            }
        }

        // Foreground UI
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: Best, Coins, Sound toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatPill(
                        icon = Icons.Rounded.EmojiEvents,
                        iconTint = ApexAmber,
                        value = "%,d".format(bestForMode),
                        modifier = Modifier.testTag("home_best_pill"),
                    )
                    StatPill(
                        icon = Icons.Rounded.Stars,
                        iconTint = ApexAmber,
                        value = "%,d".format(progress.coins),
                        modifier = Modifier.testTag("home_coins_pill"),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = AsphaltCard.copy(alpha = 0.80f),
                        border = BorderStroke(1.dp, AsphaltOutline),
                    ) {
                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier.testTag("home_sound_button"),
                        ) {
                            Icon(
                                imageVector = if (progress.soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                contentDescription = stringResource(R.string.action_mute),
                                tint = if (progress.soundEnabled) TitaniumWhite else TitaniumMuted,
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = AsphaltCard.copy(alpha = 0.80f),
                        border = BorderStroke(1.dp, AsphaltOutline),
                    ) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("home_settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.action_settings),
                                tint = TitaniumWhite,
                            )
                        }
                    }
                }
            }

            // Hero Title Lockup
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = ApexCoral.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, ApexCoral.copy(alpha = 0.65f)),
                ) {
                    Text(
                        text = stringResource(R.string.subtitle_home),
                        style = MaterialTheme.typography.labelSmall,
                        color = ApexCoral,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = stringResource(R.string.title_apex),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 52.sp,
                            fontStyle = FontStyle.Italic,
                            letterSpacing = 2.sp,
                        ),
                        color = TitaniumWhite,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.title_drift),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 52.sp,
                            fontStyle = FontStyle.Italic,
                            letterSpacing = 2.sp,
                        ),
                        color = ApexCoral,
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Bottom Control Panel
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Mode Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(AsphaltCard.copy(alpha = 0.85f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    GameMode.entries.forEach { mode ->
                        val selected = progress.selectedMode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectMode(mode) }
                                .testTag("mode_chip_${mode.id}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) ApexCoral else Color.Transparent,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (mode == GameMode.ENDLESS) stringResource(R.string.mode_endless)
                                    else stringResource(R.string.mode_time_attack),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) TitaniumWhite else TitaniumMuted,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                // Track Selector Chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.label_select_track),
                        style = MaterialTheme.typography.labelSmall,
                        color = TitaniumMuted,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TrackCatalog.forEach { track ->
                            val selected = progress.selectedTrackId == track.trackId
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectTrack(track.trackId) }
                                    .testTag("track_chip_${track.trackId.id}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) track.accent.copy(alpha = 0.20f) else AsphaltCard.copy(alpha = 0.82f),
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) track.accent else AsphaltOutline,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(track.accent, CircleShape),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = track.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) TitaniumWhite else TitaniumMuted,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                // Primary RACE NOW CTA
                Button(
                    onClick = onPlay,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .testTag("play_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ApexCoral,
                        contentColor = TitaniumWhite,
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_play),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 22.sp,
                            letterSpacing = 1.6.sp,
                        ),
                    )
                }

                // Secondary Row: GARAGE (shows active car color dot & name) + RECORDS
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onOpenGarage,
                        modifier = Modifier
                            .weight(1.2f)
                            .height(52.dp)
                            .testTag("garage_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AsphaltOutline),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = AsphaltCard.copy(alpha = 0.85f),
                            contentColor = TitaniumWhite,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DirectionsCar,
                            contentDescription = null,
                            tint = activeCar.primaryColor,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = activeCar.name,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .weight(0.8f)
                            .height(52.dp)
                            .testTag("records_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AsphaltOutline),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = AsphaltCard.copy(alpha = 0.85f),
                            contentColor = TitaniumWhite,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = ApexAmber,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_records),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.height(44.dp),
        shape = CircleShape,
        color = AsphaltCard.copy(alpha = 0.82f),
        border = BorderStroke(1.dp, AsphaltOutline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = TitaniumWhite,
            )
        }
    }
}
