package com.example.widgets

import com.example.data.WidgetPresetEntity

enum class WidgetType {
    ANALOG,
    DIGITAL,
    DAY_DATE,
    TIMER,
    STOPWATCH
}

data class WidgetStyleSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val type: WidgetType,
    val defaultPreset: WidgetPresetEntity
)

object WidgetCatalog {
    private fun preset(
        id: String,
        label: String = "",
        font: String = "outfit",
        text: Long = 0xFFF8FAFC,
        accent: Long = 0xFFFBBF24,
        secondary: Long = 0xFF94A3B8,
        bg: Long = 0xFF0F172A,
        bgOpacity: Float = 0.92f,
        corner: Float = 28f,
        border: Long = 0xFFF8FAFC,
        borderOpacity: Float = 0.16f,
        zoneId: String = "",
        cityName: String = ""
    ) = WidgetPresetEntity(
        styleId = id,
        customLabel = label,
        fontKey = font,
        textColorArgb = text,
        textOpacity = 1.0f,
        accentColorArgb = accent,
        accentOpacity = 1.0f,
        secondaryColorArgb = secondary,
        secondaryOpacity = 0.85f,
        backgroundColorArgb = bg,
        backgroundOpacity = bgOpacity,
        borderColorArgb = border,
        borderOpacity = borderOpacity,
        borderWidthDp = 1.5f,
        cornerRadiusDp = corner,
        zoneId = zoneId,
        cityName = cityName
    )

    // One classic minimal widget per category/tab.
    val allStyles: List<WidgetStyleSpec> = listOf(
        WidgetStyleSpec(
            id = "analog_mono_atelier",
            name = "Minimal Analog",
            subtitle = "Classic minimal dial",
            type = WidgetType.ANALOG,
            defaultPreset = preset(
                id = "analog_mono_atelier",
                font = "outfit",
                text = 0xFFECEAE4,
                accent = 0xFFEF4444,
                secondary = 0xFFA8A29E,
                bg = 0xFF121212,
                bgOpacity = 0.96f,
                corner = 44f
            )
        ),
        WidgetStyleSpec(
            id = "day_week_strip",
            name = "Minimal Day",
            subtitle = "Classic date and week strip",
            type = WidgetType.DAY_DATE,
            defaultPreset = preset(
                id = "day_week_strip",
                font = "outfit",
                text = 0xFFF8FAFC,
                accent = 0xFF38BDF8,
                secondary = 0xFF94A3B8,
                bg = 0xFF0B1220,
                bgOpacity = 0.94f,
                corner = 28f
            )
        ),
        WidgetStyleSpec(
            id = "digital_glass_pill",
            name = "Minimal Digital",
            subtitle = "Classic minimal time",
            type = WidgetType.DIGITAL,
            defaultPreset = preset(
                id = "digital_glass_pill",
                font = "inter",
                text = 0xFFF8FAFC,
                accent = 0xFF38BDF8,
                secondary = 0xFF94A3B8,
                bg = 0xFF0F172A,
                bgOpacity = 0.92f,
                corner = 32f
            )
        ),
        WidgetStyleSpec(
            id = "timer_ring_glow",
            name = "Minimal Timer",
            subtitle = "Classic ring countdown",
            type = WidgetType.TIMER,
            defaultPreset = preset(
                id = "timer_ring_glow",
                label = "TIMER",
                font = "jetbrains_mono",
                text = 0xFFF8FAFC,
                accent = 0xFFFBBF24,
                secondary = 0xFF94A3B8,
                bg = 0xFF0B1120,
                bgOpacity = 0.94f,
                corner = 36f
            )
        ),
        WidgetStyleSpec(
            id = "stopwatch_chrono_dial",
            name = "Minimal Watch",
            subtitle = "Classic chronograph",
            type = WidgetType.STOPWATCH,
            defaultPreset = preset(
                id = "stopwatch_chrono_dial",
                label = "CHRONO",
                font = "jetbrains_mono",
                text = 0xFFF8FAFC,
                accent = 0xFF38BDF8,
                secondary = 0xFF94A3B8,
                bg = 0xFF0B1120,
                bgOpacity = 0.95f,
                corner = 42f
            )
        )
    )

    fun defaultIdFor(type: WidgetType): String = when (type) {
        WidgetType.ANALOG -> "analog_mono_atelier"
        WidgetType.DAY_DATE -> "day_week_strip"
        WidgetType.DIGITAL -> "digital_glass_pill"
        WidgetType.TIMER -> "timer_ring_glow"
        WidgetType.STOPWATCH -> "stopwatch_chrono_dial"
    }

    fun getSpec(styleId: String): WidgetStyleSpec {
        allStyles.firstOrNull { it.id == styleId }?.let { return it }
        val fallbackId = when {
            styleId.startsWith("analog_") -> defaultIdFor(WidgetType.ANALOG)
            styleId.startsWith("day_") -> defaultIdFor(WidgetType.DAY_DATE)
            styleId.startsWith("digital_") -> defaultIdFor(WidgetType.DIGITAL)
            styleId.startsWith("timer_") -> defaultIdFor(WidgetType.TIMER)
            styleId.startsWith("stopwatch_") -> defaultIdFor(WidgetType.STOPWATCH)
            else -> defaultIdFor(WidgetType.ANALOG)
        }
        return allStyles.firstOrNull { it.id == fallbackId } ?: allStyles.first()
    }

    fun defaultPresetFor(styleId: String): WidgetPresetEntity =
        getSpec(styleId).defaultPreset
}
