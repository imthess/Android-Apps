package com.example.world

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class NasaWeatherOverlay(
    val bitmap: Bitmap,
    val fetchedAtMs: Long,
    val isLive: Boolean
)

/**
 * Fetches free, keyless global satellite precipitation radar imagery from NASA GIBS
 * (GPM IMERG Precipitation Rate, EPSG:4326 equirectangular transparent PNG) and caches
 * it locally so the 3D globe works seamlessly offline too.
 */
object NasaEarthRepository {
    private const val NASA_HOST = "gibs.earthdata.nasa.gov"
    private const val CACHE_FILE = "nasa_imerg_precip_v1.png"
    private const val CACHE_TTL_MS = 3 * 60 * 60_000L // 3 hours
    private const val MAX_BYTES = 1_500_000 // 1.5 MB cap
    private const val MAX_WIDTH = 2048
    private const val MAX_HEIGHT = 1024
    private const val IMERG_URL =
        "https://$NASA_HOST/wms/epsg4326/best/wms.cgi" +
            "?SERVICE=WMS&VERSION=1.1.1&REQUEST=GetMap" +
            "&LAYERS=IMERG_Precipitation_Rate" +
            "&SRS=EPSG:4326&BBOX=-180,-90,180,90" +
            "&WIDTH=720&HEIGHT=360&FORMAT=image/png&TRANSPARENT=true"

    suspend fun loadGlobalPrecipitation(
        context: Context,
        forceRefresh: Boolean = false
    ): NasaWeatherOverlay? = withContext(Dispatchers.IO) {
        val cacheFile = File(context.filesDir, CACHE_FILE)
        val now = System.currentTimeMillis()
        val cacheSizeOk = cacheFile.exists() && cacheFile.length() in 101L..MAX_BYTES.toLong()
        val cacheFresh = cacheSizeOk && (now - cacheFile.lastModified()) < CACHE_TTL_MS

        if (!forceRefresh && cacheFresh) {
            val cached = runCatching { decodeBoundedPngFile(cacheFile) }.getOrNull()
            if (cached != null) {
                return@withContext NasaWeatherOverlay(
                    bitmap = cached,
                    fetchedAtMs = cacheFile.lastModified(),
                    isLive = true
                )
            }
        }

        val fetchedBytes = runCatching { downloadBounded(IMERG_URL) }.getOrNull()
        if (fetchedBytes != null && fetchedBytes.size > 100) {
            val bmp = runCatching { decodeBoundedPngBytes(fetchedBytes) }.getOrNull()
            if (bmp != null) {
                runCatching { cacheFile.writeBytes(fetchedBytes) }
                return@withContext NasaWeatherOverlay(
                    bitmap = bmp,
                    fetchedAtMs = now,
                    isLive = true
                )
            }
        }

        // Fall back to stale cache if offline
        if (cacheSizeOk) {
            val cached = runCatching { decodeBoundedPngFile(cacheFile) }.getOrNull()
            if (cached != null) {
                return@withContext NasaWeatherOverlay(
                    bitmap = cached,
                    fetchedAtMs = cacheFile.lastModified(),
                    isLive = false
                )
            }
        }
        null
    }

    private fun decodeBoundedPngBytes(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth !in 1..MAX_WIDTH || bounds.outHeight !in 1..MAX_HEIGHT) return null
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    private fun decodeBoundedPngFile(file: File): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth !in 1..MAX_WIDTH || bounds.outHeight !in 1..MAX_HEIGHT) return null
        return BitmapFactory.decodeFile(file.absolutePath)
    }

    private fun downloadBounded(urlStr: String): ByteArray? {
        val url = URL(urlStr)
        if (!url.protocol.equals("https", ignoreCase = true) ||
            !url.host.equals(NASA_HOST, ignoreCase = true)
        ) {
            return null
        }
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = false
            connectTimeout = 7000
            readTimeout = 9000
        }
        return try {
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
            val contentType = conn.contentType.orEmpty().lowercase()
            if (!contentType.contains("image/png")) return null
            if (conn.contentLengthLong > MAX_BYTES) return null
            conn.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read == -1) break
                    total += read
                    if (total > MAX_BYTES) return null
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
        } finally {
            conn.disconnect()
        }
    }
}
