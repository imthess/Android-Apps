package com.example.world

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.core.content.ContextCompat
import com.example.data.CachedWeatherDao
import com.example.data.CachedWeatherSlotEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

enum class WeatherDataSource {
    LIVE_ONLINE,
    OFFLINE_FORECAST_CACHE,
    OFFLINE_CLIMATE_MODEL
}

data class ResolvedWeatherResult(
    val info: WeatherInfo,
    val source: WeatherDataSource,
    val updatedAtMs: Long,
    val sunriseText: String? = null,
    val sunsetText: String? = null
) {
    fun formatUpdatedBadge(is24Hour: Boolean = false): String {
        val pattern = if (is24Hour) "HH:mm" else "h:mm a"
        val t = SimpleDateFormat(pattern, Locale.getDefault()).format(Date(updatedAtMs))
        return when (source) {
            WeatherDataSource.LIVE_ONLINE -> "Live • Updated $t"
            WeatherDataSource.OFFLINE_FORECAST_CACHE -> "Offline • Last updated $t"
            WeatherDataSource.OFFLINE_CLIMATE_MODEL -> "Offline model"
        }
    }
}

class LiveWeatherRepository(
    private val context: Context,
    private val cachedWeatherDao: CachedWeatherDao
) {
    companion object {
        private const val CACHE_FRESH_MS = 20 * 60_000L // 20 min before re-fetching when online
        private const val WEATHER_HOST = "api.open-meteo.com"
        private const val MAX_RESPONSE_BYTES = 512 * 1024 // 512 KB cap
        private const val MAX_FORECAST_SLOTS = 96

        fun locationKey(lat: Double, lon: Double): String =
            String.format(Locale.US, "%.1f_%.1f", lat.coerceIn(-90.0, 90.0), lon.coerceIn(-180.0, 180.0))
    }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentDeviceCity(): WorldCity? = withContext(Dispatchers.IO) {
        if (!hasLocationPermission()) return@withContext null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return@withContext null
        val bestLoc: Location? = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        ).mapNotNull { provider ->
            runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }

        bestLoc ?: return@withContext null
        val lat = bestLoc.latitude
        val lon = bestLoc.longitude

        val address = runCatching {
            @Suppress("DEPRECATION")
            Geocoder(context, Locale.getDefault()).getFromLocation(lat, lon, 1)?.firstOrNull()
        }.getOrNull()
        val resolvedName = address?.let { it.locality ?: it.subAdminArea ?: it.adminArea }
        val countryName = address?.countryName

        val nearest = WorldCitiesData.resolveTappedLocation(lat, lon)
        WorldCity(
            id = "my_location",
            name = resolvedName?.takeIf { it.isNotBlank() } ?: nearest.name,
            country = countryName?.takeIf { it.isNotBlank() } ?: "My Location",
            zoneId = TimeZone.getDefault().id,
            latitude = lat,
            longitude = lon,
            prominence = 1.0f
        )
    }

    /**
     * Fetches 48 hours of hourly forecasts when online and caches them in Room.
     * When offline (or request fails), seamlessly picks the exact cached hourly slot
     * matching targetEpochMillis and flags the exact timestamp when weather was last updated.
     */
    suspend fun fetchOrLoadWeather(
        city: WorldCity,
        targetEpochMillis: Long,
        solarInfo: SolarInfo,
        override: WeatherPreviewOverride = WeatherPreviewOverride.AUTO,
        forceRefresh: Boolean = false
    ): ResolvedWeatherResult = withContext(Dispatchers.IO) {
        if (override != WeatherPreviewOverride.AUTO) {
            return@withContext ResolvedWeatherResult(
                info = OfflineWeatherEngine.estimateWeather(
                    city.latitude, city.longitude, city.zoneId, targetEpochMillis, solarInfo, override
                ),
                source = WeatherDataSource.OFFLINE_CLIMATE_MODEL,
                updatedAtMs = targetEpochMillis
            )
        }

        val key = locationKey(city.latitude, city.longitude)
        val cachedSlots = cachedWeatherDao.getSlotsForLocation(key)
        val newestFetch = cachedSlots.maxOfOrNull { it.fetchedAtMs } ?: 0L
        val cacheAge = System.currentTimeMillis() - newestFetch

        if (isOnline() && (forceRefresh || cachedSlots.isEmpty() || cacheAge > CACHE_FRESH_MS)) {
            val fetched = runCatching { fetchOpenMeteoForecast(city, key) }.getOrNull()
            if (!fetched.isNullOrEmpty()) {
                cachedWeatherDao.clearLocation(key)
                cachedWeatherDao.insertAll(fetched)
                val slot = pickClosestHourSlot(fetched, targetEpochMillis)
                if (slot != null) {
                    return@withContext slotToResult(slot, WeatherDataSource.LIVE_ONLINE)
                }
            }
        }

        // Offline or network failed: serve the exact hourly forecast from our cached snapshot!
        if (cachedSlots.isNotEmpty()) {
            val slot = pickClosestHourSlot(cachedSlots, targetEpochMillis)
            if (slot != null) {
                val src = if (isOnline() && cacheAge <= CACHE_FRESH_MS) {
                    WeatherDataSource.LIVE_ONLINE
                } else {
                    WeatherDataSource.OFFLINE_FORECAST_CACHE
                }
                return@withContext slotToResult(slot, src)
            }
        }

        // Fallback if never fetched before for this coordinate
        ResolvedWeatherResult(
            info = OfflineWeatherEngine.estimateWeather(
                city.latitude, city.longitude, city.zoneId, targetEpochMillis, solarInfo
            ),
            source = WeatherDataSource.OFFLINE_CLIMATE_MODEL,
            updatedAtMs = targetEpochMillis
        )
    }

    private fun pickClosestHourSlot(
        slots: List<CachedWeatherSlotEntity>,
        targetEpochMillis: Long
    ): CachedWeatherSlotEntity? = slots.minByOrNull { abs(it.hourEpochMs - targetEpochMillis) }

    private fun slotToResult(slot: CachedWeatherSlotEntity, source: WeatherDataSource): ResolvedWeatherResult {
        val cond = mapWmoCode(slot.weatherCode, slot.isDay)
        val uv = if (slot.isDay && !cond.isPrecipitating) 5 else 0
        return ResolvedWeatherResult(
            info = WeatherInfo(
                condition = cond,
                temperatureC = slot.tempC,
                feelsLikeC = slot.feelsLikeC,
                humidityPercent = slot.humidityPercent,
                windKmh = slot.windKmh,
                uvIndex = uv,
                isSimulatedPreview = false
            ),
            source = source,
            updatedAtMs = slot.fetchedAtMs,
            sunriseText = slot.sunriseText.takeIf { it.isNotBlank() },
            sunsetText = slot.sunsetText.takeIf { it.isNotBlank() }
        )
    }

    private fun readBoundedBody(inputStream: java.io.InputStream, maxBytes: Int): String? {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val read = inputStream.read(buf)
            if (read == -1) break
            total += read
            if (total > maxBytes) return null
            out.write(buf, 0, read)
        }
        return out.toString(Charsets.UTF_8.name())
    }

    private fun fetchOpenMeteoForecast(city: WorldCity, key: String): List<CachedWeatherSlotEntity> {
        if (!city.latitude.isFinite() || !city.longitude.isFinite()) return emptyList()
        val safeLat = city.latitude.coerceIn(-90.0, 90.0)
        val safeLon = city.longitude.coerceIn(-180.0, 180.0)
        val urlStr = String.format(
            Locale.US,
            "https://$WEATHER_HOST/v1/forecast?latitude=%.4f&longitude=%.4f" +
                "&hourly=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m,is_day" +
                "&daily=sunrise,sunset&timezone=auto&forecast_days=2",
            safeLat, safeLon
        )
        val url = URL(urlStr)
        if (!url.protocol.equals("https", ignoreCase = true) || !url.host.equals(WEATHER_HOST, ignoreCase = true)) {
            return emptyList()
        }
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = false
            connectTimeout = 6000
            readTimeout = 6000
        }
        return try {
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return emptyList()
            val declaredLen = conn.contentLengthLong
            if (declaredLen > MAX_RESPONSE_BYTES) return emptyList()
            val body = conn.inputStream.use { readBoundedBody(it, MAX_RESPONSE_BYTES) } ?: return emptyList()
            val root = JSONObject(body)
            val tzId = root.optString("timezone", city.zoneId)
            val tz = SolarCalculator.resolveTimeZone(tzId, safeLon)
            val isoParser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US).apply { timeZone = tz }
            val dispFmt = SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = tz }

            val daily = root.optJSONObject("daily")
            val riseRaw = daily?.optJSONArray("sunrise")?.optString(0).orEmpty()
            val setRaw = daily?.optJSONArray("sunset")?.optString(0).orEmpty()
            val sunriseTxt = runCatching { isoParser.parse(riseRaw)?.let { dispFmt.format(it) } }.getOrNull().orEmpty()
            val sunsetTxt = runCatching { isoParser.parse(setRaw)?.let { dispFmt.format(it) } }.getOrNull().orEmpty()

            val hourly = root.getJSONObject("hourly")
            val times = hourly.getJSONArray("time")
            val temps = hourly.getJSONArray("temperature_2m")
            val feels = hourly.getJSONArray("apparent_temperature")
            val hums = hourly.getJSONArray("relative_humidity_2m")
            val codes = hourly.getJSONArray("weather_code")
            val winds = hourly.getJSONArray("wind_speed_10m")
            val isDays = hourly.getJSONArray("is_day")

            val slotCount = times.length().coerceAtMost(MAX_FORECAST_SLOTS)
            val fetchNow = System.currentTimeMillis()
            buildList {
                for (i in 0 until slotCount) {
                    val epoch = isoParser.parse(times.getString(i))?.time ?: continue
                    add(
                        CachedWeatherSlotEntity(
                            locationKey = key,
                            locationName = city.name,
                            latitude = safeLat,
                            longitude = safeLon,
                            hourEpochMs = epoch,
                            tempC = temps.getDouble(i).roundToInt(),
                            feelsLikeC = feels.getDouble(i).roundToInt(),
                            humidityPercent = hums.getDouble(i).roundToInt(),
                            windKmh = winds.getDouble(i).roundToInt(),
                            weatherCode = codes.getInt(i),
                            isDay = isDays.getInt(i) == 1,
                            sunriseText = sunriseTxt,
                            sunsetText = sunsetTxt,
                            fetchedAtMs = fetchNow
                        )
                    )
                }
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun mapWmoCode(code: Int, isDay: Boolean): WeatherCondition = when (code) {
        0, 1 -> if (isDay) WeatherCondition.SUNNY else WeatherCondition.CLEAR_NIGHT
        2, 3 -> if (isDay) WeatherCondition.PARTLY_CLOUDY else WeatherCondition.CLOUDY_NIGHT
        45, 48 -> WeatherCondition.FOG
        51, 53, 55, 56, 57, 61, 63, 80, 81 -> WeatherCondition.RAIN
        65, 66, 67, 82, 95, 96, 99 -> WeatherCondition.MONSOON_STORM
        71, 73, 75, 77, 85, 86 -> WeatherCondition.SNOW
        else -> if (isDay) WeatherCondition.PARTLY_CLOUDY else WeatherCondition.CLOUDY_NIGHT
    }
}
