package es.jlrn.miradio.core.audio.dsp

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import es.jlrn.miradio.core.domain.model.PerfilEcualizador

object EcualizadorHardware {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var sessionIdActual: Int = 0
    private var perfilActual: PerfilEcualizador = PerfilEcualizador.PLANA

    fun vincularSesion(audioSessionId: Int) {
        if (audioSessionId == 0 || audioSessionId == sessionIdActual) return
        liberar()
        sessionIdActual = audioSessionId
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
        val bass = bassBoost
        try {
            val numBandas = eq.numberOfBands.toInt()
            val rango = eq.bandLevelRange
            val min = rango[0]
            val max = rango[1]

            // Curvas normalizadas (-1.0 a +1.0) para 5 bandas tipicas (60Hz, 230Hz, 910Hz, 3.6kHz, 14kHz)
            val curva = when (perfil) {
                PerfilEcualizador.PLANA -> floatArrayOf(0f, 0f, 0f, 0f, 0f)
                PerfilEcualizador.VOZ -> floatArrayOf(-0.4f, 0.1f, 0.6f, 0.5f, -0.2f)
                PerfilEcualizador.MUSICA -> floatArrayOf(0.3f, 0.1f, -0.1f, 0.2f, 0.4f)
                PerfilEcualizador.GRAVES -> floatArrayOf(0.85f, 0.5f, 0f, 0.1f, 0.2f)
                PerfilEcualizador.ROCK -> floatArrayOf(0.6f, 0.2f, -0.2f, 0.4f, 0.7f)
            }

            for (i in 0 until numBandas) {
                val factor = curva.getOrElse(i) { 0f }
                val nivel = if (factor >= 0f) (factor * max).toInt() else (-factor * min).toInt()
                eq.setBandLevel(i.toShort(), nivel.coerceIn(min.toInt(), max.toInt()).toShort())
            }

            if (bass != null && bass.strengthSupported) {
                val fuerzaGraves: Short = when (perfil) {
                    PerfilEcualizador.GRAVES -> 800
                    PerfilEcualizador.ROCK -> 500
                    PerfilEcualizador.MUSICA -> 300
                    else -> 0
                }
                bass.setStrength(fuerzaGraves)
            }
        } catch (_: Exception) { }
    }

    fun liberar() {
        try { equalizer?.release() } catch (_: Exception) { }
        try { bassBoost?.release() } catch (_: Exception) { }
        equalizer = null
        bassBoost = null
        sessionIdActual = 0
    }
}