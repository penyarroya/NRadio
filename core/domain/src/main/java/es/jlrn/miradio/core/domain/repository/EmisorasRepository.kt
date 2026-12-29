package es.jlrn.miradio.core.domain.repository

import es.jlrn.miradio.core.domain.model.Emisora
import kotlinx.coroutines.flow.Flow

interface EmisorasRepository {
    fun obtenerEmisoras(codigoPais: String = "ES", comunidad: String = "Todas", provincia: String = "Todas"): Flow<List<Emisora>>
    suspend fun buscarEmisoras(consulta: String): List<Emisora>
}