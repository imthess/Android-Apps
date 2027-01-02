package com.example.world

import kotlin.math.cos
import kotlin.math.sqrt

data class WorldCity(
    val id: String,
    val name: String,
    val country: String,
    val zoneId: String,
    val latitude: Double,
    val longitude: Double,
    val prominence: Float = 0.6f // 0..1 drives city light glow brightness
)

data class CityLightPoint(
    val latitude: Double,
    val longitude: Double,
    val intensity: Float // 0.2..1.0
)

object WorldCitiesData {
    val cities: List<WorldCity> = listOf(
        // South Asia (Bangladesh featured prominently!)
        WorldCity("dhaka", "Dhaka", "Bangladesh", "Asia/Dhaka", 23.8103, 90.4125, 1.0f),
        WorldCity("chittagong", "Chittagong", "Bangladesh", "Asia/Dhaka", 22.3569, 91.7832, 0.72f),
        WorldCity("sylhet", "Sylhet", "Bangladesh", "Asia/Dhaka", 24.8949, 91.8687, 0.52f),
        WorldCity("rajshahi", "Rajshahi", "Bangladesh", "Asia/Dhaka", 24.3745, 88.6042, 0.45f),
        WorldCity("kolkata", "Kolkata", "India", "Asia/Kolkata", 22.5726, 88.3639, 0.90f),
        WorldCity("delhi", "New Delhi", "India", "Asia/Kolkata", 28.6139, 77.2090, 0.98f),
        WorldCity("mumbai", "Mumbai", "India", "Asia/Kolkata", 19.0760, 72.8777, 0.96f),
        WorldCity("bengaluru", "Bengaluru", "India", "Asia/Kolkata", 12.9716, 77.5946, 0.85f),
        WorldCity("chennai", "Chennai", "India", "Asia/Kolkata", 13.0827, 80.2707, 0.78f),
        WorldCity("karachi", "Karachi", "Pakistan", "Asia/Karachi", 24.8607, 67.0011, 0.86f),
        WorldCity("lahore", "Lahore", "Pakistan", "Asia/Karachi", 31.5204, 74.3587, 0.78f),
        WorldCity("kathmandu", "Kathmandu", "Nepal", "Asia/Kathmandu", 27.7172, 85.3240, 0.62f),
        WorldCity("colombo", "Colombo", "Sri Lanka", "Asia/Colombo", 6.9271, 79.8612, 0.64f),

        // North America
        WorldCity("new_york", "New York", "United States", "America/New_York", 40.7128, -74.0060, 1.0f),
        WorldCity("los_angeles", "Los Angeles", "United States", "America/Los_Angeles", 34.0522, -118.2437, 0.98f),
        WorldCity("chicago", "Chicago", "United States", "America/Chicago", 41.8781, -87.6298, 0.92f),
        WorldCity("miami", "Miami", "United States", "America/New_York", 25.7617, -80.1918, 0.86f),
        WorldCity("san_francisco", "San Francisco", "United States", "America/Los_Angeles", 37.7749, -122.4194, 0.90f),
        WorldCity("seattle", "Seattle", "United States", "America/Los_Angeles", 47.6062, -122.3321, 0.80f),
        WorldCity("denver", "Denver", "United States", "America/Denver", 39.7392, -104.9903, 0.72f),
        WorldCity("dallas", "Dallas", "United States", "America/Chicago", 32.7767, -96.7970, 0.86f),
        WorldCity("atlanta", "Atlanta", "United States", "America/New_York", 33.7490, -84.3880, 0.82f),
        WorldCity("boston", "Boston", "United States", "America/New_York", 42.3601, -71.0589, 0.84f),
        WorldCity("washington", "Washington D.C.", "United States", "America/New_York", 38.9072, -77.0369, 0.88f),
        WorldCity("toronto", "Toronto", "Canada", "America/Toronto", 43.6532, -79.3832, 0.88f),
        WorldCity("vancouver", "Vancouver", "Canada", "America/Vancouver", 49.2827, -123.1207, 0.74f),
        WorldCity("montreal", "Montreal", "Canada", "America/Toronto", 45.5017, -73.5673, 0.76f),
        WorldCity("mexico_city", "Mexico City", "Mexico", "America/Mexico_City", 19.4326, -99.1332, 0.95f),
        WorldCity("anchorage", "Anchorage", "United States", "America/Anchorage", 61.2181, -149.9003, 0.45f),
        WorldCity("honolulu", "Honolulu", "United States", "Pacific/Honolulu", 21.3069, -157.8583, 0.65f),
        WorldCity("havana", "Havana", "Cuba", "America/Havana", 23.1136, -82.3666, 0.62f),
        WorldCity("panama_city", "Panama City", "Panama", "America/Panama", 8.9824, -79.5199, 0.60f),

        // South America
        WorldCity("sao_paulo", "São Paulo", "Brazil", "America/Sao_Paulo", -23.5505, -46.6333, 0.98f),
        WorldCity("rio", "Rio de Janeiro", "Brazil", "America/Sao_Paulo", -22.9068, -43.1729, 0.90f),
        WorldCity("buenos_aires", "Buenos Aires", "Argentina", "America/Argentina/Buenos_Aires", -34.6037, -58.3816, 0.92f),
        WorldCity("santiago", "Santiago", "Chile", "America/Santiago", -33.4489, -70.6693, 0.80f),
        WorldCity("lima", "Lima", "Peru", "America/Lima", -12.0464, -77.0428, 0.82f),
        WorldCity("bogota", "Bogotá", "Colombia", "America/Bogota", 4.7110, -74.0721, 0.78f),
        WorldCity("caracas", "Caracas", "Venezuela", "America/Caracas", 10.4806, -66.9036, 0.68f),
        WorldCity("manaus", "Manaus", "Brazil", "America/Manaus", -3.1190, -60.0217, 0.55f),

        // Europe
        WorldCity("london", "London", "United Kingdom", "Europe/London", 51.5074, -0.1278, 1.0f),
        WorldCity("paris", "Paris", "France", "Europe/Paris", 48.8566, 2.3522, 0.98f),
        WorldCity("berlin", "Berlin", "Germany", "Europe/Berlin", 52.5200, 13.4050, 0.90f),
        WorldCity("madrid", "Madrid", "Spain", "Europe/Madrid", 40.4168, -3.7038, 0.88f),
        WorldCity("rome", "Rome", "Italy", "Europe/Rome", 41.9028, 12.4964, 0.88f),
        WorldCity("amsterdam", "Amsterdam", "Netherlands", "Europe/Amsterdam", 52.3676, 4.9041, 0.85f),
        WorldCity("moscow", "Moscow", "Russia", "Europe/Moscow", 55.7558, 37.6173, 0.96f),
        WorldCity("istanbul", "Istanbul", "Turkey", "Europe/Istanbul", 41.0082, 28.9784, 0.94f),
        WorldCity("athens", "Athens", "Greece", "Europe/Athens", 37.9838, 23.7275, 0.78f),
        WorldCity("zurich", "Zurich", "Switzerland", "Europe/Zurich", 47.3769, 8.5417, 0.76f),
        WorldCity("vienna", "Vienna", "Austria", "Europe/Vienna", 48.2082, 16.3738, 0.78f),
        WorldCity("stockholm", "Stockholm", "Sweden", "Europe/Stockholm", 59.3293, 18.0686, 0.78f),
        WorldCity("oslo", "Oslo", "Norway", "Europe/Oslo", 59.9139, 10.7522, 0.70f),
        WorldCity("warsaw", "Warsaw", "Poland", "Europe/Warsaw", 52.2297, 21.0122, 0.80f),
        WorldCity("lisbon", "Lisbon", "Portugal", "Europe/Lisbon", 38.7223, -9.1393, 0.76f),
        WorldCity("dublin", "Dublin", "Ireland", "Europe/Dublin", 53.3498, -6.2603, 0.72f),
        WorldCity("reykjavik", "Reykjavik", "Iceland", "Atlantic/Reykjavik", 64.1466, -21.9426, 0.58f),
        WorldCity("kyiv", "Kyiv", "Ukraine", "Europe/Kyiv", 50.4501, 30.5234, 0.80f),

        // Middle East & Africa
        WorldCity("dubai", "Dubai", "UAE", "Asia/Dubai", 25.2048, 55.2708, 0.96f),
        WorldCity("riyadh", "Riyadh", "Saudi Arabia", "Asia/Riyadh", 24.7136, 46.6753, 0.86f),
        WorldCity("doha", "Doha", "Qatar", "Asia/Qatar", 25.2854, 51.5310, 0.78f),
        WorldCity("tehran", "Tehran", "Iran", "Asia/Tehran", 35.6892, 51.3890, 0.88f),
        WorldCity("cairo", "Cairo", "Egypt", "Africa/Cairo", 30.0444, 31.2357, 0.96f),
        WorldCity("casablanca", "Casablanca", "Morocco", "Africa/Casablanca", 33.5731, -7.5898, 0.74f),
        WorldCity("lagos", "Lagos", "Nigeria", "Africa/Lagos", 6.5244, 3.3792, 0.88f),
        WorldCity("nairobi", "Nairobi", "Kenya", "Africa/Nairobi", -1.2921, 36.8219, 0.74f),
        WorldCity("addis_ababa", "Addis Ababa", "Ethiopia", "Africa/Addis_Ababa", 9.0320, 38.7469, 0.68f),
        WorldCity("johannesburg", "Johannesburg", "South Africa", "Africa/Johannesburg", -26.2041, 28.0473, 0.86f),
        WorldCity("cape_town", "Cape Town", "South Africa", "Africa/Johannesburg", -33.9249, 18.4241, 0.76f),
        WorldCity("algiers", "Algiers", "Algeria", "Africa/Algiers", 36.7538, 3.0588, 0.72f),

        // East & Southeast Asia
        WorldCity("tokyo", "Tokyo", "Japan", "Asia/Tokyo", 35.6762, 139.6503, 1.0f),
        WorldCity("osaka", "Osaka", "Japan", "Asia/Tokyo", 34.6937, 135.5023, 0.88f),
        WorldCity("seoul", "Seoul", "South Korea", "Asia/Seoul", 37.5665, 126.9780, 0.96f),
        WorldCity("beijing", "Beijing", "China", "Asia/Shanghai", 39.9042, 116.4074, 0.98f),
        WorldCity("shanghai", "Shanghai", "China", "Asia/Shanghai", 31.2304, 121.4737, 0.98f),
        WorldCity("hong_kong", "Hong Kong", "China", "Asia/Hong_Kong", 22.3193, 114.1694, 0.94f),
        WorldCity("taipei", "Taipei", "Taiwan", "Asia/Taipei", 25.0330, 121.5654, 0.88f),
        WorldCity("chengdu", "Chengdu", "China", "Asia/Shanghai", 30.5728, 104.0668, 0.86f),
        WorldCity("bangkok", "Bangkok", "Thailand", "Asia/Bangkok", 13.7563, 100.5018, 0.92f),
        WorldCity("singapore", "Singapore", "Singapore", "Asia/Singapore", 1.3521, 103.8198, 0.95f),
        WorldCity("kuala_lumpur", "Kuala Lumpur", "Malaysia", "Asia/Kuala_Lumpur", 3.1390, 101.6869, 0.85f),
        WorldCity("jakarta", "Jakarta", "Indonesia", "Asia/Jakarta", -6.2088, 106.8456, 0.94f),
        WorldCity("manila", "Manila", "Philippines", "Asia/Manila", 14.5995, 120.9842, 0.88f),
        WorldCity("ho_chi_minh", "Ho Chi Minh", "Vietnam", "Asia/Ho_Chi_Minh", 10.8231, 106.6297, 0.84f),
        WorldCity("hanoi", "Hanoi", "Vietnam", "Asia/Ho_Chi_Minh", 21.0285, 105.8542, 0.78f),
        WorldCity("yangon", "Yangon", "Myanmar", "Asia/Yangon", 16.8661, 96.1951, 0.68f),
        WorldCity("ulaanbaatar", "Ulaanbaatar", "Mongolia", "Asia/Ulaanbaatar", 47.8864, 106.9057, 0.55f),
        WorldCity("almaty", "Almaty", "Kazakhstan", "Asia/Almaty", 43.2220, 76.8512, 0.62f),

        // Oceania
        WorldCity("sydney", "Sydney", "Australia", "Australia/Sydney", -33.8688, 151.2093, 0.94f),
        WorldCity("melbourne", "Melbourne", "Australia", "Australia/Melbourne", -37.8136, 144.9631, 0.88f),
        WorldCity("brisbane", "Brisbane", "Australia", "Australia/Brisbane", -27.4705, 153.0260, 0.76f),
        WorldCity("perth", "Perth", "Australia", "Australia/Perth", -31.9505, 115.8605, 0.72f),
        WorldCity("auckland", "Auckland", "New Zealand", "Pacific/Auckland", -36.8485, 174.7633, 0.76f),
        WorldCity("suva", "Suva", "Fiji", "Pacific/Fiji", -18.1248, 178.4501, 0.52f)
    )

