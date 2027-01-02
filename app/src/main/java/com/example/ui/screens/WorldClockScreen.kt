package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FilterDrama
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppSettingsEntity
import com.example.data.SavedCityEntity
import com.example.ui.components.InteractiveWorldMap
import com.example.ui.theme.CardDayBottom
import com.example.ui.theme.CardDayMid
import com.example.ui.theme.CardDayText
import com.example.ui.theme.CardDayTop
import com.example.ui.theme.CardGoldenBottom
import com.example.ui.theme.CardGoldenMid
import com.example.ui.theme.CardGoldenTop
import com.example.ui.theme.CardNightBottom
import com.example.ui.theme.CardNightMid
import com.example.ui.theme.CardNightTop
import com.example.ui.theme.CardRainBottom
import com.example.ui.theme.CardRainMid
import com.example.ui.theme.CardRainTop
import com.example.ui.theme.CardSnowBottom
import com.example.ui.theme.CardSnowMid
import com.example.ui.theme.CardSnowText
import com.example.ui.theme.CardSnowTop
import com.example.ui.theme.CelestialCyan
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.LocalSolsticeAccent
import com.example.ui.theme.LocalSolsticeOnAccent
import com.example.ui.theme.OutfitFamily
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.contrastingOnColor
import com.example.ui.theme.visibleAccentOutline
import com.example.world.DayPhase
import com.example.world.LiveWeatherRepository
import com.example.world.OfflineWeatherEngine
import com.example.world.ResolvedWeatherResult
import com.example.world.SolarCalculator
import com.example.world.SolarInfo
import com.example.world.WeatherCondition
import com.example.world.WeatherDataSource
import com.example.world.WeatherPreviewOverride
import com.example.world.WorldCitiesData
import com.example.world.WorldCity
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorldClockScreen(
    settings: AppSettingsEntity,
    savedCities: List<SavedCityEntity>,
    deviceCity: WorldCity?,
    weatherRepository: LiveWeatherRepository,
    nowMillis: Long,
    onSaveCity: (WorldCity) -> Unit,
    onDeleteCity: (String) -> Unit,
    onSetLocationTracking: (Boolean) -> Unit,
    onDismissLocationPrompt: () -> Unit,
    onRefreshLocation: () -> Unit,
    onToggleTheme: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val accent = LocalSolsticeAccent.current
    val onAccent = LocalSolsticeOnAccent.current
    val visAccent = visibleAccentOutline(accent)

    var selectedCity by remember {
        mutableStateOf(
            WorldCitiesData.cities.first { it.id == "dhaka" }
        )
    }
    var didAutoSelectDevice by remember { mutableStateOf(false) }
    var timeOffsetHours by remember { mutableFloatStateOf(0f) }
    var weatherOverride by remember { mutableStateOf(WeatherPreviewOverride.AUTO) }
    var useCelsius by remember(settings.useCelsius) { mutableStateOf(settings.useCelsius) }
    var zoomResetTrigger by remember { mutableIntStateOf(0) }
    var showSearchSheet by remember { mutableStateOf(false) }
    var refreshCounter by remember { mutableIntStateOf(0) }
    var isFetchingWeather by remember { mutableStateOf(false) }
    var resolvedWeather by remember { mutableStateOf<ResolvedWeatherResult?>(null) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onSetLocationTracking(true)
            onRefreshLocation()
        } else {
            onDismissLocationPrompt()
        }
    }

    LaunchedEffect(deviceCity, settings.locationTrackingEnabled) {
        if (settings.locationTrackingEnabled && deviceCity != null && !didAutoSelectDevice) {
            selectedCity = deviceCity
            didAutoSelectDevice = true
        }
    }

    val effectiveMillis = nowMillis + (timeOffsetHours * 3_600_000f).toLong()
    val savedIds = remember(savedCities) { savedCities.map { it.id }.toSet() }

    val solarInfo = remember(selectedCity, effectiveMillis / 15_000L) {
        SolarCalculator.getSolarInfo(
            latitude = selectedCity.latitude,
            longitude = selectedCity.longitude,
            zoneId = selectedCity.zoneId,
            epochMillis = effectiveMillis
        )
    }

    val fallbackWeather = remember(selectedCity, effectiveMillis / 60_000L, solarInfo.isDaytime, weatherOverride) {
        OfflineWeatherEngine.estimateWeather(
            latitude = selectedCity.latitude,
            longitude = selectedCity.longitude,
            zoneId = selectedCity.zoneId,
            epochMillis = effectiveMillis,
            solarInfo = solarInfo,
            override = weatherOverride
        )
    }

    LaunchedEffect(selectedCity.id, selectedCity.latitude, selectedCity.longitude, effectiveMillis / 300_000L, weatherOverride, refreshCounter) {
        isFetchingWeather = true
        val res = weatherRepository.fetchOrLoadWeather(
            city = selectedCity,
            targetEpochMillis = effectiveMillis,
            solarInfo = solarInfo,
            override = weatherOverride,
            forceRefresh = refreshCounter > 0
        )
        resolvedWeather = res
        isFetchingWeather = false
    }

    val activeWeatherResult = resolvedWeather ?: ResolvedWeatherResult(
        info = fallbackWeather,
        source = WeatherDataSource.OFFLINE_CLIMATE_MODEL,
        updatedAtMs = effectiveMillis
    )
    val weatherInfo = activeWeatherResult.info

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header
        item(key = "world_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "World",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (weatherRepository.hasLocationPermission()) {
                                onRefreshLocation()
                                if (deviceCity != null) selectedCity = deviceCity
                                refreshCounter++
                            } else {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    )
                                )
                            }
                        },
                        modifier = Modifier.testTag("world_my_location_button")
                    ) {
                        Icon(
                            imageVector = if (settings.locationTrackingEnabled && deviceCity != null) {
                                Icons.Rounded.MyLocation
                            } else {
                                Icons.Outlined.MyLocation
                            },
                            contentDescription = "My location weather",
                            tint = if (settings.locationTrackingEnabled) visAccent else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { refreshCounter++ },
                        modifier = Modifier.testTag("world_refresh_weather_button")
                    ) {
                        if (isFetchingWeather) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = visAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                Icons.Outlined.Refresh,
                                contentDescription = "Refresh weather",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Surface(
                        onClick = { useCelsius = !useCelsius },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (useCelsius) "°C" else "°F",
                                style = MaterialTheme.typography.labelLarge,
                                color = visAccent
                            )
                        }
                    }
                    IconButton(
                        onClick = { showSearchSheet = true },
                        modifier = Modifier.testTag("world_search_button")
                    ) {
                        Icon(
                            Icons.Outlined.Search,
                            contentDescription = "Search world cities",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (settings.isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = if (settings.isDarkMode) "Switch to light mode" else "Switch to dark mode",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Interactive Day/Night World Map Card
        item(key = "world_map") {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(28.dp))
                    .clip(RoundedCornerShape(28.dp))
            ) {
                Box {
                    InteractiveWorldMap(
                        epochMillis = effectiveMillis,
                        selectedCity = selectedCity,
                        selectedWeather = weatherInfo.condition,
                        savedCityIds = savedIds,
                        zoomResetTrigger = zoomResetTrigger,
                        onLocationTapped = { lat, lon ->
                            selectedCity = WorldCitiesData.resolveTappedLocation(lat, lon)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.72f)
                            .testTag("interactive_world_map")
                    )

                    // Top-left Legend Badge
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xCC060A14),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(SolarAmber)
                            )
                            Text("Day", style = MaterialTheme.typography.labelSmall, color = FrostWhite)
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(CelestialCyan)
                            )
                            Text("Night Lights", style = MaterialTheme.typography.labelSmall, color = FrostWhite)
                        }
                    }

                    // Reset Zoom Button
                    Surface(
                        onClick = { zoomResetTrigger++ },
                        shape = CircleShape,
                        color = Color(0xCC060A14),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(48.dp)
                            .testTag("world_map_reset_zoom")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.CenterFocusStrong,
                                contentDescription = "Reset map view",
                                tint = FrostWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Quick-Jump Cities + My Location
        item(key = "quick_jump") {
            val quickIds = listOf("dhaka", "new_york", "london", "tokyo", "dubai", "sydney")
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                if (deviceCity != null) {
                    item(key = "chip_my_location") {
                        val isSel = selectedCity.id == deviceCity.id
                        FilterChip(
                            selected = isSel,
                            onClick = { selectedCity = deviceCity },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = null,
                                    tint = visAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(deviceCity.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = visAccent.copy(alpha = 0.24f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.testTag("quick_city_my_location")
                        )
                    }
                }
                items(quickIds) { id ->
                    val city = WorldCitiesData.cities.firstOrNull { it.id == id } ?: return@items
                    val isSel = selectedCity.id == city.id
                    val isDay = SolarCalculator.getSolarInfo(
                        city.latitude, city.longitude, city.zoneId, effectiveMillis
                    ).isDaytime
                    FilterChip(
                        selected = isSel,
                        onClick = { selectedCity = city },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isDay) Icons.Rounded.WbSunny else Icons.Outlined.NightsStay,
                                contentDescription = null,
                                tint = if (isDay) SolarAmber else CelestialCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(city.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = visAccent.copy(alpha = 0.24f),
                            selectedLabelColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.testTag("quick_city_${city.id}")
                    )
                }
            }
        }

        // Solar Time Scrubber
        item(key = "time_scrubber") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = visAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (timeOffsetHours == 0f) "Solar Preview: Live Now"
                                else {
                                    val h = timeOffsetHours.roundToInt()
                                    val sign = if (h > 0) "+" else ""
                                    "Solar Preview: ${sign}${h}h"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (timeOffsetHours != 0f) {
                            TextButton(
                                onClick = { timeOffsetHours = 0f },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                            ) {
                                Text("LIVE", style = MaterialTheme.typography.labelSmall, color = visAccent)
                            }
                        }
                    }
                    Slider(
                        value = timeOffsetHours,
                        onValueChange = { timeOffsetHours = it },
                        valueRange = -12f..12f,
                        steps = 23,
                        colors = SliderDefaults.colors(
                            thumbColor = visAccent,
                            activeTrackColor = visAccent,
                            activeTickColor = onAccent.copy(alpha = 0.4f),
                            inactiveTrackColor = MaterialTheme.colorScheme.outline,
                            inactiveTickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.testTag("world_time_scrubber")
                    )
                }
            }
        }

        // Dynamic Atmospheric City Detail Card (morphs theme for Day / Night / Rain / Golden / Snow!)
        item(key = "selected_city_card") {
            AtmosphericCityCard(
                city = selectedCity,
                epochMillis = effectiveMillis,
                solarInfo = solarInfo,
                weatherResult = activeWeatherResult,
                useCelsius = useCelsius,
                isSaved = selectedCity.id in savedIds,
                weatherOverride = weatherOverride,
                onOverrideChange = { weatherOverride = it },
                onRefreshWeather = { refreshCounter++ },
                onToggleSave = {
                    if (selectedCity.id in savedIds) onDeleteCity(selectedCity.id)
                    else onSaveCity(selectedCity)
                }
            )
        }

        // Saved Cities Header + Cards
        item(key = "saved_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PINNED LOCATIONS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 1.6.sp
                )
                Text(
                    text = "${savedCities.size} saved",
                    style = MaterialTheme.typography.bodySmall,
                    color = visAccent
                )
            }
        }

        items(items = savedCities, key = { it.id }) { saved ->
            val asWorldCity = WorldCity(
                id = saved.id,
                name = saved.name,
                country = saved.country,
                zoneId = saved.zoneId,
                latitude = saved.latitude,
                longitude = saved.longitude
            )
            SavedCityRow(
                city = asWorldCity,
                epochMillis = effectiveMillis,
                useCelsius = useCelsius,
                isSelected = selectedCity.id == saved.id,
                onClick = { selectedCity = asWorldCity },
                onDelete = { onDeleteCity(saved.id) }
            )
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    if (!settings.locationPromptHandled) {
        AlertDialog(
            onDismissRequest = onDismissLocationPrompt,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            icon = {
                Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = visAccent)
            },
            title = {
                Text("Location Weather", color = MaterialTheme.colorScheme.onSurface)
            },
            text = {
                Text(
                    "Allow location access for live weather forecasts cached for offline viewing?",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                    modifier = Modifier.testTag("location_prompt_allow")
                ) {
                    Text("Allow")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissLocationPrompt,
                    modifier = Modifier.testTag("location_prompt_skip")
                ) {
                    Text("Not Now", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    if (showSearchSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSearchSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            CitySearchSheet(
                epochMillis = effectiveMillis,
                onCityPicked = { picked ->
                    selectedCity = picked
                    showSearchSheet = false
                },
                onClose = { showSearchSheet = false }
            )
        }
    }
}

@Composable
private fun AtmosphericCityCard(
    city: WorldCity,
    epochMillis: Long,
    solarInfo: SolarInfo,
    weatherResult: ResolvedWeatherResult,
    useCelsius: Boolean,
    isSaved: Boolean,
    weatherOverride: WeatherPreviewOverride,
    onOverrideChange: (WeatherPreviewOverride) -> Unit,
    onRefreshWeather: () -> Unit,
    onToggleSave: () -> Unit
) {
    val weatherInfo = weatherResult.info
    val isLightCard = (weatherInfo.condition == WeatherCondition.SUNNY && solarInfo.dayPhase == DayPhase.DAY) ||
        weatherInfo.condition == WeatherCondition.SNOW

    val gradientColors = when {
        weatherInfo.condition.isRainy -> listOf(CardRainTop, CardRainMid, CardRainBottom)
        weatherInfo.condition == WeatherCondition.SNOW -> listOf(CardSnowTop, CardSnowMid, CardSnowBottom)
        solarInfo.dayPhase == DayPhase.GOLDEN_HOUR -> listOf(CardGoldenTop, CardGoldenMid, CardGoldenBottom)
        solarInfo.isDaytime -> listOf(CardDayTop, CardDayMid, CardDayBottom)
        else -> listOf(CardNightTop, CardNightMid, CardNightBottom)
    }

    val primaryText by animateColorAsState(
        targetValue = when {
            weatherInfo.condition == WeatherCondition.SNOW -> CardSnowText
            isLightCard -> CardDayText
            else -> FrostWhite
        },
        label = "city_card_text"
    )
    val secondaryText = primaryText.copy(alpha = 0.78f)
    val userAccent = visibleAccentOutline(LocalSolsticeAccent.current)
    val accentTint = when {
        weatherInfo.condition.isRainy -> CelestialCyan
        isLightCard -> Color(0xFF0369A1)
        else -> userAccent
    }

    val anim = rememberInfiniteTransition(label = "card_weather_anim")
    val phase by anim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (weatherInfo.condition == WeatherCondition.MONSOON_STORM) 750 else 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particle_phase"
    )

    val timeStr = SolarCalculator.formatLocalTime(
        epochMillis, city.zoneId, city.longitude, is24Hour = false, showSeconds = true
    )
    val dateStr = SolarCalculator.formatShortDate(epochMillis, city.zoneId, city.longitude)
    val offsetStr = SolarCalculator.getRelativeOffsetLabel(epochMillis, city.zoneId, city.longitude)

    Surface(
        shape = RoundedCornerShape(30.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (solarInfo.isDaytime) Color.White.copy(alpha = 0.25f) else userAccent.copy(alpha = 0.38f),
                RoundedCornerShape(30.dp)
            )
            .clip(RoundedCornerShape(30.dp))
            .testTag("selected_city_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(gradientColors))
        ) {
            // Dynamic Animated Sky Backdrop Canvas (Sun rays / Night stars & glowing skyline / Rain streaks / Snow)
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                when {
                    weatherInfo.condition.isRainy -> {
                        val count = if (weatherInfo.condition == WeatherCondition.MONSOON_STORM) 42 else 24
                        for (i in 0 until count) {
                            val seedX = ((i * 73) % 100) / 100f
                            val speed = 1f + (i % 3) * 0.35f
                            val t = (phase * speed + i * 0.09f) % 1f
                            val x = seedX * w - t * 35f
                            val y = t * (h + 40f) - 20f
                            drawLine(
                                color = Color(0xFFBAE6FD).copy(alpha = 0.22f + (i % 4) * 0.06f),
                                start = Offset(x, y),
                                end = Offset(x - 10f, y + 26f),
                                strokeWidth = if (i % 3 == 0) 2.2f else 1.4f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    weatherInfo.condition == WeatherCondition.SNOW -> {
                        for (i in 0 until 26) {
                            val seedX = ((i * 47) % 100) / 100f
                            val t = (phase + i * 0.07f) % 1f
                            val x = seedX * w + sin(t * 6.28f + i) * 16f
                            val y = t * (h + 20f) - 10f
                            drawCircle(
                                color = Color.White.copy(alpha = 0.55f),
                                radius = 2.5f + (i % 3) * 1.4f,
                                center = Offset(x, y)
                            )
                        }
                    }
                    weatherInfo.condition == WeatherCondition.FOG -> {
                        for (i in 0 until 5) {
                            val offsetX = sin(phase * 6.28f + i * 1.2f) * 35f
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.09f),
                                topLeft = Offset(offsetX - 40f, h * (0.18f + i * 0.16f)),
                                size = Size(w + 80f, 22f),
                                cornerRadius = CornerRadius(12f, 12f)
                            )
                        }
                    }
                    solarInfo.isDaytime -> {
                        // Luminous sun halo & rotating subtle rays
                        val sunCenter = Offset(w * 0.86f, h * 0.22f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFFFF9C4).copy(alpha = 0.65f), Color.Transparent),
                                center = sunCenter,
                                radius = w * 0.42f
                            ),
                            radius = w * 0.42f,
                            center = sunCenter
                        )
                        for (i in 0 until 10) {
                            val ang = (i * 36.0 + phase * 36.0) * Math.PI / 180.0
                            drawLine(
                                color = Color(0xFFFFF59D).copy(alpha = 0.25f),
                                start = Offset(
                                    sunCenter.x + (cos(ang) * 24f).toFloat(),
                                    sunCenter.y + (sin(ang) * 24f).toFloat()
                                ),
                                end = Offset(
                                    sunCenter.x + (cos(ang) * 70f).toFloat(),
                                    sunCenter.y + (sin(ang) * 70f).toFloat()
                                ),
                                strokeWidth = 2.5f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    else -> {
                        // Night stars + glowing city lights skyline silhouette!
                        for (i in 0 until 28) {
                            val sx = ((i * 61) % 97) / 97f * w
                            val sy = ((i * 37) % 68) / 100f * h
                            val twinkle = 0.35f + 0.65f * ((sin(phase * 6.28f + i) + 1f) / 2f)
                            drawCircle(
                                color = Color.White.copy(alpha = twinkle * 0.72f),
                                radius = if (i % 5 == 0) 2.2f else 1.2f,
                                center = Offset(sx, sy)
                            )
                        }
                        // Glowing warm skyline windows along the bottom edge
                        val baseY = h
                        for (b in 0 until 14) {
                            val bw = w / 16f
                            val bx = b * (w / 13.5f)
                            val bh = 18f + ((b * 29) % 34)
                            drawRect(
                                color = Color(0xFF070C18).copy(alpha = 0.6f),
                                topLeft = Offset(bx, baseY - bh),
                                size = Size(bw, bh)
                            )
                            if (b % 2 == 0) {
                                drawCircle(
                                    color = SolarAmber.copy(alpha = 0.65f),
                                    radius = 2f,
                                    center = Offset(bx + bw * 0.35f, baseY - bh + 8f)
                                )
                                drawCircle(
                                    color = Color(0xFFFDE68A).copy(alpha = 0.55f),
                                    radius = 1.8f,
                                    center = Offset(bx + bw * 0.68f, baseY - bh + 14f)
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = weatherIcon(weatherInfo.condition, solarInfo.isDaytime),
                                contentDescription = weatherInfo.condition.label,
                                tint = accentTint,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = when {
                                    solarInfo.dayPhase == DayPhase.GOLDEN_HOUR -> "GOLDEN HOUR • ${weatherInfo.condition.shortLabel.uppercase()}"
                                    solarInfo.isDaytime -> "DAYTIME • ${weatherInfo.condition.shortLabel.uppercase()}"
                                    else -> "NIGHTTIME • ${weatherInfo.condition.shortLabel.uppercase()}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = accentTint
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = city.name,
                            style = MaterialTheme.typography.headlineLarge,
                            color = primaryText
                        )
                        Text(
                            text = "${city.country} • $offsetStr",
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryText
                        )
                    }

                    IconButton(
                        onClick = onToggleSave,
                        modifier = Modifier.testTag("world_save_city_button")
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (isSaved) "Remove pinned city" else "Pin city",
                            tint = if (isSaved) accentTint else primaryText
                        )
                    }
                }

                // Monumental Time + Temperature Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = timeStr,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = OutfitFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = primaryText
                        )
                        Text(
                            text = "$dateStr • ${SolarCalculator.getUtcOffsetString(epochMillis, city.zoneId, city.longitude)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryText
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = weatherInfo.displayTemp(useCelsius),
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontFamily = OutfitFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            color = primaryText
                        )
                        Text(
                            text = if (weatherInfo.isSimulatedPreview) "${weatherInfo.condition.label} (Preview)"
                            else weatherInfo.condition.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = secondaryText
                        )
                    }
                }

                // Prominent Weather Source & Last Updated Badge
                val badgeBg = when (weatherResult.source) {
                    WeatherDataSource.LIVE_ONLINE -> Color(0xFF065F46).copy(alpha = 0.72f)
                    WeatherDataSource.OFFLINE_FORECAST_CACHE -> Color(0xFF92400E).copy(alpha = 0.88f)
                    WeatherDataSource.OFFLINE_CLIMATE_MODEL -> Color.Black.copy(alpha = 0.28f)
                }
                val badgeFg = when (weatherResult.source) {
                    WeatherDataSource.LIVE_ONLINE -> Color(0xFF6EE7B7)
                    WeatherDataSource.OFFLINE_FORECAST_CACHE -> Color(0xFFFDE68A)
                    WeatherDataSource.OFFLINE_CLIMATE_MODEL -> primaryText.copy(alpha = 0.85f)
                }
                Surface(
                    onClick = onRefreshWeather,
                    shape = RoundedCornerShape(50),
                    color = badgeBg,
                    modifier = Modifier
                        .border(1.dp, badgeFg.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .testTag("weather_updated_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        when (weatherResult.source) {
                            WeatherDataSource.LIVE_ONLINE -> {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(badgeFg)
                                )
                            }
                            WeatherDataSource.OFFLINE_FORECAST_CACHE -> {
                                Icon(
                                    Icons.Outlined.CloudOff,
                                    contentDescription = "Offline cached weather",
                                    tint = badgeFg,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            WeatherDataSource.OFFLINE_CLIMATE_MODEL -> Unit
                        }
                        Text(
                            text = weatherResult.formatUpdatedBadge(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = badgeFg
                        )
                    }
                }

                // Weather Telemetry Chips (Live/Cached Forecast or Offline Model)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WeatherStatPill(Icons.Outlined.WaterDrop, "${weatherInfo.humidityPercent}%", "Humidity", primaryText, Modifier.weight(1f))
                    WeatherStatPill(Icons.Rounded.Air, "${weatherInfo.windKmh} km/h", "Wind", primaryText, Modifier.weight(1f))
                    WeatherStatPill(Icons.Outlined.WbTwilight, weatherResult.sunriseText ?: solarInfo.sunriseText, "Rise", primaryText, Modifier.weight(1f))
                    WeatherStatPill(Icons.Outlined.NightsStay, weatherResult.sunsetText ?: solarInfo.sunsetText, "Set", primaryText, Modifier.weight(1f))
                }

                // Weather Atmosphere Preview Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Preview sky:",
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryText
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(WeatherPreviewOverride.entries) { mode ->
                            val selected = weatherOverride == mode
                            Surface(
                                onClick = { onOverrideChange(mode) },
                                shape = RoundedCornerShape(50),
                                color = if (selected) accentTint else Color.Black.copy(alpha = 0.25f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(34.dp)
                                    .testTag("weather_preview_${mode.name.lowercase()}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) {
                                            contrastingOnColor(accentTint)
                                        } else {
                                            primaryText
                                        }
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
private fun WeatherStatPill(
    icon: ImageVector,
    value: String,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.Black.copy(alpha = 0.2f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tint.copy(alpha = 0.9f), modifier = Modifier.size(14.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 9.sp),
                color = tint.copy(alpha = 0.7f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SavedCityRow(
    city: WorldCity,
    epochMillis: Long,
    useCelsius: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val solar = SolarCalculator.getSolarInfo(city.latitude, city.longitude, city.zoneId, epochMillis)
    val weather = OfflineWeatherEngine.estimateWeather(
        city.latitude, city.longitude, city.zoneId, epochMillis, solar
    )
    val timeStr = SolarCalculator.formatLocalTime(epochMillis, city.zoneId, city.longitude, showSeconds = false)
    val offsetStr = SolarCalculator.getRelativeOffsetLabel(epochMillis, city.zoneId, city.longitude)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (isSelected) {
                    visibleAccentOutline(LocalSolsticeAccent.current).copy(alpha = 0.7f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                RoundedCornerShape(22.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (solar.isDaytime) SolarAmber.copy(alpha = 0.16f)
                        else CelestialCyan.copy(alpha = 0.16f)
                    )
            ) {
                Icon(
                    imageVector = weatherIcon(weather.condition, solar.isDaytime),
                    contentDescription = weather.condition.label,
                    tint = if (solar.isDaytime) SolarAmber else CelestialCyan,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = city.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${city.country} • $offsetStr",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${weather.displayShortTemp(useCelsius)} ${weather.condition.shortLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (solar.isDaytime) SolarAmber else CelestialCyan
                )
            }

            Text(
                text = timeStr,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = OutfitFamily,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface
            )

            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = "Remove ${city.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun CitySearchSheet(
    epochMillis: Long,
    onCityPicked: (WorldCity) -> Unit,
    onClose: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        if (query.isBlank()) WorldCitiesData.cities
        else WorldCitiesData.cities.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.country.contains(query, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(520.dp)
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Public, contentDescription = null, tint = CelestialCyan)
                Text("Select City (${WorldCitiesData.cities.size} offline)", style = MaterialTheme.typography.titleLarge)
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close")
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search Dhaka, New York, Tokyo...") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = visibleAccentOutline(LocalSolsticeAccent.current),
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("world_search_input")
        )
        Spacer(Modifier.height(10.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filtered, key = { it.id }) { city ->
                val solar = SolarCalculator.getSolarInfo(city.latitude, city.longitude, city.zoneId, epochMillis)
                val t = SolarCalculator.formatLocalTime(epochMillis, city.zoneId, city.longitude)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onCityPicked(city) }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(city.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(city.country, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            if (solar.isDaytime) Icons.Outlined.WbSunny else Icons.Outlined.NightsStay,
                            contentDescription = null,
                            tint = if (solar.isDaytime) SolarAmber else CelestialCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            t,
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

fun weatherIcon(condition: WeatherCondition, isDaytime: Boolean): ImageVector = when (condition) {
    WeatherCondition.SUNNY -> Icons.Outlined.WbSunny
    WeatherCondition.PARTLY_CLOUDY -> Icons.Outlined.Cloud
    WeatherCondition.RAIN -> Icons.Outlined.Grain
    WeatherCondition.MONSOON_STORM -> Icons.Outlined.Thunderstorm
    WeatherCondition.SNOW -> Icons.Rounded.AcUnit
    WeatherCondition.FOG -> Icons.Outlined.FilterDrama
    WeatherCondition.CLEAR_NIGHT -> if (isDaytime) Icons.Outlined.WbSunny else Icons.Outlined.NightsStay
    WeatherCondition.CLOUDY_NIGHT -> Icons.Outlined.Cloud
}
