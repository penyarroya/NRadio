package es.jlrn.miradio.core.database.dao

import androidx.room.*
import es.jlrn.miradio.core.database.entity.FavoritoEntity
import es.jlrn.miradio.core.database.entity.PresintoniaEntity
import kotlinx.coroutines.flow.Flow

@Dao
internal interface RadioDao {
    @Query("SELECT * FROM favoritos")
    fun observarFavoritos(): Flow<List<FavoritoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarFavorito(item: FavoritoEntity)

    @Query("DELETE FROM favoritos WHERE id = :id")
    suspend fun eliminarFavorito(id: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favoritos WHERE id = :id)")
    suspend fun esFavorito(id: String): Boolean

    @Query("SELECT * FROM presintonias ORDER BY slot ASC")
    fun observarPresintonias(): Flow<List<PresintoniaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarPresintonia(item: PresintoniaEntity)
}

@Database(entities = [FavoritoEntity::class, PresintoniaEntity::class], version = 1, exportSchema = false)
internal abstract class RadioDatabase : RoomDatabase() {
    abstract fun radioDao(): RadioDao
}