    /**
     * Secondary glowing urban corridor light points shown across night hemispheres
     * so Earth glows realistically at night like satellite imagery.
     */
    val extraLightClusters: List<CityLightPoint> = buildList {
        // Primary city lights automatically included
        cities.forEach { add(CityLightPoint(it.latitude, it.longitude, it.prominence)) }
        // US East Coast / Midwest glow
        val corridors = listOf(
            // Northeast US
            40.0 to -75.2, 41.3 to -72.9, 39.3 to -76.6, 37.5 to -77.4, 35.8 to -78.6,
            35.2 to -80.8, 32.8 to -79.9, 28.5 to -81.4, 27.9 to -82.5, 42.9 to -78.8,
            40.4 to -80.0, 39.9 to -83.0, 42.3 to -83.0, 39.7 to -86.2, 38.6 to -90.2,
            44.9 to -93.3, 39.1 to -94.6, 29.7 to -95.4, 30.3 to -97.7, 36.2 to -86.8,
            // California / US West
            32.7 to -117.2, 36.7 to -119.8, 38.6 to -121.5, 45.5 to -122.7, 36.2 to -115.1,
            33.4 to -112.1, 40.8 to -111.9,
            // Europe corridor
            53.5 to -2.2, 55.9 to -3.2, 50.8 to 4.4, 51.2 to 6.8, 50.1 to 8.7, 48.1 to 11.6,
            53.5 to 10.0, 45.5 to 9.2, 44.4 to 11.3, 45.8 to 4.8, 43.3 to 5.4, 41.4 to 2.2,
            37.4 to -5.9, 39.5 to -0.4, 41.1 to -8.6, 50.1 to 14.4, 47.5 to 19.0, 44.4 to 26.1,
            55.7 to 12.6, 60.2 to 24.9, 59.9 to 30.3, 40.8 to 14.3, 38.1 to 13.4,
            // Nile & Middle East
            31.2 to 29.9, 27.2 to 31.2, 25.7 to 32.6, 24.1 to 32.9, 31.9 to 35.9, 33.9 to 35.5,
            33.3 to 44.4, 29.4 to 47.9, 26.2 to 50.6, 24.5 to 54.4, 21.5 to 39.2,
            // South Asia Ganges / Bangladesh / India
            26.8 to 80.9, 25.6 to 85.1, 24.4 to 88.6, 23.0 to 89.5, 22.8 to 90.4, 25.1 to 90.9,
            23.2 to 77.4, 21.1 to 79.1, 23.0 to 72.6, 18.5 to 73.9, 17.4 to 78.5, 9.9 to 76.3,
            26.9 to 75.8, 30.7 to 76.8, 33.7 to 73.1, 31.6 to 74.9,
            // East China / Korea / Japan
            39.1 to 117.2, 36.7 to 117.0, 34.7 to 113.6, 32.1 to 118.8, 30.3 to 120.2, 30.6 to 114.3,
            23.1 to 113.3, 22.5 to 114.1, 29.6 to 106.5, 34.3 to 108.9, 41.8 to 123.4, 43.9 to 125.3,
            45.8 to 126.5, 35.2 to 129.1, 35.2 to 136.9, 33.6 to 130.4, 43.1 to 141.3, 38.3 to 140.9,
            // SE Asia
            18.8 to 99.0, 3.6 to 98.7, -6.9 to 107.6, -7.3 to 112.7, -8.7 to 115.2, 10.3 to 123.9,
            // South America
            -19.9 to -43.9, -15.8 to -47.9, -12.9 to -38.5, -8.1 to -34.9, -30.0 to -51.2,
            -34.9 to -56.2, -31.4 to -64.2, -32.9 to -68.8, 6.2 to -75.6, 3.5 to -76.5,
            // Africa
            9.1 to 7.5, 11.9 to 8.5, 5.6 to -0.2, 5.3 to -4.0, 14.7 to -17.5, -4.3 to 15.3,
            -8.8 to 13.2, -25.9 to 32.6, -29.9 to 31.0, -33.9 to 25.6,
            // Australia / NZ
            -34.9 to 138.6, -32.9 to 151.8, -35.3 to 149.1, -41.3 to 174.8
        )
        corridors.forEachIndexed { idx, (lat, lon) ->
            add(CityLightPoint(lat, lon, 0.34f + (idx % 5) * 0.08f))
        }
    }

