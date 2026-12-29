package es.jlrn.miradio.core.audio.recorder

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import dagger.hilt.android.qualifiers.ApplicationContext
import es.jlrn.miradio.core.domain.model.Emisora
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GrabadorRadio @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var jobGrabacion: Job? = null
    private var jobContador: Job? = null

    private val _grabando = MutableStateFlow(false)
    val grabando: StateFlow<Boolean> = _grabando.asStateFlow()

    private val _segundosGrabacion = MutableStateFlow(0)
    val segundosGrabacion: StateFlow<Int> = _segundosGrabacion.asStateFlow()

    fun alternarGrabacion(emisora: Emisora?) {
        if (_grabando.value) detenerGrabacion()
        else if (emisora != null) iniciarGrabacion(emisora)
    }

    fun iniciarGrabacion(emisora: Emisora) {
        detenerGrabacion()
        _grabando.value = true
        _segundosGrabacion.value = 0

        jobContador = scope.launch {
            while (isActive && _grabando.value) {
                delay(1000L)
                _segundosGrabacion.value += 1
            }
        }

        jobGrabacion = scope.launch {
            val limpio = emisora.nombre.replace(Regex("[^a-zA-Z0-9áéíóúÁÉÍÓÚñÑ_-]"), "_").take(24)
            val fecha = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.getDefault()).format(Date())
            val ext = if (emisora.streamUrl.contains(".mp3", true)) "mp3" else "aac"
            val nombreArchivo = "${limpio}_$fecha.$ext"

            try {
                val outputStream = abrirSalidaMediaStore(nombreArchivo, if (ext == "mp3") "audio/mpeg" else "audio/aac")
                outputStream?.use { out ->
                    if (emisora.streamUrl.contains(".m3u8", true)) {
                        grabarHls(emisora.streamUrl, out)
                    } else {
                        grabarStreamDirecto(emisora.streamUrl, out)
                    }
                }
            } catch (_: Exception) {
            } finally {
                _grabando.value = false
                jobContador?.cancel()
            }
        }
    }

    fun detenerGrabacion() {
        _grabando.value = false
        jobGrabacion?.cancel()
        jobContador?.cancel()
        jobGrabacion = null
        jobContador = null
        _segundosGrabacion.value = 0
    }

    private fun grabarStreamDirecto(url: String, out: java.io.OutputStream) {
        val req = Request.Builder().url(url).header("User-Agent", "Mozilla/5.0").build()
        okHttpClient.newCall(req).execute().use { resp ->
            val input = resp.body?.byteStream() ?: return
            val buffer = ByteArray(8192)
            while (_grabando.value) {
                val leidos = input.read(buffer)
                if (leidos <= 0) break
                out.write(buffer, 0, leidos)
            }
            out.flush()
        }
    }

    private suspend fun grabarHls(masterUrl: String, out: java.io.OutputStream) {
        val descargados = HashSet<String>()
        var playlistUrl = masterUrl
        while (_grabando.value) {
            val texto = descargarTexto(playlistUrl) ?: break
            val base = playlistUrl.substringBeforeLast("/") + "/"
            val lineas = texto.lines().map { it.trim() }.filter { it.isNotEmpty() }

            val subPlaylist = lineas.firstOrNull { !it.startsWith("#") && it.contains(".m3u8", true) }
            if (subPlaylist != null) {
                playlistUrl = if (subPlaylist.startsWith("http")) subPlaylist else base + subPlaylist
                continue
            }

            val segmentos = lineas.filter { !it.startsWith("#") }
            for (seg in segmentos) {
                if (!_grabando.value) break
                val segUrl = if (seg.startsWith("http")) seg else base + seg
                if (descargados.add(segUrl)) {
                    try {
                        val req = Request.Builder().url(segUrl).build()
                        okHttpClient.newCall(req).execute().use { r ->
                            r.body?.bytes()?.let { out.write(it) }
                        }
                        out.flush()
                    } catch (_: Exception) { }
                }
            }
            delay(2500L)
        }
    }

    private fun descargarTexto(url: String): String? = try {
        val req = Request.Builder().url(url).build()
        okHttpClient.newCall(req).execute().use { if (it.isSuccessful) it.body?.string() else null }
    } catch (_: Exception) { null }

    private fun abrirSalidaMediaStore(nombreArchivo: String, mime: String): java.io.OutputStream? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, nombreArchivo)
                put(MediaStore.Audio.Media.MIME_TYPE, mime)
                put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/NRadio")
            }
            val uri = context.contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
            uri?.let { context.contentResolver.openOutputStream(it) }
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "NRadio").apply { mkdirs() }
            FileOutputStream(File(dir, nombreArchivo))
        }
    }
}