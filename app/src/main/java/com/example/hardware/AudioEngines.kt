package com.example.hardware

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

data class SoundReading(
    val dbSplApprox: Float,
    val peakNormalized: Float,
    val isError: Boolean = false,
    val errorMessage: String? = null,
)

object SoundMeterEngine {
    private const val SAMPLE_RATE = 44100

    @SuppressLint("MissingPermission")
    fun observeDecibels(calibrationOffsetDb: Float): Flow<SoundReading> = flow {
        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBuf <= 0) {
            emit(SoundReading(0f, 0f, isError = true, errorMessage = "Audio buffer unsupported"))
            return@flow
        }

        val bufferSize = maxOf(minBuf, 4096)
        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize,
            )
        } catch (e: SecurityException) {
            emit(SoundReading(0f, 0f, isError = true, errorMessage = "Microphone permission required"))
            return@flow
        } catch (e: Exception) {
            emit(SoundReading(0f, 0f, isError = true, errorMessage = "Microphone unavailable"))
            return@flow
        }

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            emit(SoundReading(0f, 0f, isError = true, errorMessage = "Failed to initialize microphone"))
            return@flow
        }

        val samples = ShortArray(bufferSize / 2)
        try {
            recorder.startRecording()
            while (currentCoroutineContext().isActive) {
                val read = recorder.read(samples, 0, samples.size)
                if (read > 0) {
                    var sumSq = 0.0
                    var peak = 0
                    for (i in 0 until read) {
                        val s = samples[i].toInt()
                        val a = abs(s)
                        if (a > peak) peak = a
                        sumSq += s.toDouble() * s.toDouble()
                    }
                    val rms = sqrt(sumSq / read)
                    val dbfs = if (rms > 1.0) 20.0 * log10(rms / 32768.0) else -90.0
                    val approxSpl = (dbfs + 94.0 + calibrationOffsetDb).coerceIn(15.0, 125.0).toFloat()
                    emit(
                        SoundReading(
                            dbSplApprox = approxSpl,
                            peakNormalized = (peak / 32768f).coerceIn(0f, 1f),
                        )
                    )
                }
            }
        } catch (_: SecurityException) {
            emit(SoundReading(0f, 0f, isError = true, errorMessage = "Microphone permission revoked"))
        } finally {
            try {
                if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    recorder.stop()
                }
            } catch (_: Exception) {
            }
            recorder.release()
        }
    }.flowOn(Dispatchers.IO)
}

enum class Waveform(val label: String) {
    SINE("Sine"),
    SQUARE("Square"),
    TRIANGLE("Triangle"),
    SAWTOOTH("Saw"),
}

class ToneGeneratorEngine {
    @Volatile
    private var playing = false
    @Volatile
    private var frequencyHz = 440.0
    @Volatile
    private var amplitude = 0.5
    @Volatile
    private var waveform = Waveform.SINE

    private var workerThread: Thread? = null

    fun updateParameters(freqHz: Double, amp: Double, wave: Waveform) {
        frequencyHz = freqHz.coerceIn(20.0, 16000.0)
        amplitude = amp.coerceIn(0.0, 1.0)
        waveform = wave
    }

    fun start(freqHz: Double, amp: Double, wave: Waveform) {
        updateParameters(freqHz, amp, wave)
        if (playing) return
        playing = true
        workerThread = Thread {
            val sampleRate = 44100
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
            val bufSamples = maxOf(minBuf / 2, 1024)
            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufSamples * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                playing = false
                return@Thread
            }

            val buffer = ShortArray(bufSamples)
            var phase = 0.0
            try {
                track.play()
                while (playing) {
                    val f = frequencyHz
                    val a = amplitude
                    val w = waveform
                    val inc = (2.0 * PI * f) / sampleRate
                    for (i in buffer.indices) {
                        val normalized = when (w) {
                            Waveform.SINE -> sin(phase)
                            Waveform.SQUARE -> if (sin(phase) >= 0.0) 1.0 else -1.0
                            Waveform.TRIANGLE -> (2.0 / PI) * kotlin.math.asin(sin(phase))
                            Waveform.SAWTOOTH -> (phase / PI) - 1.0
                        }
                        buffer[i] = (normalized * a * 28000.0).toInt().coerceIn(-32767, 32767).toShort()
                        phase += inc
                        if (phase >= 2.0 * PI) phase -= 2.0 * PI
                    }
                    track.write(buffer, 0, buffer.size)
                }
            } catch (_: Exception) {
            } finally {
                try {
                    track.stop()
                } catch (_: Exception) {
                }
                track.release()
            }
        }.apply { isDaemon = true; start() }
    }

    fun stop() {
        playing = false
        workerThread?.interrupt()
        workerThread = null
    }
}
