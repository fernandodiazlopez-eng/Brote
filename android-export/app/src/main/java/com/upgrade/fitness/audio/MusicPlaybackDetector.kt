package com.upgrade.fitness.audio

import android.content.Context
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.upgrade.fitness.service.TimerForegroundService

/** Observes playback, never microphone audio, notification content or song metadata. */
class MusicPlaybackDetector(context: Context, private val onChanged: (Boolean) -> Unit) {
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val handler = Handler(Looper.getMainLooper())
    private var started = false
    private var active = false
    private var activeSince = 0L
    private val callback = object : AudioManager.AudioPlaybackCallback() {
        override fun onPlaybackConfigChanged(configs: List<AudioPlaybackConfiguration>) { sample() }
    }
    private val poll = object : Runnable {
        override fun run() { sample(); if (started) handler.postDelayed(this, 500) }
    }
    fun isPlaying() = active && !TimerForegroundService.isRinging
    private fun sample() {
        val audible = audio.isMusicActive && !TimerForegroundService.isRinging
        if (audible && activeSince == 0L) activeSince = SystemClock.elapsedRealtime()
        if (!audible) activeSince = 0L
        // Short app beeps are not a music session.
        val next = audible && SystemClock.elapsedRealtime() - activeSince >= 900
        if (active != next) { active = next; onChanged(active) }
    }
    fun start() {
        if (started) return
        started = true
        try { audio.registerAudioPlaybackCallback(callback, handler) } catch (_: Exception) { }
        handler.post(poll)
        onChanged(active)
    }
    fun stop() {
        started = false
        handler.removeCallbacks(poll)
        try { audio.unregisterAudioPlaybackCallback(callback) } catch (_: Exception) { }
    }
}
