package es.jlrn.miradio.core.domain.model

enum class TemaVisual(
    val titulo: String,
    val fondoAppHex: Long,
    val superficieHex: Long,
    val textoPrincipalHex: Long,
    val fondoDialHex: Long,
    val bordeDialHex: Long,
    val acentoDialHex: Long,
    val esClaro: Boolean
) {
    ESTUDIO_AMBAR("Estudio Hi-Fi (Ámbar)", 0xFF0D1015, 0xFF181D26, 0xFFF1F5F9, 0xFF14181F, 0x77FFB300, 0xFFFFB300, false),
    MEDIANOCHE_CIAN("Medianoche Cian", 0xFF070D1F, 0xFF101B3B, 0xFFE0F2FE, 0xFF0B132B, 0x7700E5FF, 0xFF00E5FF, false),
    ESMERALDA_PRO("Consola Esmeralda", 0xFF07140E, 0xFF0F291E, 0xFFECFDF5, 0xFF0D1F17, 0x7700E676, 0xFF00E676, false),
    ALUMINIO_DIA("Aluminio Claro (Día)", 0xFFF8FAFC, 0xFFFFFFFF, 0xFF0F172A, 0xFFE2E8F0, 0x880B57D0, 0xFF0B57D0, true)
}