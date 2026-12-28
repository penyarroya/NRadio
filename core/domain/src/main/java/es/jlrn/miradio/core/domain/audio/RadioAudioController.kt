package es.jlrn.miradio.core.domain.audio

import es.jlrn.miradio.core.domain.model.Emisora
import es.jlrn.miradio.core.domain.model.EstadoReproduccion
import es.jlrn.miradio.core.domain.model.PerfilEcualizador
import kotlinx.coroutines.flow.StateFlow

interface RadioAudioController {
    val estado: StateFlow<EstadoReproduccion>
    val perfilEcualizador: StateFlow<PerfilEcualizador>
    fun sintonizar(emisora: Emisora)
    fun alternarPlayPause()
    fun detener()
    fun aplicarPerfilEcualizador(perfil: PerfilEcualizador)
}