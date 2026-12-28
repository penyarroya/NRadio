package es.jlrn.miradio.core.network.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import es.jlrn.miradio.core.domain.model.BandaRadio
import es.jlrn.miradio.core.domain.model.Emisora
import es.jlrn.miradio.core.domain.repository.EmisorasRepository
import es.jlrn.miradio.core.network.api.RadioBrowserApi
import es.jlrn.miradio.core.network.api.RadioStationDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class EmisorasRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: RadioBrowserApi,
    private val okHttpClient: OkHttpClient
) : EmisorasRepository {

    private val gson = Gson()
    private val cacheFile = File(context.filesDir, "emisoras_cache.json")
    private val remoteCatalogUrl: String? = "https://raw.githubusercontent.com/penyarroya/NRadio/main/app/src/main/assets/emisoras_default.json"

    private data class EmisoraJsonDto(
        @SerializedName("id") val id: String?,
        @SerializedName("frecuencia") val frecuencia: String?,
        @SerializedName("nombre") val nombre: String?,
        @SerializedName("streamUrl") val streamUrl: String?,
        @SerializedName("genero") val genero: String?,
        @SerializedName("banda") val banda: String?,
        @SerializedName("frecuenciaNumerica") val frecuenciaNumerica: Float?
    ) {
        fun aDominio(): Emisora? {
            val url = streamUrl?.trim() ?: return null
            if (!url.startsWith("http", ignoreCase = true)) return null
            return Emisora(
                id = id ?: url.hashCode().toString(),
                frecuencia = frecuencia ?: "FM",
                nombre = nombre ?: "Emisora",
                streamUrl = url,
                genero = genero ?: "General",
                banda = if (banda.equals("AM", true)) BandaRadio.AM else BandaRadio.FM,
                frecuenciaNumerica = frecuenciaNumerica ?: 90.0f
            )
        }
    }

    private fun cargarCatalogoLocalJson(): List<Emisora> {
        return try {
            val jsonTexto = if (cacheFile.exists()) {
                cacheFile.readText()
            } else {
                context.assets.open("emisoras_default.json").bufferedReader().use { it.readText() }
            }
            val tipo = object : TypeToken<List<EmisoraJsonDto>>() {}.type
            val lista: List<EmisoraJsonDto> = gson.fromJson(jsonTexto, tipo) ?: emptyList()
            lista.mapNotNull { it.aDominio() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun actualizarCatalogoEnCaliente(): List<Emisora>? {
        val url = remoteCatalogUrl ?: return null
        return try {
            val req = Request.Builder().url(url).build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                val tipo = object : TypeToken<List<EmisoraJsonDto>>() {}.type
                val lista: List<EmisoraJsonDto> = gson.fromJson(body, tipo) ?: return null
                val validas = lista.mapNotNull { it.aDominio() }
                if (validas.isNotEmpty()) {
                    cacheFile.writeText(body)
                    validas
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    override fun obtenerEmisoras(): Flow<List<Emisora>> = flow {
        var base = cargarCatalogoLocalJson()
        if (base.isNotEmpty()) emit(base)

        actualizarCatalogoEnCaliente()?.let { actualizado ->
            base = actualizado
            emit(base)
        }

        try {
            val remotas = api.obtenerEmisorasEspana(limite = 150).mapNotNull { it.aDominio() }
            if (remotas.isNotEmpty()) {
                val existentes = base.map { it.nombre.lowercase() }.toSet()
                val nuevas = remotas.filter { it.nombre.lowercase() !in existentes }
                emit(base + nuevas)
            }
        } catch (_: Exception) { }
    }.flowOn(Dispatchers.IO)

    override suspend fun buscarEmisoras(consulta: String): List<Emisora> = withContext(Dispatchers.IO) {
        val q = consulta.trim()
        val base = cargarCatalogoLocalJson()
        if (q.isEmpty()) return@withContext base
        val locales = base.filter {
            it.nombre.contains(q, ignoreCase = true) ||
                it.frecuencia.contains(q, ignoreCase = true) ||
                it.genero.contains(q, ignoreCase = true)
        }
        try {
            val remotas = api.buscarEmisoras(nombre = q, limite = 60).mapNotNull { it.aDominio() }
            (locales + remotas).distinctBy { it.streamUrl }
        } catch (_: Exception) {
            locales
        }
    }

    private fun RadioStationDto.aDominio(): Emisora? {
        val url = urlResuelta?.trim() ?: return null
        if (activa != 1 || !url.startsWith("http", ignoreCase = true)) return null
        val regexFm = Regex("""(\d{2,3}[.,]\d)\s*(FM|MHz)?""", RegexOption.IGNORE_CASE)
        val match = regexFm.find(nombre)
        val numFreq = match?.groupValues?.get(1)?.replace(',', '.')?.toFloatOrNull()
        val freq = numFreq?.let { "$it MHz" } ?: "DIGITAL"
        val cat = tags?.split(",")?.firstOrNull()?.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() } ?: "General"
        return Emisora(
            id = id,
            frecuencia = freq,
            nombre = nombre.trim(),
            streamUrl = url,
            genero = cat,
            banda = BandaRadio.FM,
            frecuenciaNumerica = numFreq ?: 98.0f
        )
    }
}