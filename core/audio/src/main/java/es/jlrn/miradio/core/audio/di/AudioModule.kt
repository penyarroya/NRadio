package es.jlrn.miradio.core.audio.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import es.jlrn.miradio.core.audio.controller.RadioAudioControllerImpl
import es.jlrn.miradio.core.domain.audio.RadioAudioController
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AudioModule {
    @Binds
    @Singleton
    internal abstract fun bindRadioAudioController(
        impl: RadioAudioControllerImpl
    ): RadioAudioController
}
