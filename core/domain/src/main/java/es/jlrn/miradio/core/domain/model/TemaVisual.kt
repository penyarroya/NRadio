package es.jlrn.miradio.core.domain.model

enum class TemaVisual(
    val titulo: String,
    val fondoDialHex: Long,
    val bordeDialHex: Long,
    val acentoDialHex: Long,
    val esClaro: Boolean
) {
    ESTUDIO_AMBAR("Estudio Hi-Fi (Ámbar)", 0xFF14181F, 0x66FFB300, 0xFFFFB300, false),
    MEDIANOCHE_CIAN("Medianoche Cian", 0xFF0B132B, 0x6600E5FF, 0xFF00E5FF, false),
    ESMERALDA_PRO("Consola Esmeralda", 0xFF0D1F17, 0x6600E676, 0xFF00E676, false),
    ALUMINIO_DIA("Aluminio Claro (Día)", 0xFFF1F5F9, 0x880B57D0, 0xFF0B57D0, true)
}