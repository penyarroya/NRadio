package es.jlrn.miradio.core.domain.model

sealed interface EstadoReproduccion {
    data object Detenido : EstadoReproduccion
    data class Cargando(val emisora: Emisora) : EstadoReproduccion
    data class Reproduciendo(val emisora: Emisora) : EstadoReproduccion
    data class Pausado(val emisora: Emisora) : EstadoReproduccion
    data class Error(val mensaje: String, val emisora: Emisora?) : EstadoReproduccion
}
