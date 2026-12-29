package es.jlrn.miradio.core.audio.controller

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import dagger.hilt.android.qualifiers.ApplicationContext
import es.jlrn.miradio.core.audio.dsp.EcualizadorHardware
import es.jlrn.miradio.core.audio.hardware.DetectorAuriculares
import es.jlrn.miradio.core.audio.recorder.GrabadorRadio
import es.jlrn.miradio.core.audio.service.RadioPlaybackService
import es.jlrn.miradio.core.domain.audio.RadioAudioController
import es.jlrn.miradio.core.domain.model.Emisora
import es.jlrn.miradio.core.domain.model.EstadoReproduccion
import es.jlrn.miradio.core.domain.model.PerfilEcualizador
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class RadioAudioControllerImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val ecualizador: EcualizadorHardware,
    private val detectorAuriculares: DetectorAuriculares,
    private val grabadorRadio: GrabadorRadio
) : RadioAudioController {

    private val _estado = MutableStateFlow<EstadoReproduccion>(EstadoReproduccion.Detenido)
    override val estado: StateFlow<EstadoReproduccion> = _estado.asStateFlow()

    private val _perfilEcualizador = MutableStateFlow(PerfilEcualizador.PLANA)
    override val perfilEcualizador: StateFlow<PerfilEcualizador> = _perfilEcualizador.asStateFlow()
    override val auricularesConectados: StateFlow<Boolean> = detectorAuriculares.auricularesConectados
    override val grabando: StateFlow<Boolean> = grabadorRadio.grabando
    override val segundosGrabacion: StateFlow<Int> = grabadorRadio.segundosGrabacion
    private val _metadatosDirecto = MutableStateFlow("")
    override val metadatosDirecto: StateFlow<String> = _metadatosDirecto.asStateFlow()

    private var mediaController: MediaController? = null
    private var emisoraActual: Emisora? = null
    private var accionPendiente: (() -> Unit)? = null

    private fun conectarServicio() {
        try {
            context.startService(Intent(context, RadioPlaybackService::class.java))
        } catch (_: Exception) { }

        val sessionToken = SessionToken(
            context,
            ComponentName(context, RadioPlaybackService::class.java)
        )
        val controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture.addListener({
            try {
                val controller = controllerFuture.get()
                mediaController = controller
                registrarListeners(controller)
                accionPendiente?.invoke()
                accionPendiente = null
            } catch (e: Exception) {
                _estado.value = EstadoReproduccion.Error(
                    mensaje = "Error servicio: " + (e.localizedMessage ?: "Fallo enlace"),
                    emisora = emisoraActual
                )
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun registrarListeners(player: Player) {
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) = actualizarEstado(player)
            override fun onIsPlayingChanged(isPlaying: Boolean) = actualizarEstado(player)
            override fun onPlayerError(error: PlaybackException) {
                val detalle = error.cause?.localizedMessage ?: error.localizedMessage ?: error.errorCodeName
                _estado.value = EstadoReproduccion.Error(
                    mensaje = "Error (${error.errorCodeName}): $detalle",
                    emisora = emisoraActual
                )
            }
        })
    }

    private fun actualizarEstado(player: Player) {
        val actual = emisoraActual ?: return
        _estado.value = when {
            player.playbackState == Player.STATE_BUFFERING -> EstadoReproduccion.Cargando(actual)
            player.isPlaying -> EstadoReproduccion.Reproduciendo(actual)
            player.playbackState == Player.STATE_READY && !player.playWhenReady -> EstadoReproduccion.Pausado(actual)
            player.playbackState == Player.STATE_IDLE -> EstadoReproduccion.Detenido
            else -> _estado.value
        }
    }

    override fun sintonizar(emisora: Emisora) {
        if (!listOf("http", "file", "content").any { emisora.streamUrl.startsWith(it, ignoreCase = true) }) {
            _estado.value = EstadoReproduccion.Error("URL no válida", emisora)
            return
        }

        emisoraActual = emisora
        _metadatosDirecto.value = ""
        _estado.value = EstadoReproduccion.Cargando(emisora)

        val ejecutar = {
            val controller = mediaController
            if (controller != null) {
                val metadata = MediaMetadata.Builder()
                    .setTitle(emisora.nombre)
                    .setSubtitle(emisora.frecuencia)
                    .build()

                val mediaItem = MediaItem.Builder()
                    .setMediaId(emisora.id)
                    .setUri(emisora.streamUrl)
                    .setMediaMetadata(metadata)
                    .build()

                controller.setMediaItem(mediaItem)
                controller.prepare()
                controller.play()
            }
        }

        if (mediaController != null) ejecutar() else {
            accionPendiente = ejecutar
            conectarServicio()
        }
    }

    override fun alConectarAuriculares(accion: () -> Unit) = detectorAuriculares.alConectarAuriculares(accion)

    override fun aplicarPerfilEcualizador(perfil: PerfilEcualizador) {
        _perfilEcualizador.value = perfil
        ecualizador.aplicarPerfil(perfil)
    }

    override fun alternarGrabacion() = grabadorRadio.alternarGrabacion(emisoraActual)
    override fun obtenerGrabaciones(): List<Emisora> = grabadorRadio.listarGrabaciones()
    override fun eliminarGrabacion(emisora: Emisora) = grabadorRadio.eliminarGrabacion(emisora)

    override fun alternarPlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) controller.pause() else if (emisoraActual != null) controller.play()
    }

    override fun detener() {
        try {
            mediaController?.stop()
            mediaController?.release()
        } catch (_: Exception) { }
        grabadorRadio.detenerGrabacion()
        mediaController = null
        emisoraActual = null
        _metadatosDirecto.value = ""
        _estado.value = EstadoReproduccion.Detenido
        try {
            context.stopService(Intent(context, RadioPlaybackService::class.java))
        } catch (_: Exception) { }
    }
}