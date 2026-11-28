package com.ultravolume.global

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper

data class AudioRoute(val name: String, val type: String)

class AudioRouteMonitor(context: Context, private val onChanged: (List<AudioRoute>) -> Unit) {
    private val manager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val handler = Handler(Looper.getMainLooper())
    private val callback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) = refresh()
        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) = refresh()
    }
    fun start() {
        manager.registerAudioDeviceCallback(callback, handler)
        refresh()
    }
    fun stop() {
        try { manager.unregisterAudioDeviceCallback(callback) } catch (_: Exception) {}
    }
    fun refresh() {
        val list = try {
            manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).map { d ->
                val type = when (d.type) {
                    AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Altavoz integrado"
                    AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "Auricular interno"
                    AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Auriculares con cable"
                    AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Manos libres con cable"
                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth A2DP"
                    AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth manos libres"
                    AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET -> "USB audio"
                    AudioDeviceInfo.TYPE_HDMI -> "HDMI"
                    else -> "Otra salida (${d.type})"
                }
                AudioRoute(d.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Dispositivo", type)
            }
        } catch (_: Exception) { emptyList() }
        onChanged(list)
    }
}
