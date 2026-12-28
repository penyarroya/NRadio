package es.jlrn.miradio.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import es.jlrn.miradio.core.domain.model.Emisora

@Entity(tableName = "favoritos")
internal data class FavoritoEntity(
    @PrimaryKey val id: String,
    val frecuencia: String,
    val nombre: String,
    val streamUrl: String,
    val genero: String
) {
    fun aDominio() = Emisora(id, frecuencia, nombre, streamUrl, genero = genero, esFavorita = true)
}

@Entity(tableName = "presintonias")
internal data class PresintoniaEntity(
    @PrimaryKey val slot: Int,
    val emisoraId: String,
    val frecuencia: String,
    val nombre: String,
    val streamUrl: String,
    val genero: String
) {
    fun aDominio() = Emisora(emisoraId, frecuencia, nombre, streamUrl, genero = genero)
}
