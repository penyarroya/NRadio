package es.jlrn.miradio.core.network.repository

import android.content.Context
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
import org.json.JSONArray
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class EmisorasRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: RadioBrowserApi,
    private val okHttpClient: OkHttpClient
) : EmisorasRepository {

    private val cacheFile = File(context.filesDir, "emisoras_cache.json")
    private val remoteCatalogUrl = "https://raw.githubusercontent." + "com/penyarroya/NRadio/main/app/src/main/assets/emisoras_default.json"

    private fun parsearJsonNativo(jsonTexto: String): List<Emisora> {
        return try {
            val array = JSONArray(jsonTexto)
            val resultado = mutableListOf<Emisora>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val url = obj.optString("streamUrl").trim()
                if (url.startsWith("http", ignoreCase = true)) {
                    val bandaStr = obj.optString("banda", "FM")
                    resultado.add(
                        Emisora(
                            id = obj.optString("id", url.hashCode().toString()),
                            frecuencia = obj.optString("frecuencia", "FM"),
                            nombre = obj.optString("nombre", "Emisora"),
                            streamUrl = url,
                            genero = obj.optString("genero", "General"),
                            banda = if (bandaStr.equals("AM", true)) BandaRadio.AM else BandaRadio.FM,
                            frecuenciaNumerica = obj.optDouble("frecuenciaNumerica", 90.0).toFloat()
                        )
                    )
                }
            }
            resultado
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun cargarCatalogoLocalJson(): List<Emisora> {
        val desdeCache = if (cacheFile.exists() && cacheFile.lastModified() > System.currentTimeMillis() - 3600_000L) parsearJsonNativo(cacheFile.readText()) else emptyList()
        if (desdeCache.isNotEmpty()) return desdeCache
        val desdeAssets = context.assets.open("emisoras_default.json").bufferedReader().use { it.readText() }
        return parsearJsonNativo(desdeAssets)
    }

    private fun actualizarCatalogoEnCaliente(): List<Emisora>? {
        return try {
            val req = Request.Builder().url(remoteCatalogUrl).build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                val validas = parsearJsonNativo(body)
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
            val remotas = api.obtenerEmisorasEspana(limite = 45).mapNotNull { it.aDominio() }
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
            val remotas = api.buscarEmisoras(nombre = q, limite = 50).mapNotNull { it.aDominio() }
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