    /**
     * Resolves a tapped (lat, lon) point on the map to either the nearest known city
     * (within ~9° great-circle-ish distance) or creates an exact coordinate-based location.
     */
    fun resolveTappedLocation(lat: Double, lon: Double): WorldCity {
        val clampedLat = lat.coerceIn(-80.0, 80.0)
        val clampedLon = lon.coerceIn(-180.0, 180.0)
        var bestCity: WorldCity? = null
        var bestDist = Double.MAX_VALUE
        val cosLat = cos(Math.toRadians(clampedLat)).coerceAtLeast(0.25)

        for (city in cities) {
            val dLat = city.latitude - clampedLat
            var dLon = city.longitude - clampedLon
            if (dLon > 180) dLon -= 360
            if (dLon < -180) dLon += 360
            val dist = sqrt(dLat * dLat + (dLon * cosLat) * (dLon * cosLat))
            if (dist < bestDist) {
                bestDist = dist
                bestCity = city
            }
        }

        if (bestCity != null && bestDist <= 10.5) {
            return bestCity
        }

        val tz = SolarCalculator.resolveTimeZone("", clampedLon)
        val coordId = "coord_${clampedLat.toInt()}_${clampedLon.toInt()}"
        val oceanOrRegion = inferRegionName(clampedLat, clampedLon)
        return WorldCity(
            id = coordId,
            name = oceanOrRegion,
            country = OfflineWeatherEngine.formatCoordinates(clampedLat, clampedLon),
            zoneId = tz.id,
            latitude = clampedLat,
            longitude = clampedLon,
            prominence = 0.5f
        )
    }

    private fun inferRegionName(lat: Double, lon: Double): String = when {
        lat < -60 -> "Antarctic Region"
        lat > 68 -> "Arctic Region"
        lon in -65.0..-12.0 && lat in -45.0..60.0 -> "Atlantic Ocean"
        lon in 42.0..112.0 && lat in -45.0..10.0 -> "Indian Ocean"
        lon > 140.0 || lon < -118.0 -> "Pacific Ocean"
        lat in 15.0..34.0 && lon in -12.0..36.0 -> "Sahara Region"
        lat in -12.0..6.0 && lon in -72.0..-50.0 -> "Amazon Basin"
        lat in 48.0..70.0 && lon in 60.0..160.0 -> "Siberia"
        else -> "Global Point"
    }
}
