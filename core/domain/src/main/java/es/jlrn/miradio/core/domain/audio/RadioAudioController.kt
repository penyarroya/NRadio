package es.jlrn.miradio.core.domain.audio

import es.jlrn.miradio.core.domain.model.Emisora
import es.jlrn.miradio.core.domain.model.EstadoReproduccion
import kotlinx.coroutines.flow.StateFlow

interface RadioAudioController {
    val estado: StateFlow<EstadoReproduccion>
    fun sintonizar(emisora: Emisora)
    fun alternarPlayPause()
    fun detener()
}
