package es.jlrn.miradio.core.domain.model

enum class BandaRadio {
    FM, AM
}

data class Emisora(
    val id: String,
    val frecuencia: String,
    val nombre: String,
    val streamUrl: String,
    val logoUrl: String? = null,
    val genero: String = "General",
    val banda: BandaRadio = BandaRadio.FM,
    val frecuenciaNumerica: Float = 90.0f,
    val pais: String = "España",
    val provincia: String = "Nacional",
    val esFavorita: Boolean = false
)