package es.jlrn.miradio.core.audio.hardware

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MonitorAuriculares @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val _conectados = MutableStateFlow(hayAuricularesFisicos())
    val conectados: StateFlow<Boolean> = _conectados.asStateFlow()

    var alConectar: (() -> Unit)? = null

    private val callback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
            val estabaConectado = _conectados.value
            val ahoraConectado = hayAuricularesFisicos()
            _conectados.value = ahoraConectado
            if (ahoraConectado) {
                try { audioManager.mode = AudioManager.MODE_NORMAL } catch (_: Exception) { }
                if (!estabaConectado) alConectar?.invoke()
            }
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
            _conectados.value = hayAuricularesFisicos()
        }
    }

    init {
        try { audioManager.mode = AudioManager.MODE_NORMAL } catch (_: Exception) { }
        audioManager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
    }

    private fun hayAuricularesFisicos(): Boolean {
        val salidas = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        return salidas.any { dev ->
            val tipo = dev.type
            val esEstandar = tipo == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                tipo == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                tipo == AudioDeviceInfo.TYPE_USB_HEADSET ||
                tipo == AudioDeviceInfo.TYPE_USB_DEVICE ||
                tipo == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                tipo == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                tipo == AudioDeviceInfo.TYPE_REMOTE_SUBMIX ||
                tipo == AudioDeviceInfo.TYPE_LINE_ANALOG ||
                tipo == AudioDeviceInfo.TYPE_LINE_DIGITAL

            val esBleModerno = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                tipo == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                tipo == AudioDeviceInfo.TYPE_BLE_SPEAKER ||
                tipo == AudioDeviceInfo.TYPE_HEARING_AID
            } else false

            esEstandar || esBleModerno
        }
    }
}