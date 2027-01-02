package com.example.alarm

import android.content.Context
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Extracts normalized PCM amplitude envelopes directly from bundled res/raw WAV tones
 * so the alarm/timer waveform visualizer stays tightly synced to the actual tone with
 * zero microphone / RECORD_AUDIO permissions.
 */
object SoundEnvelopeExtractor {
    private const val BUCKETS = 96
    private val cache = mutableMapOf<String, FloatArray>()

    fun loadEnvelope(context: Context, soundName: String): FloatArray {
        cache[soundName]?.let { return it }
        val resId = AlarmScheduler.soundRawRes(soundName)
        val envelope = if (resId != null) {
            runCatching { readWavRmsBuckets(context, resId) }.getOrNull()
        } else {
            null
        } ?: buildSyntheticEnvelope(soundName)
        cache[soundName] = envelope
        return envelope
    }

    fun sampleLevel(envelope: FloatArray, progress: Float): Float {
        if (envelope.isEmpty()) return 0.35f
        val wrapped = ((progress % 1f) + 1f) % 1f
        val exact = wrapped * (envelope.size - 1)
        val i0 = exact.toInt().coerceIn(0, envelope.lastIndex)
        val i1 = (i0 + 1).coerceIn(0, envelope.lastIndex)
        val frac = exact - i0
        return envelope[i0] * (1f - frac) + envelope[i1] * frac
    }

    private fun readWavRmsBuckets(context: Context, rawResId: Int): FloatArray {
        val bytes = context.resources.openRawResource(rawResId).use { it.readBytes() }
        // Standard PCM WAV header is 44 bytes; locate "data" chunk safely using Long bounds
        var offset = 12L
        var dataStart = 44
        var dataSize = (bytes.size - 44).coerceAtLeast(0)
        while (offset + 8L <= bytes.size.toLong()) {
            val idx = offset.toInt()
            val id = String(bytes, idx, 4, Charsets.US_ASCII)
            val chunkSize = readIntLE(bytes, idx + 4).toLong() and 0xFFFFFFFFL
            if (id == "data") {
                val startLong = offset + 8L
                if (startLong >= bytes.size.toLong()) break
                dataStart = startLong.toInt()
                dataSize = chunkSize.coerceAtMost(bytes.size.toLong() - startLong).toInt()
                break
            }
            val nextOffset = offset + 8L + chunkSize
            if (nextOffset <= offset || nextOffset > bytes.size.toLong()) break
            offset = nextOffset
        }

        val sampleCount = (dataSize / 2).coerceAtLeast(1)
        val samplesPerBucket = max(1, sampleCount / BUCKETS)
        val out = FloatArray(BUCKETS)
        var peak = 0.0001f

        for (b in 0 until BUCKETS) {
            val startSample = b * samplesPerBucket
            val endSample = ((b + 1) * samplesPerBucket).coerceAtMost(sampleCount)
            var sumSq = 0.0
            var count = 0
            // Stride by 4 for instant parsing while remaining smooth and accurate
            var s = startSample
            while (s < endSample) {
                val bytePos = dataStart + s * 2
                if (bytePos + 1 < bytes.size) {
                    val lo = bytes[bytePos].toInt() and 0xFF
                    val hi = bytes[bytePos + 1].toInt()
                    val sample = ((hi shl 8) or lo).toShort() / 32768.0
                    sumSq += sample * sample
                    count++
                }
                s += 4
            }
            val rms = if (count > 0) sqrt(sumSq / count).toFloat() else 0f
            out[b] = rms
            if (rms > peak) peak = rms
        }

        for (b in out.indices) {
            out[b] = (out[b] / peak).coerceIn(0f, 1f)
        }
        return out
    }

    private fun readIntLE(bytes: ByteArray, index: Int): Int {
        return (bytes[index].toInt() and 0xFF) or
            ((bytes[index + 1].toInt() and 0xFF) shl 8) or
            ((bytes[index + 2].toInt() and 0xFF) shl 16) or
            ((bytes[index + 3].toInt() and 0xFF) shl 24)
    }

    private fun buildSyntheticEnvelope(seed: String): FloatArray {
        val phaseShift = (seed.hashCode() and 0xFF) / 40f
        return FloatArray(BUCKETS) { i ->
            val t = i.toFloat() / BUCKETS
            val beat = abs(sin((t * 4f + phaseShift) * Math.PI)).toFloat()
            val swell = 0.45f + 0.55f * abs(sin(t * 2f * Math.PI)).toFloat()
            (0.20f + 0.80f * beat * swell).coerceIn(0f, 1f)
        }
    }
}
