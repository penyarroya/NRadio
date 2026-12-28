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
                            frecuenciaNumerica = obj.optDouble("frecuenciaNumerica", 90.0).toFloat(),
                            pais = obj.optString("pais", "España"),
                            provincia = obj.optString("provincia", "Nacional")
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

    override fun obtenerEmisoras(codigoPais: String, provincia: String): Flow<List<Emisora>> = flow {
        val esEspana = codigoPais.equals("ES", ignoreCase = true)
        var base = if (esEspana) {
            val todasEs = cargarCatalogoLocalJson()
            when (provincia) {
                "Todas" -> todasEs
                "Nacional" -> todasEs.filter { it.provincia.equals("Nacional", true) }
                else -> todasEs.filter { it.provincia.equals(provincia, true) || it.provincia.equals("Nacional", true) }
            }
        } else emptyList()

        if (base.isNotEmpty()) emit(base)

        if (esEspana) {
            actualizarCatalogoEnCaliente()?.let { actualizado ->
                base = when (provincia) {
                    "Todas" -> actualizado
                    "Nacional" -> actualizado.filter { it.provincia.equals("Nacional", true) }
                    else -> actualizado.filter { it.provincia.equals(provincia, true) || it.provincia.equals("Nacional", true) }
                }
                emit(base)
            }
        }

        try {
            val remotasCrudas = api.obtenerEmisorasPorZona(codigoPais = codigoPais, provincia = null, limite = 160)
            val palabrasClave = when (provincia) {
                "Barcelona" -> listOf("barcelona", "catalunya", "catalonia", "rac1", "flaix", "icat", "betevé", "beteve", "badalona", "sabadell", "terrassa")
                "Cataluña" -> listOf("catalunya", "catalonia", "barcelona", "girona", "tarragona", "lleida", "rac1", "flaix", "icat", "3cat")
                "Madrid" -> listOf("madrid", "telemadrid", "onda madrid", "esradio", "intereconomia", "gestiona", "alcala", "getafe")
                "Valencia" -> listOf("valencia", "alicante", "castellon", "apunt", "à punt", "levante", "plaza radio")
                "Andalucía" -> listOf("andalucia", "andalusia", "sevilla", "malaga", "granada", "cordoba", "cadiz", "canal sur", "flamenco", "radiolé")
                "Galicia" -> listOf("galicia", "galega", "coruña", "coruna", "vigo", "santiago", "lugo", "ourense", "pontevedra")
                "País Vasco" -> listOf("vasco", "euskadi", "basque", "bilbao", "donostia", "san sebastian", "vitoria", "eitb", "gaztea")
                else -> emptyList()
            }

            val remotas = remotasCrudas.mapNotNull { it.aDominio(codigoPais, provincia) }.filter { em ->
                if (provincia == "Todas" || provincia == "Nacional" || palabrasClave.isEmpty()) true
                else {
                    val texto = "${em.nombre} ${em.provincia} ${em.genero}".lowercase()
                    palabrasClave.any { kw -> texto.contains(kw) }
                }
            }

            if (remotas.isNotEmpty()) {
                val existentes = base.map { it.nombre.lowercase() }.toSet()
                val nuevas = remotas.filter { it.nombre.lowercase() !in existentes }
                emit(base + nuevas)
            } else if (base.isEmpty()) {
                emit(emptyList())
            }
        } catch (_: Exception) {
            if (base.isEmpty()) emit(emptyList())
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun buscarEmisoras(consulta: String): List<Emisora> = withContext(Dispatchers.IO) {
        val q = consulta.trim()
        val base = cargarCatalogoLocalJson()
        if (q.isEmpty()) return@withContext base
        val locales = base.filter {
            it.nombre.contains(q, ignoreCase = true) ||
                it.frecuencia.contains(q, ignoreCase = true) ||
                it.provincia.contains(q, ignoreCase = true) ||
                it.genero.contains(q, ignoreCase = true)
        }
        try {
            val remotas = api.buscarEmisoras(nombre = q, limite = 40).mapNotNull { it.aDominio("ES", "Todas") }
            (locales + remotas).distinctBy { it.streamUrl }
        } catch (_: Exception) {
            locales
        }
    }

    private fun RadioStationDto.aDominio(codigoPais: String, provFiltro: String): Emisora? {
        val url = urlResuelta?.trim() ?: return null
        if (activa != 1 || !url.startsWith("http", ignoreCase = true)) return null
        val regexFm = Regex("""(\d{2,3}[.,]\d)\s*(FM|MHz)?""", RegexOption.IGNORE_CASE)
        val match = regexFm.find(nombre)
        val numFreq = match?.groupValues?.get(1)?.replace(',', '.')?.toFloatOrNull()
        val freq = numFreq?.let { "$it MHz" } ?: "DIGITAL"
        val cat = tags?.split(",")?.firstOrNull()?.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() } ?: "General"
        val provFinal = estado?.takeIf { it.isNotBlank() } ?: if (provFiltro != "Todas") provFiltro else "Nacional"
        return Emisora(
            id = id,
            frecuencia = freq,
            nombre = nombre.trim(),
            streamUrl = url,
            genero = cat,
            banda = BandaRadio.FM,
            frecuenciaNumerica = numFreq ?: 98.0f,
            pais = codigoPais,
            provincia = provFinal
        )
    }
}