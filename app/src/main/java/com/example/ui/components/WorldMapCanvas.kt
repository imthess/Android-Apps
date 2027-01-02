package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CelestialCyan
import com.example.ui.theme.SolarAmber
import com.example.world.NasaEarthRepository
import com.example.world.SolarCalculator
import com.example.world.SubsolarPoint
import com.example.world.WeatherCondition
import com.example.world.WorldCitiesData
import com.example.world.WorldCity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private const val DEG_TO_RAD = PI / 180.0
private const val RAD_TO_DEG = 180.0 / PI
private const val GLOBE_BMP_SIZE = 256
private const val MOON_BMP_SIZE = 88
private const val SYNODIC_MONTH_MS = 29.530588853 * 86_400_000.0
private const val REF_NEW_MOON_MS = 947_182_440_000.0 // 2000-01-06T18:14:00Z
private const val INV_TWO_PI = (1.0 / (2.0 * PI)).toFloat()
private const val INV_PI = (1.0 / PI).toFloat()

private data class GlobePoint(
    val x: Float,
    val y: Float,
    val cosC: Double
)

private data class StarSpec(
    val xFrac: Float,
    val yFrac: Float,
    val radiusPx: Float,
    val tint: Color,
    val phaseOffset: Float
)

private val SPACE_STARS: List<StarSpec> = buildList {
    var seed = 2027L
    fun nextRand(): Float {
        seed = (seed * 6364136223846793005L + 1442695040888963407L) and 0x7FFFFFFFFFFFFFFFL
        return ((seed shr 16) % 10_000L) / 10_000f
    }
    repeat(130) {
        val tintPick = nextRand()
        val color = when {
            tintPick < 0.16f -> Color(0xFFBFDBFE)
            tintPick < 0.28f -> Color(0xFFFEF3C7)
            else -> Color(0xFFFFFFFF)
        }
        val size = when {
            nextRand() > 0.92f -> 1.9f
            nextRand() > 0.56f -> 1.25f
            else -> 0.8f
        }
        add(
            StarSpec(
                xFrac = nextRand(),
                yFrac = nextRand(),
                radiusPx = size,
                tint = color,
                phaseOffset = nextRand() * 6.283f
            )
        )
    }
}

private class TextureBuffer(
    val width: Int,
    val height: Int,
    val pixels: IntArray
) {
    companion object {
        fun fromBitmap(bmp: Bitmap): TextureBuffer {
            val w = bmp.width
            val h = bmp.height
            val px = IntArray(w * h)
            bmp.getPixels(px, 0, w, 0, 0, w, h)
            return TextureBuffer(w, h, px)
        }

        fun fromResource(context: Context, resId: Int): TextureBuffer? {
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inScaled = false
            }
            val bmp = BitmapFactory.decodeResource(context.resources, resId, opts) ?: return null
            val out = fromBitmap(bmp)
            bmp.recycle()
            return out
        }
    }
}

private object NasaTextureCache {
    @Volatile var day: TextureBuffer? = null
    @Volatile var night: TextureBuffer? = null
    @Volatile var moon: TextureBuffer? = null

    fun getCached(): Triple<TextureBuffer, TextureBuffer, TextureBuffer>? {
        val d = day ?: return null
        val n = night ?: return null
        val m = moon ?: return null
        return Triple(d, n, m)
    }

    fun loadBlocking(context: Context): Triple<TextureBuffer, TextureBuffer, TextureBuffer> {
        val d = day ?: (TextureBuffer.fromResource(context, R.drawable.earth_day_nasa)
            ?: TextureBuffer(2, 2, IntArray(4) { 0xFF0A4D7A.toInt() })).also { day = it }
        val n = night ?: (TextureBuffer.fromResource(context, R.drawable.earth_night_nasa)
            ?: TextureBuffer(2, 2, IntArray(4) { 0xFF020612.toInt() })).also { night = it }
        val m = moon ?: (TextureBuffer.fromResource(context, R.drawable.moon_nasa)
            ?: TextureBuffer(2, 2, IntArray(4) { 0xFFBFC5CE.toInt() })).also { moon = it }
        return Triple(d, n, m)
    }
}

