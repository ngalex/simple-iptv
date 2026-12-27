package com.simpleiptv.tv.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Procesador PCM 16-bit para normalización de audio en tiempo real.
 * Combina control automático de ganancia (AGC basado en RMS suave) para subir pasajes bajos
 * y un limitador suave (tanh) para evitar picos altos o distorsión, con comportamiento
 * consistente en cualquier Android TV ARMv7 sin depender de DynamicsProcessing del fabricante.
 */
@OptIn(UnstableApi::class)
class AudioNormalizationProcessor(
    initialEnabled: Boolean = true,
    private val targetRms: Float = 0.18f,
    private val maxGain: Float = 4.0f,
    private val minGain: Float = 0.25f
) : BaseAudioProcessor() {

    @Volatile
    private var enabled: Boolean = initialEnabled

    @Volatile
    private var currentGain: Float = 1.0f

    private val attackCoeff = 0.15f   // Reduce ganancia rápido ante picos
    private val releaseCoeff = 0.015f // Sube ganancia suavemente en pasajes bajos
    private val silenceThreshold = 0.005f

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
        if (!isEnabled) {
            currentGain = 1.0f
        }
    }

    fun isEnabled(): Boolean = enabled

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        return if (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT) {
            inputAudioFormat
        } else {
            AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val output = replaceOutputBuffer(remaining)

        if (!enabled) {
            output.put(inputBuffer)
            output.flip()
            return
        }

        val sampleCount = remaining / 2
        if (sampleCount == 0) {
            output.put(inputBuffer)
            output.flip()
            return
        }

        // Calcular RMS del bloque actual
        val startPos = inputBuffer.position()
        var sumSquares = 0.0
        for (i in 0 until sampleCount) {
            val sample = inputBuffer.getShort(startPos + i * 2) / 32768.0
            sumSquares += sample * sample
        }
        val rms = sqrt(sumSquares / sampleCount).toFloat()

        // Actualizar ganancia suavizada ignorando silencio profundo
        if (rms > silenceThreshold) {
            val desiredGain = (targetRms / rms).coerceIn(minGain, maxGain)
            val coeff = if (desiredGain < currentGain) attackCoeff else releaseCoeff
            currentGain += (desiredGain - currentGain) * coeff
        }

        val gain = currentGain
        for (i in 0 until sampleCount) {
            val raw = inputBuffer.getShort() / 32768f
            val amplified = raw * gain
            // Limitador suave para evitar clipping duro en picos repentinos
            val limited = if (abs(amplified) > 0.85f) {
                tanh(amplified.toDouble()).toFloat()
            } else {
                amplified
            }
            val pcmOut = (limited * 32767f).toInt().coerceIn(-32768, 32767).toShort()
            output.putShort(pcmOut)
        }

        output.flip()
    }

    override fun onFlush() {
        currentGain = 1.0f
    }

    override fun onReset() {
        currentGain = 1.0f
    }
}
