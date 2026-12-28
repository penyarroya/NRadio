package es.jlrn.miradio.core.database.di

import android.content.Context
import androidx.room.Room
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import es.jlrn.miradio.core.database.dao.RadioDao
import es.jlrn.miradio.core.database.dao.RadioDatabase
import es.jlrn.miradio.core.database.repository.FavoritosRepositoryImpl
import es.jlrn.miradio.core.domain.repository.FavoritosRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DatabaseModule {
    @Binds
    @Singleton
    internal abstract fun bindFavoritosRepository(impl: FavoritosRepositoryImpl): FavoritosRepository

    companion object {
        @Provides
        @Singleton
        internal fun provideDatabase(@ApplicationContext ctx: Context): RadioDatabase =
            Room.databaseBuilder(ctx, RadioDatabase::class.java, "miradio_secure.db").build()

        @Provides
        internal fun provideRadioDao(db: RadioDatabase): RadioDao = db.radioDao()
    }
}
