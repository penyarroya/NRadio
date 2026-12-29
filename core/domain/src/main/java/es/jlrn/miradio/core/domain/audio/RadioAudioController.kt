package es.jlrn.miradio.core.domain.audio

import es.jlrn.miradio.core.domain.model.Emisora
import es.jlrn.miradio.core.domain.model.EstadoReproduccion
import es.jlrn.miradio.core.domain.model.PerfilEcualizador
import kotlinx.coroutines.flow.StateFlow

interface RadioAudioController {
    val estado: StateFlow<EstadoReproduccion>
    val perfilEcualizador: StateFlow<PerfilEcualizador>
    val auricularesConectados: StateFlow<Boolean>
    val grabando: StateFlow<Boolean>
    val segundosGrabacion: StateFlow<Int>
    val metadatosDirecto: StateFlow<String>
    fun sintonizar(emisora: Emisora)
    fun aplicarPerfilEcualizador(perfil: PerfilEcualizador)
    fun alConectarAuriculares(accion: () -> Unit)
    fun alternarGrabacion()
    fun obtenerGrabaciones(): List<Emisora>
    fun eliminarGrabacion(emisora: Emisora)
    fun alternarPlayPause()
    fun detener()
}