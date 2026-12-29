package es.jlrn.miradio.core.audio.hardware

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DetectorAuriculares @Inject constructor(
    @ApplicationContext context: Context
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val _auricularesConectados = MutableStateFlow(comprobarConectados())
    val auricularesConectados: StateFlow<Boolean> = _auricularesConectados.asStateFlow()

    private var onConexionCallback: (() -> Unit)? = null

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            val conectados = comprobarConectados()
            val antes = _auricularesConectados.value
            _auricularesConectados.value = conectados
            if (!antes && conectados) {
                onConexionCallback?.invoke()
            }
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            _auricularesConectados.value = comprobarConectados()
        }
    }

    init {
        audioManager.registerAudioDeviceCallback(deviceCallback, null)
    }

    fun alConectarAuriculares(accion: () -> Unit) {
        onConexionCallback = accion
    }

    private fun comprobarConectados(): Boolean {
        val salidas = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        return salidas.any {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
        }
    }
}