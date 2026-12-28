package es.jlrn.miradio.core.database.repository

import es.jlrn.miradio.core.database.dao.RadioDao
import es.jlrn.miradio.core.database.entity.FavoritoEntity
import es.jlrn.miradio.core.database.entity.PresintoniaEntity
import es.jlrn.miradio.core.domain.model.Emisora
import es.jlrn.miradio.core.domain.repository.FavoritosRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class FavoritosRepositoryImpl @Inject constructor(
    private val dao: RadioDao
) : FavoritosRepository {
    override fun observarIdsFavoritos(): Flow<Set<String>> =
        dao.observarFavoritos().map { lista -> lista.map { it.id }.toSet() }

    override fun observarPresintonias(): Flow<Map<Int, Emisora>> =
        dao.observarPresintonias().map { lista -> lista.associate { it.slot to it.aDominio() } }

    override suspend fun alternarFavorito(emisora: Emisora) {
        if (dao.esFavorito(emisora.id)) dao.eliminarFavorito(emisora.id)
        else dao.insertarFavorito(FavoritoEntity(emisora.id, emisora.frecuencia, emisora.nombre, emisora.streamUrl, emisora.genero))
    }

    override suspend fun guardarPresintonia(slot: Int, emisora: Emisora) {
        dao.guardarPresintonia(PresintoniaEntity(slot, emisora.id, emisora.frecuencia, emisora.nombre, emisora.streamUrl, emisora.genero))
    }
}
