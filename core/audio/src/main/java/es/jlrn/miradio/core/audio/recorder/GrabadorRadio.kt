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
            val esHls = emisora.streamUrl.contains(".m3u8", true)
            val ext = when {
                esHls -> "ts"
                emisora.streamUrl.contains(".mp3", true) -> "mp3"
                else -> "aac"
            }
            val mime = when (ext) {
                "ts" -> "audio/mp2t"
                "mp3" -> "audio/mpeg"
                else -> "audio/aac"
            }
            val nombreArchivo = "${limpio}_$fecha.$ext"

            try {
                val outputStream = abrirSalidaMediaStore(nombreArchivo, mime)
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
    fun listarGrabaciones(): List<Emisora> {
        val resultado = mutableListOf<Emisora>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val proyeccion = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.DISPLAY_NAME,
                MediaStore.Audio.Media.SIZE,
                MediaStore.Audio.Media.DATE_ADDED
            )
            val seleccion = "${MediaStore.Audio.Media.RELATIVE_PATH} LIKE ?"
            val args = arrayOf("%NRadio%")
            val orden = "${MediaStore.Audio.Media.DATE_ADDED} DESC"
            try {
                context.contentResolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    proyeccion,
                    seleccion,
                    args,
                    orden
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                    val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val nombreArchivo = cursor.getString(nameCol) ?: "Grabacion"
                        val tamKb = (cursor.getLong(sizeCol) / 1024L).coerceAtLeast(1L)
                        val contentUri = android.content.ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id).toString()
                        val nombreLimpio = nombreArchivo.substringBeforeLast(".")
                        resultado.add(
                            Emisora(
                                id = "rec_$id",
                                frecuencia = "${tamKb} KB",
                                nombre = nombreLimpio,
                                streamUrl = contentUri,
                                genero = "Grabación local",
                                provincia = "Archivo"
                            )
                        )
                    }
                }
            } catch (_: Exception) { }
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "NRadio")
            dir.listFiles()?.sortedByDescending { it.lastModified() }?.forEach { f ->
                resultado.add(
                    Emisora(
                        id = "rec_${f.name}",
                        frecuencia = "${(f.length() / 1024L).coerceAtLeast(1L)} KB",
                        nombre = f.nameWithoutExtension,
                        streamUrl = android.net.Uri.fromFile(f).toString(),
                        genero = "Grabación local",
                        provincia = "Archivo"
                    )
                )
            }
        }
        return resultado
    }

    fun eliminarGrabacion(emisora: Emisora) {
        try {
            val uri = android.net.Uri.parse(emisora.streamUrl)
            if (uri.scheme == "content") {
                context.contentResolver.delete(uri, null, null)
            } else if (uri.scheme == "file" && uri.path != null) {
                File(uri.path!!).delete()
            }
        } catch (_: Exception) { }
    }
}