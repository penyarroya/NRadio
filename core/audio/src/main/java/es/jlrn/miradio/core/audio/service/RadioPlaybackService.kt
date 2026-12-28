package es.jlrn.miradio.core.audio.service

import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.AndroidEntryPoint
import es.jlrn.miradio.core.audio.dsp.EcualizadorHardware
import es.jlrn.miradio.core.audio.security.CallerSecurityValidator
import es.jlrn.miradio.core.domain.model.BandaRadio
import es.jlrn.miradio.core.domain.model.Emisora
import es.jlrn.miradio.core.domain.repository.EmisorasRepository
import es.jlrn.miradio.core.domain.repository.FavoritosRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.guava.future
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@AndroidEntryPoint
class RadioPlaybackService : MediaLibraryService() {

    @Inject internal lateinit var equalizerManager: EcualizadorHardware
    @Inject lateinit var emisorasRepo: EmisorasRepository
    @Inject lateinit var favoritosRepo: FavoritosRepository

    private var mediaLibrarySession: MediaLibrarySession? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        val dataSourceFactory = OkHttpDataSource.Factory(okHttpClient)
            .setUserAgent("Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120.0.0.0 Mobile Safari/537.36")

        val defaultFactory = DefaultMediaSourceFactory(dataSourceFactory)
        val hlsFactory = HlsMediaSource.Factory(dataSourceFactory).setAllowChunklessPreparation(true)

        val customFactory = object : MediaSource.Factory {
            override fun setDrmSessionManagerProvider(p: androidx.media3.exoplayer.drm.DrmSessionManagerProvider) = this
            override fun setLoadErrorHandlingPolicy(p: androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy) = this
            override fun getSupportedTypes(): IntArray = intArrayOf(C.CONTENT_TYPE_HLS, C.CONTENT_TYPE_OTHER)
            override fun createMediaSource(mediaItem: MediaItem): MediaSource {
                val url = mediaItem.localConfiguration?.uri?.toString().orEmpty()
                return if (url.contains(".m3u8", ignoreCase = true)) {
                    hlsFactory.createMediaSource(mediaItem.buildUpon().setMimeType(MimeTypes.APPLICATION_M3U8).build())
                } else {
                    defaultFactory.createMediaSource(mediaItem)
                }
            }
        }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(customFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                volume = 1.0f
                addListener(object : Player.Listener {
                    override fun onAudioSessionIdChanged(audioSessionId: Int) {
                        equalizerManager.vincularSesion(audioSessionId)
                    }
                })
                if (audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
                    equalizerManager.vincularSesion(audioSessionId)
                }
            }
        val callback = object : MediaLibrarySession.Callback {
            override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult {
                if (!CallerSecurityValidator.esLlamadaAutorizada(this@RadioPlaybackService, controller.packageName, controller.uid)) {
                    return MediaSession.ConnectionResult.reject()
                }
                return super.onConnect(session, controller)
            }

            @OptIn(UnstableApi::class)
            override fun onGetLibraryRoot(
                session: MediaLibraryService.MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                params: MediaLibraryService.LibraryParams?
            ): ListenableFuture<LibraryResult<MediaItem>> {
                val rootItem = MediaItem.Builder()
                    .setMediaId("root")
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle("NRadio")
                            .setIsBrowsable(true)
                            .setIsPlayable(false)
                            .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS)
                            .build()
                    ).build()
                return Futures.immediateFuture(LibraryResult.ofItem(rootItem, params))
            }

            @OptIn(UnstableApi::class)
            override fun onGetChildren(
                session: MediaLibraryService.MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                parentId: String,
                page: Int,
                pageSize: Int,
                params: MediaLibraryService.LibraryParams?
            ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = serviceScope.future {
                val items = when (parentId) {
                    "root" -> listOf(
                        crearCarpeta("cat_presintonias", "Presintonías (1-6)"),
                        crearCarpeta("cat_favoritas", "Favoritas"),
                        crearCarpeta("cat_fm", "Banda FM (MHz)"),
                        crearCarpeta("cat_am", "Banda AM / Onda Media")
                    )
                    "cat_presintonias" -> favoritosRepo.observarPresintonias().first().toSortedMap().map { (slot, em) -> em.aMediaItemAuto("P$slot · ${em.nombre}") }
                    "cat_favoritas" -> {
                        val favIds = favoritosRepo.observarIdsFavoritos().first()
                        emisorasRepo.obtenerEmisoras().first().filter { it.id in favIds }.map { it.aMediaItemAuto() }
                    }
                    "cat_fm" -> emisorasRepo.obtenerEmisoras().first().filter { it.banda == BandaRadio.FM }.take(40).map { it.aMediaItemAuto() }
                    "cat_am" -> emisorasRepo.obtenerEmisoras().first().filter { it.banda == BandaRadio.AM }.map { it.aMediaItemAuto() }
                    else -> emptyList()
                }
                LibraryResult.ofItemList(ImmutableList.copyOf(items), params)
            }

            override fun onAddMediaItems(mediaSession: MediaSession, controller: MediaSession.ControllerInfo, mediaItems: MutableList<MediaItem>): ListenableFuture<MutableList<MediaItem>> = serviceScope.future {
                val catalogo = emisorasRepo.obtenerEmisoras().first()
                mediaItems.map { item -> catalogo.find { it.id == item.mediaId }?.aMediaItemAuto() ?: item }.toMutableList()
            }
        }

        mediaLibrarySession = MediaLibrarySession.Builder(this, player, callback).build()
    }

    private fun crearCarpeta(id: String, titulo: String): MediaItem =
        MediaItem.Builder().setMediaId(id).setMediaMetadata(
            MediaMetadata.Builder().setTitle(titulo).setIsBrowsable(true).setIsPlayable(false).setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS).build()
        ).build()

    private fun Emisora.aMediaItemAuto(tituloCustom: String? = null): MediaItem =
        MediaItem.Builder().setMediaId(id).setUri(streamUrl).setMediaMetadata(
            MediaMetadata.Builder().setTitle(tituloCustom ?: nombre).setSubtitle("$frecuencia · $genero").setIsBrowsable(false).setIsPlayable(true).setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION).build()
        ).build()

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = mediaLibrarySession

    override fun onTaskRemoved(rootIntent: android.content.Intent?) {
        val player = mediaLibrarySession?.player
        if (player == null || !player.playWhenReady) {
            stopSelf()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        equalizerManager.liberar()
        serviceScope.cancel()
        mediaLibrarySession?.run {
            player.release()
            release()
            mediaLibrarySession = null
        }
        super.onDestroy()
    }
}