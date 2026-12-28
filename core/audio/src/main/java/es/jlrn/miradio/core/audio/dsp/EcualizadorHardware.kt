package es.jlrn.miradio.core.audio.dsp

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import es.jlrn.miradio.core.domain.model.PerfilEcualizador
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class EcualizadorHardware @Inject constructor() {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var perfilActual: PerfilEcualizador = PerfilEcualizador.PLANA

    fun vincularSesion(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        liberar()
        try {
            equalizer = Equalizer(0, audioSessionId).apply { enabled = true }
            bassBoost = BassBoost(0, audioSessionId).apply { enabled = true }
            aplicarPerfil(perfilActual)
        } catch (_: Exception) {
            liberar()
        }
    }

    fun aplicarPerfil(perfil: PerfilEcualizador) {
        perfilActual = perfil
        val eq = equalizer ?: return
        try {
            val bandas = eq.numberOfBands.toInt()
            val min = eq.bandLevelRange[0]
            val max = eq.bandLevelRange[1]
            for (i in 0 until bandas) {
                val nivel: Short = when (perfil) {
                    PerfilEcualizador.PLANA -> 0
                    PerfilEcualizador.VOZ -> if (i in 1..2) (max * 0.6).toInt().toShort() else (min * 0.3).toInt().toShort()
                    PerfilEcualizador.MUSICA -> if (i == 0 || i == bandas - 1) (max * 0.5).toInt().toShort() else 0
                    PerfilEcualizador.GRAVES -> if (i == 0) (max * 0.85).toInt().toShort() else 0
                    PerfilEcualizador.ROCK -> if (i == 0 || i == bandas - 1) (max * 0.7).toInt().toShort() else (min * 0.2).toInt().toShort()
                }
                eq.setBandLevel(i.toShort(), nivel)
            }
            bassBoost?.setStrength(if (perfil == PerfilEcualizador.GRAVES) 750 else 200)
        } catch (_: Exception) { }
    }

    fun liberar() {
        try { equalizer?.release() } catch (_: Exception) { }
        try { bassBoost?.release() } catch (_: Exception) { }
        equalizer = null
        bassBoost = null
    }
}