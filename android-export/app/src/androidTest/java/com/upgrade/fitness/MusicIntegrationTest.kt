package com.upgrade.fitness
import android.media.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.upgrade.fitness.audio.MusicPlaybackDetector
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
@RunWith(AndroidJUnit4::class)
class MusicIntegrationTest {
    @Test fun detectsMediaPlaybackAndStopsWhenPaused() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val detector = MusicPlaybackDetector(context) { }
        val samples = ShortArray(44100) { i -> (kotlin.math.sin(i * 2 * Math.PI * 440 / 44100) * 500).toInt().toShort() }
        val track = AudioTrack(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build(),
            AudioFormat.Builder().setSampleRate(44100).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
            samples.size * 2, AudioTrack.MODE_STATIC, AudioManager.AUDIO_SESSION_ID_GENERATE)
        try {
            track.write(samples,0,samples.size); track.setLoopPoints(0,samples.size,-1)
            detector.start(); track.play(); Thread.sleep(2200)
            assertTrue("Media playback should enable automatic dancing", detector.isPlaying())
            track.stop(); Thread.sleep(1100)
            assertFalse("Dancing should stop after pause", detector.isPlaying())
        } finally { detector.stop(); track.release() }
    }
}