private class NasaGlobeRenderer(
    private val dayTex: TextureBuffer,
    private val nightTex: TextureBuffer,
    private val moonTex: TextureBuffer
) {
    val earthBitmap: Bitmap = Bitmap.createBitmap(GLOBE_BMP_SIZE, GLOBE_BMP_SIZE, Bitmap.Config.ARGB_8888)
    private val earthPixels = IntArray(GLOBE_BMP_SIZE * GLOBE_BMP_SIZE)

    val moonBitmap: Bitmap = Bitmap.createBitmap(MOON_BMP_SIZE, MOON_BMP_SIZE, Bitmap.Config.ARGB_8888)
    private val moonPixels = IntArray(MOON_BMP_SIZE * MOON_BMP_SIZE)

    @Volatile private var precipTex: TextureBuffer? = null
    @Volatile private var precipVersion = 0
    private var lastEarthKey = Long.MIN_VALUE
    private var lastMoonKey = Int.MIN_VALUE

    fun setPrecipitationOverlay(bmp: Bitmap?) {
        precipTex = bmp?.let { TextureBuffer.fromBitmap(it) }
        precipVersion++
        lastEarthKey = Long.MIN_VALUE
    }

    /**
     * Ray-casts a true 3D orthographic Earth sphere sampling NASA Blue Marble (Day),
     * NASA VIIRS Black Marble (Night city lights), and live NASA GPM IMERG global
     * precipitation data, with physically based Lambertian + Rayleigh Fresnel + ocean
     * specular + warm golden twilight terminator shading.
     */
    fun renderEarth(
        viewLatDeg: Double,
        viewLonDeg: Double,
        subsolar: SubsolarPoint
    ): Bitmap {
        val k1 = (viewLatDeg * 3.0).roundToInt().toLong() and 0x7FFFL
        val k2 = (viewLonDeg * 3.0).roundToInt().toLong() and 0x7FFFL
        val k3 = (subsolar.latitude * 2.0).roundToInt().toLong() and 0xFFFL
        val k4 = (subsolar.longitude * 2.0).roundToInt().toLong() and 0xFFFL
        val k5 = (precipVersion.toLong() and 0xFFL)
        val key = (k1 shl 48) or (k2 shl 32) or (k3 shl 20) or (k4 shl 8) or k5
        if (key == lastEarthKey) return earthBitmap
        lastEarthKey = key

        val phi0 = viewLatDeg * DEG_TO_RAD
        val lam0 = viewLonDeg * DEG_TO_RAD
        val sinPhi0 = sin(phi0).toFloat()
        val cosPhi0 = cos(phi0).toFloat()
        val lam0F = lam0.toFloat()

        // Sun unit vector in camera frame (+x right, +y up, +z toward camera)
        val sunPhi = subsolar.latitude * DEG_TO_RAD
        val dSunLam = subsolar.longitude * DEG_TO_RAD - lam0
        val sx = (cos(sunPhi) * sin(dSunLam)).toFloat()
        val sy = (cosPhi0 * sin(sunPhi) - sinPhi0 * cos(sunPhi) * cos(dSunLam)).toFloat()
        val sz = (sinPhi0 * sin(sunPhi) + cosPhi0 * cos(sunPhi) * cos(dSunLam)).toFloat()

        val dayW = dayTex.width
        val dayH = dayTex.height
        val dayPx = dayTex.pixels
        val dayHm1 = dayH - 1

        val nightW = nightTex.width
        val nightH = nightTex.height
        val nightPx = nightTex.pixels
        val nightHm1 = nightH - 1

        val pTex = precipTex
        val pW = pTex?.width ?: 0
        val pH = pTex?.height ?: 0
        val pPx = pTex?.pixels
        val pHm1 = (pH - 1).coerceAtLeast(0)

        val n = GLOBE_BMP_SIZE
        val invHalf = 2f / n
        val piF = PI.toFloat()
        val twoPiF = (2.0 * PI).toFloat()

        for (py in 0 until n) {
            val uy = -(py * invHalf + invHalf * 0.5f - 1f)
            val uy2 = uy * uy
            val uyCosPhi0 = uy * cosPhi0
            val uySinPhi0 = uy * sinPhi0
            val rowOff = py * n

            for (px in 0 until n) {
                val ux = px * invHalf + invHalf * 0.5f - 1f
                val r2 = ux * ux + uy2
                if (r2 > 1f) {
                    earthPixels[rowOff + px] = 0
                    continue
                }
                val uz = sqrt((1f - r2).coerceAtLeast(0f))

                // Exact inverse orthographic rotation from camera frame -> (lat, lon)
                val sinLat = (uz * sinPhi0 + uyCosPhi0).coerceIn(-1f, 1f)
                val lat = asin(sinLat)
                val lon = lam0F + atan2(ux, uz * cosPhi0 - uySinPhi0)

                // Wrap lon to [0, 2π) and map to equirectangular [u, v]
                var u = (lon + piF) * INV_TWO_PI
                u -= kotlin.math.floor(u)
                val v = (piF * 0.5f - lat) * INV_PI

                val txD = (u * dayW).toInt().coerceIn(0, dayW - 1)
                val tyD = (v * dayHm1).toInt().coerceIn(0, dayHm1)
                val dc = dayPx[tyD * dayW + txD]
                var dR = ((dc shr 16) and 0xFF).toFloat()
                var dG = ((dc shr 8) and 0xFF).toFloat()
                var dB = (dc and 0xFF).toFloat()

                // Slight natural ocean richness so NASA deep bathymetry reads like Google Earth
                val isOcean = dB > dR * 1.18f && dB > dG * 1.02f && dB > 38f
                if (isOcean) {
                    dR *= 0.85f
                    dG = (dG * 1.08f + 10f).coerceAtMost(255f)
                    dB = (dB * 1.24f + 22f).coerceAtMost(255f)
                }

                // Sample NASA VIIRS Black Marble night lights
                val txN = (u * nightW).toInt().coerceIn(0, nightW - 1)
                val tyN = (v * nightHm1).toInt().coerceIn(0, nightHm1)
                val nc = nightPx[tyN * nightW + txN]
                val nR = ((nc shr 16) and 0xFF).toFloat()
                val nG = ((nc shr 8) and 0xFF).toFloat()
                val nB = (nc and 0xFF).toFloat()

                // Physically based solar lighting (Lambertian + atmospheric terminator)
                val ndotl = ux * sx + uy * sy + uz * sz
                val dayWeight = ((ndotl + 0.14f) / 0.36f).coerceIn(0f, 1f)
                val smoothDay = dayWeight * dayWeight * (3f - 2f * dayWeight)
                val diffuse = 0.28f + 0.84f * ndotl.coerceIn(0f, 1f)

                var litR = dR * diffuse
                var litG = dG * diffuse
                var litB = dB * diffuse

                // Subtle ocean sun-glint specular reflection
                if (isOcean && ndotl > 0.15f) {
                    // Half-vector approximation toward camera (0, 0, 1)
                    val hx = sx
                    val hy = sy
                    val hz = sz + 1f
                    val hLen = sqrt(hx * hx + hy * hy + hz * hz).coerceAtLeast(1e-4f)
                    val ndoth = ((ux * hx + uy * hy + uz * hz) / hLen).coerceAtLeast(0f)
                    val spec = ndoth.pow(20f) * 0.42f * smoothDay
                    litR += spec * 255f
                    litG += spec * 246f
                    litB += spec * 220f
                }

                // Boost real VIIRS city lights warmly on the night side
                val nightLum = (nR * 0.3f + nG * 0.59f + nB * 0.11f)
                val cityGlow = if (nightLum > 26f) ((nightLum - 26f) / 170f).coerceIn(0f, 1f) else 0f
                val darkR = nR * 0.65f + cityGlow * 185f + dR * 0.08f
                val darkG = nG * 0.60f + cityGlow * 150f + dG * 0.09f
                val darkB = nB * 0.80f + cityGlow * 75f + dB * 0.16f + 6f

                var outR = darkR * (1f - smoothDay) + litR * smoothDay
                var outG = darkG * (1f - smoothDay) + litG * smoothDay
                var outB = darkB * (1f - smoothDay) + litB * smoothDay

                // Overlay real live NASA GPM IMERG global precipitation radar when available!
                if (pPx != null && pW > 0 && pH > 0) {
                    val txP = (u * pW).toInt().coerceIn(0, pW - 1)
                    val tyP = (v * pHm1).toInt().coerceIn(0, pHm1)
                    val pc = pPx[tyP * pW + txP]
                    val pA = ((pc ushr 24) and 0xFF) / 255f
                    if (pA > 0.15f) {
                        val pR = ((pc shr 16) and 0xFF).toFloat()
                        val pG = ((pc shr 8) and 0xFF).toFloat()
                        val pB = (pc and 0xFF).toFloat()
                        // Soft natural cloud-like blend tinted with real precipitation intensity
                        val blend = (pA * (0.28f + 0.34f * smoothDay)).coerceIn(0f, 0.58f)
                        val stormBright = (0.35f + 0.65f * smoothDay)
                        outR = outR * (1f - blend) + (pR * 0.55f + 100f) * stormBright * blend
                        outG = outG * (1f - blend) + (pG * 0.60f + 98f) * stormBright * blend
                        outB = outB * (1f - blend) + (pB * 0.60f + 115f) * stormBright * blend
                    }
                }

                // Golden-amber atmospheric sunset scattering along the exact twilight terminator
                val twiDist = abs(ndotl + 0.01f) / 0.13f
                if (twiDist < 1f) {
                    val twi = (1f - twiDist) * (1f - twiDist) * 0.24f
                    outR = outR * (1f - twi) + 255f * twi
                    outG = outG * (1f - twi) + 138f * twi
                    outB = outB * (1f - twi) + 52f * twi
                }

                // Rayleigh atmospheric Fresnel sky-blue rim along the curved horizon limb
                val rim = (1f - uz).coerceIn(0f, 1f).pow(2.5f)
                val rimLight = (0.22f + 0.78f * smoothDay)
                val rimAlpha = (rim * 0.72f * rimLight).coerceIn(0f, 0.85f)
                outR = outR * (1f - rimAlpha) + 92f * rimAlpha
                outG = outG * (1f - rimAlpha) + 188f * rimAlpha
                outB = outB * (1f - rimAlpha) + 255f * rimAlpha

                // Anti-aliased edge alpha along r = 1.0 circle boundary
                val edgeAlpha = if (r2 > 0.965f) {
                    ((1f - r2) / 0.035f).coerceIn(0f, 1f)
                } else {
                    1f
                }
                val ai = (edgeAlpha * 255f).roundToInt().coerceIn(0, 255)
                val ri = outR.roundToInt().coerceIn(0, 255)
                val gi = outG.roundToInt().coerceIn(0, 255)
                val bi = outB.roundToInt().coerceIn(0, 255)
                earthPixels[rowOff + px] = (ai shl 24) or (ri shl 16) or (gi shl 8) or bi
            }
        }
        earthBitmap.setPixels(earthPixels, 0, n, 0, 0, n, n)
        return earthBitmap
    }

    /**
     * Ray-casts the real NASA LRO Lunar Reconnaissance Orbiter texture onto a 3D sphere
     * with physically accurate astronomical solar phase lighting for [epochMillis].
     */
    fun renderMoon(epochMillis: Long): Bitmap {
        val rawPhase = ((epochMillis - REF_NEW_MOON_MS) % SYNODIC_MONTH_MS) / SYNODIC_MONTH_MS
        val phase = if (rawPhase < 0.0) rawPhase + 1.0 else rawPhase
        val phaseKey = (phase * 360.0).roundToInt()
        if (phaseKey == lastMoonKey) return moonBitmap
        lastMoonKey = phaseKey

        val phaseAngle = phase * 2.0 * PI
        val lx = sin(phaseAngle).toFloat()
        val ly = 0.12f
        val lz = -cos(phaseAngle).toFloat()
        val lLen = sqrt(lx * lx + ly * ly + lz * lz).coerceAtLeast(1e-4f)
        val slx = lx / lLen
        val sly = ly / lLen
        val slz = lz / lLen

        val mW = moonTex.width
        val mH = moonTex.height
        val mPx = moonTex.pixels
        val mHm1 = mH - 1
        val n = MOON_BMP_SIZE
        val invHalf = 2f / n
        val piF = PI.toFloat()

        for (py in 0 until n) {
            val uy = -(py * invHalf + invHalf * 0.5f - 1f)
            val uy2 = uy * uy
            val rowOff = py * n
            for (px in 0 until n) {
                val ux = px * invHalf + invHalf * 0.5f - 1f
                val r2 = ux * ux + uy2
                if (r2 > 1f) {
                    moonPixels[rowOff + px] = 0
                    continue
                }
                val uz = sqrt((1f - r2).coerceAtLeast(0f))
                val lat = asin(uy.coerceIn(-1f, 1f))
                val lon = atan2(ux, uz) // Center Earth-facing near side (lon = 0) of NASA LRO map
                var u = (lon + piF) * INV_TWO_PI
                u -= kotlin.math.floor(u)
                val v = (piF * 0.5f - lat) * INV_PI

                val tx = (u * mW).toInt().coerceIn(0, mW - 1)
                val ty = (v * mHm1).toInt().coerceIn(0, mHm1)
                val mc = mPx[ty * mW + tx]
                val mR = ((mc shr 16) and 0xFF).toFloat()
                val mG = ((mc shr 8) and 0xFF).toFloat()
                val mB = (mc and 0xFF).toFloat()

                // Lommel-Seeliger-like crisp lunar shading (bright full disk, dramatic terminator craters)
                val ndotl = ux * slx + uy * sly + uz * slz
                val lit = (ndotl + 0.04f).coerceAtLeast(0f)
                val brightness = 0.055f + 1.08f * lit.pow(0.72f)
                val edgeAlpha = if (r2 > 0.92f) ((1f - r2) / 0.08f).coerceIn(0f, 1f) else 1f

                val ai = (edgeAlpha * 255f).roundToInt().coerceIn(0, 255)
                val ri = (mR * brightness).roundToInt().coerceIn(0, 255)
                val gi = (mG * brightness).roundToInt().coerceIn(0, 255)
                val bi = (mB * brightness * 1.03f).roundToInt().coerceIn(0, 255)
                moonPixels[rowOff + px] = (ai shl 24) or (ri shl 16) or (gi shl 8) or bi
            }
        }
        moonBitmap.setPixels(moonPixels, 0, n, 0, 0, n, n)
        return moonBitmap
    }
}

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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val textMeasurer = rememberTextMeasurer()

    var renderer by remember {
        mutableStateOf(
            NasaTextureCache.getCached()?.let { (d, n, m) -> NasaGlobeRenderer(d, n, m) }
        )
    }

    var hasLiveNasaWeather by remember { mutableStateOf(false) }

    // Decode NASA textures off the main thread once and cache in memory, then fetch live precipitation overlay
    LaunchedEffect(context) {
        val appCtx = context.applicationContext
        val activeRenderer = renderer ?: withContext(Dispatchers.IO) {
            val (d, n, m) = NasaTextureCache.loadBlocking(appCtx)
            NasaGlobeRenderer(d, n, m)
        }.also { renderer = it }
        val overlay = NasaEarthRepository.loadGlobalPrecipitation(appCtx)
        if (overlay != null) {
            withContext(Dispatchers.Default) {
                activeRenderer.setPrecipitationOverlay(overlay.bitmap)
            }
            hasLiveNasaWeather = true
        }
    }

    var viewLat by remember { mutableDoubleStateOf(selectedCity.latitude.coerceIn(-62.0, 62.0)) }
    var viewLon by remember { mutableDoubleStateOf(selectedCity.longitude) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val lonAnim = remember { Animatable(selectedCity.longitude.toFloat()) }
    val latAnim = remember { Animatable(selectedCity.latitude.toFloat()) }

    val subsolar = remember(epochMillis / 30_000L) {
        SolarCalculator.getSubsolarPoint(epochMillis)
    }

    // Smoothly rotate the 3D NASA globe to center on the newly chosen city or on Reset View
    LaunchedEffect(selectedCity.id, zoomResetTrigger) {
        val targetLat = selectedCity.latitude.coerceIn(-62.0, 62.0).toFloat()
        val targetLon = shortestAngleTarget(viewLon, selectedCity.longitude).toFloat()
        launch {
            lonAnim.snapTo(viewLon.toFloat())
            lonAnim.animateTo(
                targetValue = targetLon,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)
            ) {
                viewLon = normalizeLon(value.toDouble())
            }
        }
        launch {
            latAnim.snapTo(viewLat.toFloat())
            latAnim.animateTo(
                targetValue = targetLat,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)
            ) {
                viewLat = value.toDouble().coerceIn(-72.0, 72.0)
            }
        }
        if (zoomResetTrigger > 0) {
            zoomScale = 1f
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "nasa_globe_anim")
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
    val starTwinkle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = infiniteRepeatable(
            animation = tween(8_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "star_twinkle"
    )

    Box(
        modifier = modifier
            .background(Color(0xFF010308))
            .onSizeChanged { canvasSize = it }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val minDim = min(size.width, size.height).toFloat().coerceAtLeast(1f)
                    val radius = (minDim * 0.41f * zoomScale).coerceAtLeast(40f)
                    if (zoom != 1f) {
                        zoomScale = (zoomScale * zoom).coerceIn(0.95f, 3.0f)
                    }
                    if (pan.x != 0f || pan.y != 0f) {
                        scope.launch {
                            lonAnim.stop()
                            latAnim.stop()
                        }
                        val degPerPx = (180.0 / PI) / radius
                        viewLon = normalizeLon(viewLon - pan.x * degPerPx)
                        viewLat = (viewLat + pan.y * degPerPx).coerceIn(-72.0, 72.0)
                    }
                }
            }
            .pointerInput(canvasSize) {
                detectTapGestures { tap ->
                    if (canvasSize.width == 0 || canvasSize.height == 0) return@detectTapGestures
                    val w = canvasSize.width.toFloat()
                    val h = canvasSize.height.toFloat()
                    val cx = w * 0.54f
                    val cy = h * 0.52f
                    val radius = min(w, h) * 0.41f * zoomScale
                    val latLon = unprojectFromGlobe(tap.x, tap.y, viewLat, viewLon, cx, cy, radius)
                    if (latLon != null) {
                        onLocationTapped(latLon.first, latLon.second)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val minDim = min(w, h)
            val cx = w * 0.54f
            val cy = h * 0.52f
            val radius = minDim * 0.41f * zoomScale

            // 1. Deep Space Cosmic Backdrop & Twinkling Stars
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF0A1A38), Color(0xFF030712), Color(0xFF010205)),
                    center = Offset(cx, cy),
                    radius = w * 0.85f
                )
            )
            SPACE_STARS.forEach { star ->
                val sx = star.xFrac * w
                val sy = star.yFrac * h
                val twinkle = 0.42f + 0.58f * ((sin(starTwinkle + star.phaseOffset) + 1f) * 0.5f)
                drawCircle(
                    color = star.tint.copy(alpha = twinkle * 0.85f),
                    radius = star.radiusPx,
                    center = Offset(sx, sy)
                )
            }

            // 2. Real 3D NASA LRO Moon with Live Astronomical Phase
            val moonR = (minDim * 0.088f).coerceIn(15f, 32f)
            val maxSafeMoonX = (cx - radius - moonR - 14f).coerceAtLeast(moonR + 10f)
            val moonCx = (w * 0.135f).coerceIn(moonR + 10f, maxSafeMoonX)
            val moonCy = h * 0.40f
            if (zoomScale < 1.6f && moonCx + moonR < cx - radius + 6f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFCBD5E1).copy(alpha = 0.22f),
                            Color(0xFF64748B).copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        center = Offset(moonCx, moonCy),
                        radius = moonR * 1.95f
                    ),
                    radius = moonR * 1.95f,
                    center = Offset(moonCx, moonCy)
                )
                val activeRenderer = renderer
                if (activeRenderer != null) {
                    val moonBmp = activeRenderer.renderMoon(epochMillis)
                    drawImage(
                        image = moonBmp.asImageBitmap(),
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(MOON_BMP_SIZE, MOON_BMP_SIZE),
                        dstOffset = IntOffset((moonCx - moonR).roundToInt(), (moonCy - moonR).roundToInt()),
                        dstSize = IntSize((moonR * 2f).roundToInt(), (moonR * 2f).roundToInt()),
                        filterQuality = FilterQuality.Medium
                    )
                }
            }

            // 3. Outer Blue-Marble Atmospheric Rayleigh Scattering Halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF38BDF8).copy(alpha = 0.50f),
                        Color(0xFF1D4ED8).copy(alpha = 0.24f),
                        Color(0xFF0EA5E9).copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = radius * 1.24f
                ),
                radius = radius * 1.24f,
                center = Offset(cx, cy)
            )

            // 4. Photorealistic Ray-Traced 3D NASA Earth (Blue Marble + Black Marble + Live NASA GPM Weather)
            // Touch hasLiveNasaWeather so Canvas invalidates immediately when live NASA radar arrives
            val activeEarthRenderer = renderer
            val showRadar = hasLiveNasaWeather
            if (activeEarthRenderer != null && (showRadar || !showRadar)) {
                val earthBmp = activeEarthRenderer.renderEarth(viewLat, viewLon, subsolar)
                drawImage(
                    image = earthBmp.asImageBitmap(),
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(GLOBE_BMP_SIZE, GLOBE_BMP_SIZE),
                    dstOffset = IntOffset((cx - radius).roundToInt(), (cy - radius).roundToInt()),
                    dstSize = IntSize((radius * 2f).roundToInt(), (radius * 2f).roundToInt()),
                    filterQuality = FilterQuality.Medium
                )
            } else {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF123B6D), Color(0xFF071B36), Color(0xFF030A18)),
                        center = Offset(cx - radius * 0.25f, cy - radius * 0.25f),
                        radius = radius * 1.25f
                    ),
                    radius = radius,
                    center = Offset(cx, cy)
                )
            }

            // 5. Saved City Pins
            WorldCitiesData.cities.forEach { city ->
                if (city.id in savedCityIds && city.id != selectedCity.id) {
                    val pt = projectToGlobe(city.latitude, city.longitude, viewLat, viewLon, cx, cy, radius)
                    if (pt.cosC > 0.06) {
                        val fade = (pt.cosC / 0.22).coerceIn(0.0, 1.0).toFloat()
                        val isDay = SolarCalculator.getSolarAltitudeDeg(
                            city.latitude, city.longitude, subsolar
                        ) >= -1.0
                        val dotColor = if (isDay) Color(0xFFFEF08A) else CelestialCyan
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.55f * fade),
                            radius = 4.6f,
                            center = Offset(pt.x, pt.y)
                        )
                        drawCircle(
                            color = dotColor.copy(alpha = fade),
                            radius = 2.8f,
                            center = Offset(pt.x, pt.y)
                        )
                    }
                }
            }

            // 6. Subtle Landmark Labels (fade smoothly near the curved horizon)
            val landmarks = listOf("dhaka" to "Dhaka", "new_york" to "NY", "london" to "London", "tokyo" to "Tokyo")
            landmarks.forEach { (id, shortName) ->
                val city = WorldCitiesData.cities.firstOrNull { it.id == id } ?: return@forEach
                val pt = projectToGlobe(city.latitude, city.longitude, viewLat, viewLon, cx, cy, radius)
                if (pt.cosC > 0.16) {
                    val fade = ((pt.cosC - 0.16) / 0.26).coerceIn(0.0, 1.0).toFloat()
                    val alt = SolarCalculator.getSolarAltitudeDeg(city.latitude, city.longitude, subsolar)
                    val measured = textMeasurer.measure(
                        text = shortName,
                        style = TextStyle(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = (if (alt >= -1.0) Color(0xFFFFFFFF) else Color(0xFFFDE68A)).copy(alpha = fade)
                        )
                    )
                    // Subtle dark shadow for legibility over deserts/ice caps
                    val shadow = textMeasurer.measure(
                        text = shortName,
                        style = TextStyle(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.Black.copy(alpha = 0.65f * fade)
                        )
                    )
                    val topLeft = Offset(pt.x + 5f, pt.y - measured.size.height / 2f)
                    drawText(shadow, topLeft = Offset(topLeft.x + 1f, topLeft.y + 1f))
                    drawText(measured, topLeft = topLeft)
                }
            }

            // 7. Selected City Pulsing Weather Beacon
            val selPt = projectToGlobe(selectedCity.latitude, selectedCity.longitude, viewLat, viewLon, cx, cy, radius)
            if (selPt.cosC > 0.03) {
                val fade = (selPt.cosC / 0.20).coerceIn(0.0, 1.0).toFloat()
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

                when {
                    selectedWeather.isRainy -> {
                        for (i in 0 until 7) {
                            val t = (weatherPhase + i * 0.14f) % 1f
                            val rx = selPt.x + (i - 3) * 4.8f
                            val ry = selPt.y - 15f + t * 30f
                            drawLine(
                                color = Color(0xFF93C5FD).copy(alpha = (1f - t) * 0.85f * fade),
                                start = Offset(rx, ry),
                                end = Offset(rx - 2f, ry + 6f),
                                strokeWidth = 1.4f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    selectedWeather == WeatherCondition.SNOW -> {
                        for (i in 0 until 8) {
                            val t = (weatherPhase + i * 0.125f) % 1f
                            val sx = selPt.x + (i - 3.5f) * 4.6f + sin(t * 6.28f + i) * 3f
                            val sy = selPt.y - 14f + t * 28f
                            drawCircle(
                                color = Color.White.copy(alpha = (1f - t) * 0.9f * fade),
                                radius = 1.4f,
                                center = Offset(sx, sy)
                            )
                        }
                    }
                }

                drawCircle(
                    color = beaconColor.copy(alpha = (1f - pulse) * 0.85f * fade),
                    radius = 6f + pulse * 16f,
                    center = Offset(selPt.x, selPt.y),
                    style = Stroke(width = 2.0f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = fade),
                    radius = 5.0f,
                    center = Offset(selPt.x, selPt.y)
                )
                drawCircle(
                    color = beaconColor.copy(alpha = fade),
                    radius = 3.2f,
                    center = Offset(selPt.x, selPt.y)
                )
            }
        }
    }
}

