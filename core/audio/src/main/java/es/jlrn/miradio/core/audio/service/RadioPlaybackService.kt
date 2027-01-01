package es.jlrn.miradio.core.audio.service

import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLivePlaybackSpeedControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.AndroidEntryPoint
import es.jlrn.miradio.core.audio.dsp.EcualizadorHardware
import es.jlrn.miradio.core.domain.model.BandaRadio
import es.jlrn.miradio.core.domain.repository.EmisorasRepository
import es.jlrn.miradio.core.domain.repository.FavoritosRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@AndroidEntryPoint
class RadioPlaybackService : MediaLibraryService() {

    @Inject internal lateinit var equalizerManager: EcualizadorHardware
    @Inject lateinit var emisorasRepository: EmisorasRepository
    @Inject lateinit var favoritosRepository: FavoritosRepository

    private var mediaLibrarySession: MediaLibrarySession? = null
    private lateinit var player: ExoPlayer
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val okHttpClient = OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36")
                    .build()
                chain.proceed(req)
            }
            .build()

        val httpFactory = OkHttpDataSource.Factory(okHttpClient)
        val hybridFactory = DefaultDataSource.Factory(this, httpFactory)
        val hlsFactory = HlsMediaSource.Factory(hybridFactory).setAllowChunklessPreparation(true)
        val progressiveFactory = DefaultMediaSourceFactory(hybridFactory)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val speedControl = DefaultLivePlaybackSpeedControl.Builder()
            .setFallbackMinPlaybackSpeed(1.0f)
            .setFallbackMaxPlaybackSpeed(1.0f)
            .build()

        player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(progressiveFactory)
            .setLivePlaybackSpeedControl(speedControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        player.setPlaybackSpeed(1.0f)
        player.playWhenReady = true
        equalizerManager.vincularSesion(player.audioSessionId)
        mediaLibrarySession = MediaLibrarySession.Builder(this, player, BibliotecaCallback()).build()
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "ACTION_DESPERTADOR_PLAY") {
            getSharedPreferences("nradio_ui_prefs", android.content.Context.MODE_PRIVATE).edit().remove("alarma_hora").apply()
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                val nm = getSystemService(android.app.NotificationManager::class.java)
                val ch = android.app.NotificationChannel("nradio_alarm", "Despertador NRadio", android.app.NotificationManager.IMPORTANCE_HIGH)
                nm.createNotificationChannel(ch)
                val notif = android.app.Notification.Builder(this, "nradio_alarm")
                    .setContentTitle("NRadio Despertador")
                    .setContentText("Encendiendo radio programada...")
                    .setSmallIcon(android.R.drawable.ic_media_play)
                    .build()
                runCatching { startForeground(9101, notif) }
            }
            serviceScope.launch {
                val em = favoritosRepository.observarTodasFavoritas().first().firstOrNull()
                    ?: emisorasRepository.obtenerEmisoras().first().firstOrNull()
                if (em != null) {
                    val item = MediaItem.Builder().setMediaId(em.id).setUri(em.streamUrl).build()
                    player.setMediaItem(item)
                    player.prepare()
                    player.play()
                }
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = mediaLibrarySession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = mediaLibrarySession?.player
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0) {
            stopSelf()
        }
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

    private inner class BibliotecaCallback : MediaLibrarySession.Callback {

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>
        ): ListenableFuture<MutableList<MediaItem>> {
            val actualizados = mediaItems.map { item ->
                val uri = item.localConfiguration?.uri ?: item.requestMetadata.mediaUri
                if (uri != null) item.buildUpon().setUri(uri).build() else item
            }.toMutableList()
            return Futures.immediateFuture(actualizados)
        }

        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val root = MediaItem.Builder()
                .setMediaId("root_nradio")
                .setMediaMetadata(
                    androidx.media3.common.MediaMetadata.Builder()
                        .setIsBrowsable(true)
                        .setIsPlayable(false)
                        .setTitle("NRadio")
                        .build()
                )
                .build()
            return Futures.immediateFuture(LibraryResult.ofItem(root, params))
        }

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            val future = com.google.common.util.concurrent.SettableFuture.create<LibraryResult<ImmutableList<MediaItem>>>()
            serviceScope.launch {
                val items = when (parentId) {
                    "root_nradio" -> listOf(
                        crearNodoCarpeta("cat_fav", "Favoritas"),
                        crearNodoCarpeta("cat_fm", "Banda FM"),
                        crearNodoCarpeta("cat_am", "Banda AM / Onda Media")
                    )
                    "cat_fav" -> favoritosRepository.observarTodasFavoritas().first().map { crearNodoEmisora(it) }
                    "cat_fm" -> emisorasRepository.obtenerEmisoras().first().filter { it.banda == BandaRadio.FM }.map { crearNodoEmisora(it) }
                    "cat_am" -> emisorasRepository.obtenerEmisoras().first().filter { it.banda == BandaRadio.AM }.map { crearNodoEmisora(it) }
                    else -> emptyList()
                }
                future.set(LibraryResult.ofItemList(ImmutableList.copyOf(items), params))
            }
            return future
        }

        private fun crearNodoCarpeta(id: String, titulo: String): MediaItem = MediaItem.Builder()
            .setMediaId(id)
            .setMediaMetadata(
                androidx.media3.common.MediaMetadata.Builder()
                    .setIsBrowsable(true)
                    .setIsPlayable(false)
                    .setTitle(titulo)
                    .build()
            )
            .build()

        private fun crearNodoEmisora(em: es.jlrn.miradio.core.domain.model.Emisora): MediaItem = MediaItem.Builder()
            .setMediaId(em.id)
            .setUri(em.streamUrl)
            .setMediaMetadata(
                androidx.media3.common.MediaMetadata.Builder()
                    .setIsBrowsable(false)
                    .setIsPlayable(true)
                    .setTitle(em.nombre)
                    .setSubtitle("${em.frecuencia} • ${em.genero}")
                    .build()
            )
            .build()
    }
}