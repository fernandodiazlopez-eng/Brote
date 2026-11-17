package com.upgrade.fitness.audio

import android.content.Context
import android.media.*
import android.os.Handler
import android.os.Looper
import android.util.Log

/** Uses the phone alarm sound with media routing, avoiding the alarm stream's speaker mirroring. */
class AudioRouter(private val context: Context) {
    private val manager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var player: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private val callback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(devices: Array<out AudioDeviceInfo>) { route() }
        override fun onAudioDevicesRemoved(devices: Array<out AudioDeviceInfo>) { route() }
    }
    private fun headphones(): AudioDeviceInfo? = manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        .firstOrNull { it.type in setOf(AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_HEARING_AID) }
    fun areHeadphonesConnected() = headphones() != null
    private fun route() {
        val target = headphones() ?: manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
        player?.setPreferredDevice(target)
    }
    fun playAlarm() {
        stopAlarm()
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            player = MediaPlayer().apply {
                setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                setDataSource(context, uri)
                isLooping = true
                prepare()
            }
            manager.registerAudioDeviceCallback(callback, handler)
            route()
            player?.start()
        } catch (e: Exception) {
            Log.e("UpgradeAudio", "Could not play system alarm sound", e)
            stopAlarm()
        }
    }
    fun stopAlarm() {
        manager.unregisterAudioDeviceCallback(callback)
        player?.release()
        player = null
    }
}
