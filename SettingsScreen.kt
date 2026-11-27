package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameSettings
import com.example.ui.components.CosmicBackground
import com.example.ui.theme.NovaCardSurface
import com.example.ui.theme.NovaCoral
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaGold
import com.example.ui.theme.NovaPink
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    settings: GameSettings,
    onSetSoundEnabled: (Boolean) -> Unit,
    onSetMusicEnabled: (Boolean) -> Unit,
    onSetSoundVolume: (Float) -> Unit,
    onSetMusicVolume: (Float) -> Unit,
    onSetHapticsEnabled: (Boolean) -> Unit,
    onResetProgress: () -> Unit,
    onBack: () -> Unit
) {
    var showResetConfirm by remember { mutableStateOf(false) }
    var showCombosGuide by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        CosmicBackground(scrimAlpha = 0.52f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Audio & Haptics Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                shape = RoundedCornerShape(24.dp),
                color = NovaCardSurface.copy(alpha = 0.92f),
                border = BorderStroke(1.5.dp, OutlineSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    SettingSwitchRow(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        title = stringResource(R.string.sound_effects_label),
                        checked = settings.soundEnabled,
                        onCheckedChange = onSetSoundEnabled,
                        tag = "sound_switch"
                    )
                    if (settings.soundEnabled) {
                        Slider(
                            value = settings.soundVolume,
                            onValueChange = onSetSoundVolume,
                            colors = SliderDefaults.colors(
                                thumbColor = NovaPink,
                                activeTrackColor = NovaPink
                            )
                        )
                    }

                    SettingSwitchRow(
                        icon = Icons.Rounded.MusicNote,
                        title = stringResource(R.string.music_label),
                        checked = settings.musicEnabled,
                        onCheckedChange = onSetMusicEnabled,
                        tag = "music_switch"
                    )
                    if (settings.musicEnabled) {
                        Slider(
                            value = settings.musicVolume,
                            onValueChange = onSetMusicVolume,
                            colors = SliderDefaults.colors(
                                thumbColor = NovaCyan,
                                activeTrackColor = NovaCyan
                            )
                        )
                    }

                    SettingSwitchRow(
                        icon = Icons.Rounded.Vibration,
                        title = stringResource(R.string.haptics_label),
                        checked = settings.hapticsEnabled,
                        onCheckedChange = onSetHapticsEnabled,
                        tag = "haptics_switch"
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // How to Play & Combos Guide Button
            OutlinedButton(
                onClick = { showCombosGuide = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .height(54.dp),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.5.dp, NovaGold),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = NovaCardSurface.copy(alpha = 0.85f),
                    contentColor = NovaGold
                )
            ) {
                Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.combos_guide_title),
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Reset Progress Button
            OutlinedButton(
                onClick = { showResetConfirm = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .height(54.dp)
                    .testTag("reset_progress_button"),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.5.dp, NovaCoral),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = NovaCoral.copy(alpha = 0.14f),
                    contentColor = NovaCoral
                )
            ) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.reset_progress_button),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        if (showCombosGuide) {
            CombosGuideDialog(onDismiss = { showCombosGuide = false })
        }

        if (showResetConfirm) {
            AlertDialog(
                onDismissRequest = { showResetConfirm = false },
                containerColor = NovaCardSurface,
                title = {
                    Text(
                        text = stringResource(R.string.reset_progress_confirm_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = NovaCoral
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.reset_progress_confirm_body),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onResetProgress()
                            showResetConfirm = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NovaCoral)
                    ) {
                        Text(stringResource(R.string.confirm_reset))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showResetConfirm = false }) {
                        Text(stringResource(R.string.cancel), color = TextPrimary)
                    }
                }
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NovaCyan
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = TextPrimary,
                checkedTrackColor = NovaPink
            )
        )
    }
}
