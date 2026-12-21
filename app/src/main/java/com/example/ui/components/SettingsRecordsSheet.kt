package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameMode
import com.example.data.PersistedProgress
import com.example.data.SteeringMode
import com.example.data.trackNameById
import com.example.ui.theme.ApexAmber
import com.example.ui.theme.ApexCoral
import com.example.ui.theme.AsphaltCard
import com.example.ui.theme.AsphaltOutline
import com.example.ui.theme.AsphaltSurface
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.TitaniumMuted
import com.example.ui.theme.TitaniumWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsRecordsSheet(
    progress: PersistedProgress,
    onDismiss: () -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSelectSteering: (SteeringMode) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AsphaltSurface,
        contentColor = TitaniumWhite,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.action_settings),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TitaniumWhite,
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_back),
                        tint = TitaniumMuted,
                    )
                }
            }

            // Toggles card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AsphaltCard,
                border = BorderStroke(1.dp, AsphaltOutline),
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    SettingSwitchRow(
                        icon = Icons.Rounded.VolumeUp,
                        title = stringResource(R.string.label_sound),
                        checked = progress.soundEnabled,
                        onCheckedChange = onToggleSound,
                        testTag = "sound_toggle_switch",
                    )
                    HorizontalDivider(color = AsphaltOutline.copy(alpha = 0.6f))
                    SettingSwitchRow(
                        icon = Icons.Rounded.Vibration,
                        title = stringResource(R.string.label_haptics),
                        checked = progress.hapticsEnabled,
                        onCheckedChange = onToggleHaptics,
                        testTag = "haptics_toggle_switch",
                    )
                }
            }

            // Steering mode
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.label_steering_mode),
                    style = MaterialTheme.typography.labelMedium,
                    color = TitaniumMuted,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SteeringChip(
                        label = stringResource(R.string.steering_touch_drag),
                        icon = Icons.Rounded.TouchApp,
                        selected = progress.steeringMode == SteeringMode.TOUCH_DRAG,
                        onClick = { onSelectSteering(SteeringMode.TOUCH_DRAG) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("steering_touch_chip"),
                    )
                    SteeringChip(
                        label = stringResource(R.string.steering_tilt),
                        icon = Icons.Rounded.PhoneAndroid,
                        selected = progress.steeringMode == SteeringMode.TILT,
                        onClick = { onSelectSteering(SteeringMode.TILT) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("steering_tilt_chip"),
                    )
                }
            }

            // Top Runs
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = ApexAmber,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.label_recent_records),
                        style = MaterialTheme.typography.titleMedium,
                        color = TitaniumWhite,
                    )
                }

                if (progress.records.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = AsphaltCard,
                        border = BorderStroke(1.dp, AsphaltOutline),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = TitaniumMuted,
                                modifier = Modifier.size(28.dp),
                            )
                            Text(
                                text = stringResource(R.string.empty_records),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TitaniumMuted,
                            )
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = AsphaltCard,
                        border = BorderStroke(1.dp, AsphaltOutline),
                    ) {
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            progress.records.take(5).forEachIndexed { idx, rec ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .background(
                                                    if (idx == 0) ApexAmber.copy(alpha = 0.22f)
                                                    else AsphaltOutline.copy(alpha = 0.4f),
                                                    RoundedCornerShape(8.dp),
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "${idx + 1}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (idx == 0) ApexAmber else TitaniumMuted,
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = trackNameById(rec.trackId),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TitaniumWhite,
                                            )
                                            val modeTag = if (rec.modeId == GameMode.TIME_ATTACK.id) "TIME" else "ENDLESS"
                                            Text(
                                                text = "$modeTag · ${rec.distanceMeters}m",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TitaniumMuted,
                                            )
                                        }
                                    }
                                    Text(
                                        text = "%,d".format(rec.score),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (idx == 0) ApexAmber else NitroCyan,
                                    )
                                }
                                if (idx < progress.records.take(5).lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        color = AsphaltOutline.copy(alpha = 0.45f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) NitroCyan else TitaniumMuted,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = TitaniumWhite,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = TitaniumWhite,
                checkedTrackColor = ApexCoral,
                uncheckedTrackColor = AsphaltOutline,
            ),
        )
    }
}

@Composable
private fun SteeringChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        },
        modifier = modifier.height(48.dp),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = AsphaltCard,
            labelColor = TitaniumMuted,
            iconColor = TitaniumMuted,
            selectedContainerColor = ApexCoral.copy(alpha = 0.22f),
            selectedLabelColor = TitaniumWhite,
            selectedLeadingIconColor = ApexCoral,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = AsphaltOutline,
            selectedBorderColor = ApexCoral,
        ),
    )
}
