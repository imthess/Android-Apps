package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.contrastingOnColor
import java.util.Locale

val AccentPresetSwatches: List<Long> = listOf(
    0xFFFBBF24, // Solar Amber
    0xFFEF4444, // Crimson Red
    0xFF3B82F6, // Electric Blue
    0xFF38BDF8, // Sky Cyan
    0xFF34D399, // Emerald
    0xFFA855F7, // Violet
    0xFFEC4899, // Magenta
    0xFFF97316, // Tangerine
    0xFF000000, // Pure Black
    0xFFF8FAFC  // Crisp White
)

@Composable
fun HsvColorPicker(
    selectedColorArgb: Long,
    onColorSelected: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val initialHsv = remember(selectedColorArgb) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(selectedColorArgb.toInt(), hsv)
        hsv
    }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1]) }
    var value by remember { mutableFloatStateOf(initialHsv[2]) }
    var hexText by remember { mutableStateOf(formatHex(selectedColorArgb)) }

    // Keep synced when caller clicks a preset swatch
    LaunchedEffect(selectedColorArgb) {
        val formatted = formatHex(selectedColorArgb)
        if (!hexText.equals(formatted, ignoreCase = true)) {
            hexText = formatted
            val hsv = FloatArray(3)
            android.graphics.Color.colorToHSV(selectedColorArgb.toInt(), hsv)
            hue = hsv[0]
            saturation = hsv[1]
            value = hsv[2]
        }
    }

    fun emitFromHsv(h: Float, s: Float, v: Float) {
        val argb = android.graphics.Color.HSVToColor(floatArrayOf(h, s, v)).toLong() and 0xFFFFFFFFL
        hexText = formatHex(argb)
        onColorSelected(argb)
    }

    val currentColor = Color(selectedColorArgb)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Quick swatches
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(AccentPresetSwatches) { swatch ->
                val isSelected = (swatch and 0xFFFFFFL) == (selectedColorArgb and 0xFFFFFFL)
                val swColor = Color(swatch)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(swColor)
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        )
                        .clickable { onColorSelected(swatch) }
                        .testTag("accent_swatch_${formatHex(swatch)}")
                ) {
                    if (isSelected) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = "Selected color",
                            tint = contrastingOnColor(swColor),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Hue rainbow slider
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Hue", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${hue.toInt()}°", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
            }
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Red, Color.Yellow, Color.Green,
                                    Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                                )
                            )
                        )
                )
                Slider(
                    value = hue,
                    onValueChange = {
                        hue = it
                        emitFromHsv(hue, saturation, value)
                    },
                    valueRange = 0f..360f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, 1f))),
                        activeTrackColor = Color.Transparent,
                        inactiveTrackColor = Color.Transparent
                    ),
                    modifier = Modifier.testTag("color_hue_slider")
                )
            }
        }

        // Saturation slider
        val satStart = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 0f, value.coerceAtLeast(0.15f))))
        val satEnd = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, value.coerceAtLeast(0.15f))))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Shade", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${(saturation * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
            }
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(satStart, satEnd)))
                )
                Slider(
                    value = saturation,
                    onValueChange = {
                        saturation = it
                        emitFromHsv(hue, saturation, value)
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = currentColor,
                        activeTrackColor = Color.Transparent,
                        inactiveTrackColor = Color.Transparent
                    )
                )
            }
        }

        // Brightness / Value slider (goes all the way to pure #000000 black!)
        val valEnd = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, 1f)))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Brightness", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
            }
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(Color.Black, valEnd)))
                )
                Slider(
                    value = value,
                    onValueChange = {
                        value = it
                        emitFromHsv(hue, saturation, value)
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = currentColor,
                        activeTrackColor = Color.Transparent,
                        inactiveTrackColor = Color.Transparent
                    )
                )
            }
        }

        // Hex input + Live Preview
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(currentColor)
                    .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            )
            Spacer(Modifier.width(12.dp))
            OutlinedTextField(
                value = hexText,
                onValueChange = { raw ->
                    val cleaned = raw.uppercase(Locale.US).filter { it in "0123456789ABCDEF#" }.take(7)
                    hexText = cleaned
                    val bare = cleaned.removePrefix("#")
                    if (bare.length == 6) {
                        runCatching {
                            val parsed = android.graphics.Color.parseColor("#$bare")
                            val argbLong = parsed.toLong() and 0xFFFFFFFFL
                            val hsv = FloatArray(3)
                            android.graphics.Color.colorToHSV(parsed, hsv)
                            hue = hsv[0]
                            saturation = hsv[1]
                            value = hsv[2]
                            onColorSelected(argbLong)
                        }
                    }
                },
                label = { Text("HEX") },
                singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("accent_hex_input")
            )
        }
    }
}

fun formatHex(argb: Long): String {
    val rgb = (argb.toInt()) and 0xFFFFFF
    return String.format(Locale.US, "#%06X", rgb)
}
