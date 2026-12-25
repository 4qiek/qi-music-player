package com.qi.player

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import com.qi.player.playback.TenBandEqualizer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class EqualizerTest {
    @Test
    fun bypassKeepsSamplesUntouchedAndActiveEqChangesPcm() {
        val eq = TenBandEqualizer()
        val processor: AudioProcessor = eq
        eq.setGains(floatArrayOf(8f, 8f, 8f, 8f, 8f, 8f, 8f, 8f, 8f, 8f))
        val format = AudioProcessor.AudioFormat(44_100, 2, C.ENCODING_PCM_16BIT)
        assertEqualsFormat(format, processor.configure(format))

        val original = shortArrayOf(1000, -1000, 2000, -2000, 4000, -4000, 8000, -8000)
        val input = ByteBuffer.allocateDirect(original.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        original.forEach { input.putShort(it) }
        input.flip()

        eq.setEnabled(false)
        processor.queueInput(input)
        val output1 = processor.output
        val bypassed = ByteArray(output1.remaining()).also { output1.get(it) }
        val actualShorts = ShortArray(bypassed.size / 2)
        ByteBuffer.wrap(bypassed).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(actualShorts)
        assertArrayEquals(original, actualShorts)

        eq.setEnabled(true)
        val input2 = ByteBuffer.allocateDirect(original.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        original.forEach { input2.putShort(it) }
        input2.flip()
        processor.queueInput(input2)
        val output2 = processor.output
        val processed = ByteArray(output2.remaining()).also { output2.get(it) }
        assertTrue(!processed.contentEquals(bypassed))
    }

    private fun assertEqualsFormat(expected: AudioProcessor.AudioFormat, actual: AudioProcessor.AudioFormat) {
        assertTrue(expected == actual)
    }
}
