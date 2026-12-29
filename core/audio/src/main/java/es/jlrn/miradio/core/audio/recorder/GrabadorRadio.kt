package es.jlrn.miradio.core.audio.recorder

import android.content.Context
import android.net.Uri
import android.os.Environment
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
import java.io.OutputStream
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

    private fun carpetaGrabaciones(): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
        return File(base, "NRadio").apply { mkdirs() }
    }

    fun alternarGrabacion(emisora: Emisora?) {
        if (_grabando.value) detenerGrabacion()
        else if (emisora != null) iniciarGrabacion(emisora)
    }

    fun iniciarGrabacion(emisora: Emisora) {
        if (!emisora.streamUrl.startsWith("http", ignoreCase = true)) return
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
            val esHls = emisora.streamUrl.contains(".m3u8", true)
            val ext = when {
                esHls -> "ts"
                emisora.streamUrl.contains(".mp3", true) -> "mp3"
                else -> "aac"
            }
            val archivo = File(carpetaGrabaciones(), "${limpio}_$fecha.$ext")

            try {
                FileOutputStream(archivo).use { out ->
                    if (esHls) grabarHls(emisora.streamUrl, out)
                    else grabarStreamDirecto(emisora.streamUrl, out)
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

    fun listarGrabaciones(): List<Emisora> {
        val archivos = carpetaGrabaciones().listFiles()?.filter { it.isFile && it.length() > 0L } ?: return emptyList()
        return archivos.sortedByDescending { it.lastModified() }.map { f ->
            val tamKb = (f.length() / 1024L).coerceAtLeast(1L)
            Emisora(
                id = "rec_${f.name}",
                frecuencia = "${tamKb} KB",
                nombre = f.nameWithoutExtension,
                streamUrl = Uri.fromFile(f).toString(),
                genero = "Grabación local",
                provincia = "Archivo"
            )
        }
    }

    fun eliminarGrabacion(emisora: Emisora) {
        try {
            val uri = Uri.parse(emisora.streamUrl)
            if (uri.scheme == "file" && uri.path != null) {
                File(uri.path!!).delete()
            }
        } catch (_: Exception) { }
    }

    private fun grabarStreamDirecto(url: String, out: OutputStream) {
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

    private suspend fun grabarHls(masterUrl: String, out: OutputStream) {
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
}