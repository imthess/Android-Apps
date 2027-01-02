package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CelestialCyan
import com.example.ui.theme.CityLightHot
import com.example.ui.theme.CityLightWarm
import com.example.ui.theme.DayCoast
import com.example.ui.theme.DayLand
import com.example.ui.theme.DayLandHigh
import com.example.ui.theme.DayOceanBottom
import com.example.ui.theme.DayOceanTop
import com.example.ui.theme.NightCoast
import com.example.ui.theme.NightLand
import com.example.ui.theme.NightOcean
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TerminatorGold
import com.example.ui.theme.TwilightBand
import com.example.world.SolarCalculator
import com.example.world.SubsolarPoint
import com.example.world.WeatherCondition
import com.example.world.WorldCitiesData
import com.example.world.WorldCity
import com.example.world.WorldGeoData

private const val MIN_LAT = -62.0
private const val MAX_LAT = 80.0
private const val LAT_SPAN = MAX_LAT - MIN_LAT

@Composable
fun InteractiveWorldMap(
    epochMillis: Long,
    selectedCity: WorldCity,
    selectedWeather: WeatherCondition,
    savedCityIds: Set<String>,
    zoomResetTrigger: Int,
    onLocationTapped: (lat: Double, lon: Double) -> Unit,
    modifier: Modifier = Modifier
) {
    var scale by remember(zoomResetTrigger) { mutableFloatStateOf(1f) }
    var panOffset by remember(zoomResetTrigger) { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val textMeasurer = rememberTextMeasurer()

    val subsolar = remember(epochMillis / 30_000L) {
        SolarCalculator.getSubsolarPoint(epochMillis)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "map_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "beacon_pulse"
    )
    val weatherPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "weather_phase"
    )

    Box(
        modifier = modifier
            .background(NightOcean)
            .onSizeChanged { canvasSize = it }
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(1f, 4.2f)
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val scaleRatio = newScale / scale
                    val newPanX = (panOffset.x - centroid.x) * scaleRatio + centroid.x + pan.x
                    val newPanY = (panOffset.y - centroid.y) * scaleRatio + centroid.y + pan.y
                    val minX = w * (1f - newScale)
                    val minY = h * (1f - newScale)
                    scale = newScale
                    panOffset = Offset(
                        x = newPanX.coerceIn(minX, 0f),
                        y = newPanY.coerceIn(minY, 0f)
                    )
                }
            }
            .pointerInput(canvasSize) {
                detectTapGestures { tap ->
                    if (canvasSize.width == 0 || canvasSize.height == 0) return@detectTapGestures
                    val mapX = (tap.x - panOffset.x) / scale
                    val mapY = (tap.y - panOffset.y) / scale
                    val lon = (mapX / canvasSize.width.toFloat()) * 360.0 - 180.0
                    val lat = MAX_LAT - (mapY / canvasSize.height.toFloat()) * LAT_SPAN
                    onLocationTapped(lat, lon)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            withTransform({
                translate(left = panOffset.x, top = panOffset.y)
                scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
            }) {
                // 1. Daytime Ocean Gradient
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(DayOceanTop, DayOceanBottom, Color(0xFF0A4D7A)),
                        startY = 0f,
                        endY = h
                    )
                )

                // 2. Subtle Lat/Lon Graticule Grid
                drawGraticule(w, h, Color.White.copy(alpha = 0.08f))

                // 3. Daytime Landmass Polygons
                val landPath = buildWorldLandPath(w, h)
                drawPath(
                    path = landPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(DayLandHigh, DayLand, Color(0xFF2D6A4F)),
                        startY = 0f,
                        endY = h
                    )
                )
                drawPath(
                    path = landPath,
                    color = DayCoast.copy(alpha = 0.55f),
                    style = Stroke(width = (1.1f / scale).coerceAtLeast(0.4f))
                )

                // 4. Astronomical Night Hemisphere Overlay (clipped to real terminator curve)
                val nightPath = buildNightHemispherePath(w, h, subsolar)
                clipPath(nightPath) {
                    drawRect(
                        color = NightOcean.copy(alpha = 0.86f)
                    )
                    drawGraticule(w, h, CelestialCyan.copy(alpha = 0.08f))
                    drawPath(
                        path = landPath,
                        color = NightLand.copy(alpha = 0.96f)
                    )
                    drawPath(
                        path = landPath,
                        color = NightCoast.copy(alpha = 0.85f),
                        style = Stroke(width = (1.0f / scale).coerceAtLeast(0.35f))
                    )
                }

                // 5. Twilight Atmospheric Glow along the Solar Terminator Line
                val terminatorLine = buildTerminatorLinePath(w, h, subsolar)
                drawPath(
                    path = terminatorLine,
                    color = TwilightBand.copy(alpha = 0.35f),
                    style = Stroke(width = (18f / scale).coerceAtLeast(4f), cap = StrokeCap.Round)
                )
                drawPath(
                    path = terminatorLine,
                    color = TerminatorGold.copy(alpha = 0.55f),
                    style = Stroke(width = (2.6f / scale).coerceAtLeast(0.9f), cap = StrokeCap.Round)
                )

                // 6. Glowing Golden City Lights (ONLY illuminated on the night/twilight side!)
                WorldCitiesData.extraLightClusters.forEach { light ->
                    val alt = SolarCalculator.getSolarAltitudeDeg(
                        light.latitude, light.longitude, subsolar
                    )
                    if (alt < 2.0) {
                        val darkness = ((-alt + 2.0) / 14.0).coerceIn(0.0, 1.0).toFloat()
                        val pt = latLonToOffset(light.latitude, light.longitude, w, h)
                        val glowRadius = ((3.5f + light.intensity * 7.5f) / scale.coerceAtLeast(1f)) *
                            (0.75f + 0.25f * darkness)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    CityLightWarm.copy(alpha = 0.72f * darkness * light.intensity),
                                    CityLightWarm.copy(alpha = 0.22f * darkness * light.intensity),
                                    Color.Transparent
                                ),
                                center = pt,
                                radius = glowRadius * 1.6f
                            ),
                            radius = glowRadius * 1.6f,
                            center = pt
                        )
                        drawCircle(
                            color = CityLightHot.copy(alpha = 0.92f * darkness),
                            radius = (1.1f + light.intensity * 1.5f) / scale.coerceAtLeast(1f),
                            center = pt
                        )
                    }
                }

                // 7. Subsolar Point (overhead sun beacon)
                val sunPt = latLonToOffset(subsolar.latitude, subsolar.longitude, w, h)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFF59D).copy(alpha = 0.55f),
                            SolarAmber.copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        center = sunPt,
                        radius = 22f / scale
                    ),
                    radius = 22f / scale,
                    center = sunPt
                )
                drawCircle(
                    color = Color(0xFFFFFDE7),
                    radius = 3.2f / scale,
                    center = sunPt
                )

                // 8. Saved city markers
                WorldCitiesData.cities.forEach { city ->
                    if (city.id in savedCityIds && city.id != selectedCity.id) {
                        val pt = latLonToOffset(city.latitude, city.longitude, w, h)
                        val isDay = SolarCalculator.getSolarAltitudeDeg(
                            city.latitude, city.longitude, subsolar
                        ) >= -1.0
                        val dotColor = if (isDay) Color(0xFFFEF08A) else CelestialCyan
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.45f),
                            radius = 5.2f / scale,
                            center = pt
                        )
                        drawCircle(
                            color = dotColor,
                            radius = 3.2f / scale,
                            center = pt
                        )
                    }
                }

                // 9. Key landmark micro-labels (Dhaka, New York, London, Tokyo)
                val landmarks = listOf("dhaka" to "Dhaka", "new_york" to "NY", "london" to "London", "tokyo" to "Tokyo")
                val labelFontSize = (9.5f / scale.coerceAtLeast(1f).let { if (it > 1.8f) 1.8f else it }).sp
                landmarks.forEach { (id, shortName) ->
                    val city = WorldCitiesData.cities.firstOrNull { it.id == id } ?: return@forEach
                    val pt = latLonToOffset(city.latitude, city.longitude, w, h)
                    val alt = SolarCalculator.getSolarAltitudeDeg(city.latitude, city.longitude, subsolar)
                    val measured = textMeasurer.measure(
                        text = shortName,
                        style = TextStyle(
                            fontSize = labelFontSize,
                            fontWeight = FontWeight.SemiBold,
                            color = if (alt >= -1.0) Color(0xFFFFFFFF) else Color(0xFFFDE68A)
                        )
                    )
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(pt.x + 5f / scale, pt.y - measured.size.height / 2f)
                    )
                }

                // 10. Selected Location Localized Weather & Pulsing Beacon
                val selPt = latLonToOffset(selectedCity.latitude, selectedCity.longitude, w, h)
                val selAlt = SolarCalculator.getSolarAltitudeDeg(
                    selectedCity.latitude, selectedCity.longitude, subsolar
                )
                val isSelDay = selAlt >= -1.0
                val beaconColor = when {
                    selectedWeather.isRainy -> CelestialCyan
                    selectedWeather == WeatherCondition.SNOW -> Color(0xFFE0F2FE)
                    isSelDay -> SolarAmber
                    else -> Color(0xFFFDE68A)
                }

                // Localized rain/snow/sun aura around tapped location
                when {
                    selectedWeather.isRainy -> {
                        val cloudR = 28f / scale
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFF60A5FA).copy(alpha = 0.28f), Color.Transparent),
                                center = selPt,
                                radius = cloudR
                            ),
                            radius = cloudR,
                            center = selPt
                        )
                        for (i in 0 until 7) {
                            val t = (weatherPhase + i * 0.14f) % 1f
                            val rx = selPt.x + ((i - 3) * 5.2f / scale)
                            val ry = selPt.y - (18f / scale) + t * (34f / scale)
                            drawLine(
                                color = Color(0xFF93C5FD).copy(alpha = (1f - t) * 0.85f),
                                start = Offset(rx, ry),
                                end = Offset(rx - 2.2f / scale, ry + 7f / scale),
                                strokeWidth = 1.4f / scale,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    selectedWeather == WeatherCondition.SNOW -> {
                        for (i in 0 until 8) {
                            val t = (weatherPhase + i * 0.125f) % 1f
                            val sx = selPt.x + ((i - 3.5f) * 5f / scale) +
                                kotlin.math.sin(t * 6.28f + i) * 3f / scale
                            val sy = selPt.y - (16f / scale) + t * (32f / scale)
                            drawCircle(
                                color = Color.White.copy(alpha = (1f - t) * 0.9f),
                                radius = 1.6f / scale,
                                center = Offset(sx, sy)
                            )
                        }
                    }
                }

                // Pulsing ring
                val ringRadius = (6f + pulse * 18f) / scale
                drawCircle(
                    color = beaconColor.copy(alpha = (1f - pulse) * 0.85f),
                    radius = ringRadius,
                    center = selPt,
                    style = Stroke(width = 2.0f / scale)
                )
                drawCircle(
                    color = Color.White,
                    radius = 5.4f / scale,
                    center = selPt
                )
                drawCircle(
                    color = beaconColor,
                    radius = 3.5f / scale,
                    center = selPt
                )
            }
        }
    }
}

