package com.simpleiptv.tv

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import com.simpleiptv.tv.player.AudioNormalizationProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

class AudioNormalizationProcessorTest {

    private fun pcmBuffer(samples: ShortArray): ByteBuffer {
        val buf = ByteBuffer.allocateDirect(samples.size * 2).order(ByteOrder.nativeOrder())
        samples.forEach { buf.putShort(it) }
        buf.flip()
        return buf
    }

    private fun readSamples(buffer: ByteBuffer): ShortArray {
        val out = ShortArray(buffer.remaining() / 2)
        for (i in out.indices) out[i] = buffer.getShort()
        return out
    }

    @Test
    fun bypassesAudioWhenDisabled() {
        val processor = AudioNormalizationProcessor(initialEnabled = false)
        processor.configure(AudioFormat(48000, 1, C.ENCODING_PCM_16BIT))
        processor.flush()

        val input = shortArrayOf(1000, -1000, 12000, -12000)
        processor.queueInput(pcmBuffer(input))
        val output = readSamples(processor.output)

        assertEquals(input.toList(), output.toList())
    }

    @Test
    fun boostsQuietSignalWhenEnabled() {
        val processor = AudioNormalizationProcessor(initialEnabled = true)
        processor.configure(AudioFormat(48000, 1, C.ENCODING_PCM_16BIT))
        processor.flush()

        val quiet = ShortArray(512) { 1000 }
        processor.queueInput(pcmBuffer(quiet))
        val out = readSamples(processor.output)

        assertTrue("Se esperaba ganancia aplicada sobre señal baja", abs(out.last().toInt()) > 1000)
    }

    @Test
    fun attenuatesLoudPeakWhenEnabled() {
        val processor = AudioNormalizationProcessor(initialEnabled = true)
        processor.configure(AudioFormat(48000, 1, C.ENCODING_PCM_16BIT))
        processor.flush()

        val loud = ShortArray(512) { 30000 }
        processor.queueInput(pcmBuffer(loud))
        val out = readSamples(processor.output)

        assertTrue("Se esperaba atenuación en picos altos", abs(out.last().toInt()) < 30000)
    }
}
