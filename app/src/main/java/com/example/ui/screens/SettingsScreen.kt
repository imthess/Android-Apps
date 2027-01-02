package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.alarm.AlarmScheduler
import com.example.data.AppSettingsEntity
import com.example.ui.components.BACKGROUND_ANIMATION_OPTIONS
import com.example.ui.components.HsvColorPicker
import com.example.ui.components.normalizeAnimationKey
import com.example.ui.theme.LocalSolsticeAccent
import com.example.ui.theme.LocalSolsticeOnAccent
import com.example.ui.theme.solsticeSwitchColors
import com.example.ui.theme.visibleAccentOutline

@Composable
fun SettingsScreen(
    settings: AppSettingsEntity,
    onUpdateSettings: (AppSettingsEntity) -> Unit,
    onRequestLocationTracking: (Boolean) -> Unit = { enabled ->
        onUpdateSettings(settings.copy(locationTrackingEnabled = enabled, locationPromptHandled = true))
    },
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    DisposableEffect(Unit) {
        onDispose { AlarmScheduler.stopPreview() }
    }
    val context = LocalContext.current
    val accent = LocalSolsticeAccent.current
    val onAccent = LocalSolsticeOnAccent.current

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onUpdateSettings(settings.copy(globalBgImageUri = uri.toString()))
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onUpdateSettings(
                settings.copy(
                    defaultSoundUri = uri.toString(),
                    defaultSoundName = "Custom Audio"
                )
            )
            AlarmScheduler.previewTone(context, "Custom Audio", uri.toString())
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "settings_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back")) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text("Settings", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
            }
        }

        // 1. Highlight / Primary Accent Color Picker (Swatches + Hue/Shade/Brightness + Hex)
        item(key = "accent_color") {
            SettingsCard(title = "Highlight Color", icon = Icons.Outlined.Palette) {
                HsvColorPicker(
                    selectedColorArgb = settings.accentColorArgb,
                    onColorSelected = { newArgb ->
                        onUpdateSettings(settings.copy(accentColorArgb = newArgb))
                    }
                )
            }
        }

        // 2. Global Background Color, Image & Animation
        item(key = "background") {
            SettingsCard(title = "Background", icon = Icons.Outlined.Image) {
                SettingsToggleRow("Custom Background Color", settings.useCustomBgColor) { enabled ->
                    onUpdateSettings(settings.copy(useCustomBgColor = enabled))
                }
                if (settings.useCustomBgColor) {
                    HsvColorPicker(
                        selectedColorArgb = settings.customBgColorArgb,
                        onColorSelected = { newArgb ->
                            onUpdateSettings(settings.copy(customBgColorArgb = newArgb, useCustomBgColor = true))
                        },
                        modifier = Modifier.testTag("bg_color_picker")
                    )
                }

                val safeGlobalBgUri = AlarmScheduler.parseSafeLocalMediaUri(context, settings.globalBgImageUri)
                if (safeGlobalBgUri != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    ) {
                        AsyncImage(
                            model = safeGlobalBgUri,
                            contentDescription = "App background",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        IconButton(
                            onClick = { onUpdateSettings(settings.copy(globalBgImageUri = "")) },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .background(Color(0x99000000), RoundedCornerShape(50))
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Clear", tint = Color.White)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Visibility", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${(settings.globalBgOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Slider(
                        value = settings.globalBgOpacity,
                        onValueChange = { onUpdateSettings(settings.copy(globalBgOpacity = it)) },
                        valueRange = 0.08f..0.90f,
                        colors = SliderDefaults.colors(
                            thumbColor = visibleAccentOutline(accent),
                            activeTrackColor = visibleAccentOutline(accent)
                        )
                    )
                }

                OutlinedButton(
                    onClick = {
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (settings.globalBgImageUri.isBlank()) "Choose Image" else "Change Image")
                }

                val normalizedGlobalAnim = normalizeAnimationKey(settings.globalBgAnimation)
                SettingsToggleRow("Background Animation", settings.globalBgAnimationEnabled) { enabled ->
                    val nextAnim = if (enabled && normalizedGlobalAnim == "none") {
                        "aurora"
                    } else {
                        normalizedGlobalAnim
                    }
                    onUpdateSettings(
                        settings.copy(
                            globalBgAnimationEnabled = enabled,
                            globalBgAnimation = nextAnim
                        )
                    )
                }
                if (settings.globalBgAnimationEnabled) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(BACKGROUND_ANIMATION_OPTIONS) { (key, label) ->
                            val selected = normalizedGlobalAnim == key
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateSettings(settings.copy(globalBgAnimation = key)) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = visibleAccentOutline(accent).copy(alpha = 0.25f),
                                    selectedLabelColor = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                }
            }
        }

        // 3. Default Audio & Vibration
        item(key = "audio") {
            SettingsCard(title = "Audio", icon = Icons.Outlined.MusicNote) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AlarmScheduler.AVAILABLE_SOUNDS) { sound ->
                        FilterChip(
                            selected = settings.defaultSoundName == sound && settings.defaultSoundUri.isBlank(),
                            onClick = {
                                onUpdateSettings(settings.copy(defaultSoundName = sound, defaultSoundUri = ""))
                                AlarmScheduler.previewTone(context, sound, "")
                            },
                            label = { Text(sound) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = visibleAccentOutline(accent).copy(alpha = 0.25f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                }
                OutlinedButton(
                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Outlined.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (settings.defaultSoundUri.isBlank()) "Custom Audio File"
                        else "Custom: Selected ✓"
                    )
                }
                SettingsToggleRow("Vibration", settings.vibrateDefault) {
                    onUpdateSettings(settings.copy(vibrateDefault = it))
                }
                SettingsToggleRow("Audio-Reactive Animation", settings.ringWaveformEnabled) {
                    onUpdateSettings(settings.copy(ringWaveformEnabled = it))
                }
            }
        }

        // 4. Location Tracking for Live Weather
        item(key = "location") {
            SettingsCard(title = "Location Weather", icon = null) {
                SettingsToggleRow("Track My Location", settings.locationTrackingEnabled) { enabled ->
                    onRequestLocationTracking(enabled)
                }
                if (settings.lastKnownCity.isNotBlank()) {
                    Text(
                        text = "Last: ${settings.lastKnownCity}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 5. Display Preferences
        item(key = "display") {
            SettingsCard(title = "Display", icon = null) {
                SettingsToggleRow("Dark Mode", settings.isDarkMode) {
                    onUpdateSettings(settings.copy(isDarkMode = it, useCustomBgColor = false))
                }
                SettingsToggleRow("24-Hour Clock", settings.use24Hour) {
                    onUpdateSettings(settings.copy(use24Hour = it))
                }
                SettingsToggleRow("Celsius (°C)", settings.useCelsius) {
                    onUpdateSettings(settings.copy(useCelsius = it))
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    content: @Composable () -> Unit
) {
    val accent = LocalSolsticeAccent.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = visibleAccentOutline(accent), modifier = Modifier.size(20.dp))
                }
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            }
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val accent = LocalSolsticeAccent.current
    val onAccent = LocalSolsticeOnAccent.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = solsticeSwitchColors()
        )
    }
}
