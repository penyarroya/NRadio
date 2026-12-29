package es.jlrn.miradio.core.domain.repository

import es.jlrn.miradio.core.domain.model.Emisora
import kotlinx.coroutines.flow.Flow

interface FavoritosRepository {
    fun observarIdsFavoritos(): Flow<Set<String>>
    fun observarTodasFavoritas(): Flow<List<Emisora>>
    fun observarRecientes(): Flow<List<Emisora>>
    fun observarPresintonias(): Flow<Map<Int, Emisora>>
    suspend fun alternarFavorito(emisora: Emisora)
    suspend fun registrarReciente(emisora: Emisora)
    suspend fun guardarPresintonia(slot: Int, emisora: Emisora)
}