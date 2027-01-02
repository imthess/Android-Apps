package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

val LocalSolsticeAccent = staticCompositionLocalOf { SolarAmber }
val LocalSolsticeOnAccent = staticCompositionLocalOf { ObsidianNight }
val LocalSolsticeIsDark = staticCompositionLocalOf { true }

fun contrastingOnColor(bg: Color): Color {
    val lum = bg.luminance()
    return if (lum > 0.42f) Color(0xFF060A14) else Color(0xFFF8FAFC)
}

/** Ensures ultra-dark accents stay visible on dark surfaces and ultra-light accents stay visible on light surfaces */
@Composable
fun visibleAccentOutline(accent: Color): Color {
    val isDark = LocalSolsticeIsDark.current
    val lum = accent.luminance()
    return when {
        isDark && lum < 0.08f -> Color(0xFF64748B)
        !isDark && lum > 0.72f -> Color(0xFF334155)
        else -> accent
    }
}

/** High-contrast Material 3 switch colors so OFF switches always have a visible thumb and border */
@Composable
fun solsticeSwitchColors(): SwitchColors {
    val accent = LocalSolsticeAccent.current
    val onAccent = LocalSolsticeOnAccent.current
    val visAccent = visibleAccentOutline(accent)
    val isDark = LocalSolsticeIsDark.current
    return SwitchDefaults.colors(
        checkedThumbColor = onAccent,
        checkedTrackColor = visAccent,
        checkedBorderColor = visAccent,
        uncheckedThumbColor = if (isDark) FrostWhite.copy(alpha = 0.88f) else DaylightSlate,
        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        uncheckedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    )
}

val SolsticeShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun SolsticeClockTheme(
    accentColor: Color = SolarAmber,
    isDarkMode: Boolean = true,
    customBackgroundColor: Color? = null,
    content: @Composable () -> Unit
) {
    val onAccent = contrastingOnColor(accentColor)
    val accentLum = accentColor.luminance()
    val effectiveIsDark = customBackgroundColor?.let { it.luminance() < 0.45f } ?: isDarkMode

    val colorScheme = if (effectiveIsDark) {
        val bg = customBackgroundColor ?: ObsidianNight
        val surf = if (customBackgroundColor != null) lerp(bg, Color.White, 0.055f) else MidnightSurface
        val elev = if (customBackgroundColor != null) lerp(bg, Color.White, 0.095f) else MidnightElevated
        val high = if (customBackgroundColor != null) lerp(bg, Color.White, 0.145f) else MidnightHigh
        val outl = if (customBackgroundColor != null) lerp(bg, Color.White, 0.24f) else MidnightOutline
        val outlSoft = if (customBackgroundColor != null) lerp(bg, Color.White, 0.16f) else MidnightOutlineSoft
        val onSurfVar = if (customBackgroundColor != null) lerp(FrostWhite, bg, 0.30f) else MistSlate
        darkColorScheme(
            primary = accentColor,
            onPrimary = onAccent,
            primaryContainer = accentColor.copy(alpha = 0.22f),
            onPrimaryContainer = if (accentLum < 0.12f) FrostWhite else accentColor,
            secondary = CelestialCyan,
            onSecondary = ObsidianNight,
            secondaryContainer = CelestialCyanDark,
            onSecondaryContainer = FrostWhite,
            tertiary = AuroraEmerald,
            onTertiary = ObsidianNight,
            error = CoralPulse,
            onError = ObsidianNight,
            background = bg,
            onBackground = FrostWhite,
            surface = surf,
            onSurface = FrostWhite,
            surfaceVariant = elev,
            onSurfaceVariant = onSurfVar,
            surfaceContainerLowest = bg,
            surfaceContainerLow = surf,
            surfaceContainer = elev,
            surfaceContainerHigh = high,
            surfaceContainerHighest = high,
            outline = if (customBackgroundColor != null) lerp(bg, Color.White, 0.36f) else Color(0xFF52668A),
            outlineVariant = outlSoft
        )
    } else {
        val bg = customBackgroundColor ?: DaylightCanvas
        val surf = if (customBackgroundColor != null) lerp(bg, Color.White, 0.45f) else DaylightSurface
        val elev = if (customBackgroundColor != null) lerp(bg, Color.White, 0.38f) else DaylightElevated
        val high = if (customBackgroundColor != null) lerp(bg, Color.Black, 0.06f) else DaylightHigh
        val outl = if (customBackgroundColor != null) lerp(bg, Color.Black, 0.22f) else DaylightOutline
        val outlSoft = if (customBackgroundColor != null) lerp(bg, Color.Black, 0.12f) else DaylightOutlineSoft
        val onSurfVar = if (customBackgroundColor != null) lerp(DaylightInk, bg, 0.34f) else DaylightSlate
        val lightPrimaryText = if (accentLum > 0.65f) DaylightInk else accentColor
        lightColorScheme(
            primary = accentColor,
            onPrimary = onAccent,
            primaryContainer = accentColor.copy(alpha = 0.18f),
            onPrimaryContainer = lightPrimaryText,
            secondary = Color(0xFF0284C7),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE0F2FE),
            onSecondaryContainer = Color(0xFF0C4A6E),
            tertiary = Color(0xFF059669),
            onTertiary = Color.White,
            error = Color(0xFFE11D48),
            onError = Color.White,
            background = bg,
            onBackground = DaylightInk,
            surface = surf,
            onSurface = DaylightInk,
            surfaceVariant = high,
            onSurfaceVariant = onSurfVar,
            surfaceContainerLowest = surf,
            surfaceContainerLow = bg,
            surfaceContainer = elev,
            surfaceContainerHigh = high,
            surfaceContainerHighest = high,
            outline = if (customBackgroundColor != null) lerp(bg, Color.Black, 0.38f) else Color(0xFF64748B),
            outlineVariant = outlSoft
        )
    }

    CompositionLocalProvider(
        LocalSolsticeAccent provides accentColor,
        LocalSolsticeOnAccent provides onAccent,
        LocalSolsticeIsDark provides effectiveIsDark
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = SolsticeShapes,
            content = content
        )
    }
}