private fun DrawScope.drawGraticule(w: Float, h: Float, color: Color) {
    // Meridian lines every 30°
    for (lon in -150..150 step 30) {
        val x = ((lon + 180.0) / 360.0).toFloat() * w
        drawLine(color, Offset(x, 0f), Offset(x, h), strokeWidth = 0.8f)
    }
    // Equator + Tropics + Latitude lines
    for (lat in -60..75 step 30) {
        val y = ((MAX_LAT - lat) / LAT_SPAN).toFloat() * h
        drawLine(
            color = if (lat == 0) color.copy(alpha = color.alpha * 1.8f) else color,
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = if (lat == 0) 1.2f else 0.8f
        )
    }
}

private fun latLonToOffset(lat: Double, lon: Double, w: Float, h: Float): Offset {
    val x = (((lon + 180.0) / 360.0) * w).toFloat()
    val y = (((MAX_LAT - lat) / LAT_SPAN) * h).toFloat()
    return Offset(x, y)
}

private fun buildWorldLandPath(w: Float, h: Float): Path {
    val path = Path()
    WorldGeoData.landPolygons.forEach { poly ->
        if (poly.isEmpty()) return@forEach
        val first = latLonToOffset(poly[0].second, poly[0].first, w, h)
        path.moveTo(first.x, first.y)
        for (i in 1 until poly.size) {
            val pt = latLonToOffset(poly[i].second, poly[i].first, w, h)
            path.lineTo(pt.x, pt.y)
        }
        path.close()
    }
    return path
}

private fun buildTerminatorLinePath(w: Float, h: Float, subsolar: SubsolarPoint): Path {
    val path = Path()
    val steps = 120
    for (i in 0..steps) {
        val lon = -180.0 + (360.0 * i / steps)
        val lat = SolarCalculator.getTerminatorLatitude(lon, subsolar)
        val pt = latLonToOffset(lat, lon, w, h)
        if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
    }
    return path
}

private fun buildNightHemispherePath(w: Float, h: Float, subsolar: SubsolarPoint): Path {
    val path = buildTerminatorLinePath(w, h, subsolar)
    // Close toward the polar hemisphere that is in darkness
    val darkIsSouth = subsolar.latitude >= 0.0
    if (darkIsSouth) {
        path.lineTo(w, h)
        path.lineTo(0f, h)
    } else {
        path.lineTo(w, 0f)
        path.lineTo(0f, 0f)
    }
    path.close()
    return path
}