private fun projectToGlobe(
    latDeg: Double,
    lonDeg: Double,
    viewLatDeg: Double,
    viewLonDeg: Double,
    cx: Float,
    cy: Float,
    radius: Float
): GlobePoint {
    val phi = latDeg * DEG_TO_RAD
    val lam = lonDeg * DEG_TO_RAD
    val phi0 = viewLatDeg * DEG_TO_RAD
    val lam0 = viewLonDeg * DEG_TO_RAD
    val dLam = lam - lam0
    val cosPhi = cos(phi)
    val sinPhi = sin(phi)
    val cosPhi0 = cos(phi0)
    val sinPhi0 = sin(phi0)
    val cosDLam = cos(dLam)
    val cosC = sinPhi0 * sinPhi + cosPhi0 * cosPhi * cosDLam
    val nx = (cosPhi * sin(dLam)).toFloat()
    val ny = -(cosPhi0 * sinPhi - sinPhi0 * cosPhi * cosDLam).toFloat()
    return GlobePoint(
        x = cx + nx * radius,
        y = cy + ny * radius,
        cosC = cosC
    )
}

private fun unprojectFromGlobe(
    tapX: Float,
    tapY: Float,
    viewLatDeg: Double,
    viewLonDeg: Double,
    cx: Float,
    cy: Float,
    radius: Float
): Pair<Double, Double>? {
    val dx = (tapX - cx) / radius.toDouble()
    val dy = -((tapY - cy) / radius.toDouble())
    val rho = sqrt(dx * dx + dy * dy)
    if (rho > 1.04) return null
    val rhoClamped = rho.coerceAtMost(0.9995)
    val phi0 = viewLatDeg * DEG_TO_RAD
    val lam0 = viewLonDeg * DEG_TO_RAD
    if (rhoClamped < 1e-5) return viewLatDeg to viewLonDeg
    val c = asin(rhoClamped)
    val sinC = sin(c)
    val cosC = cos(c)
    val latRad = asin((cosC * sin(phi0) + dy * sinC * cos(phi0) / rhoClamped).coerceIn(-1.0, 1.0))
    val lonRad = lam0 + atan2(dx * sinC, rhoClamped * cos(phi0) * cosC - dy * sin(phi0) * sinC)
    return (latRad * RAD_TO_DEG) to normalizeLon(lonRad * RAD_TO_DEG)
}

private fun normalizeLon(lon: Double): Double {
    var v = (lon + 180.0) % 360.0
    if (v < 0.0) v += 360.0
    return v - 180.0
}

private fun shortestAngleDelta(fromLon: Double, toLon: Double): Double {
    var diff = (toLon - fromLon) % 360.0
    if (diff > 180.0) diff -= 360.0
    if (diff < -180.0) diff += 360.0
    return diff
}

private fun shortestAngleTarget(currentLon: Double, targetLon: Double): Double =
    currentLon + shortestAngleDelta(currentLon, targetLon)
