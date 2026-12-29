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
import java.text.Normalizer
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

    private fun String.normalizar(): String =
        Normalizer.normalize(this, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase()
            .trim()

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
    private fun keywordsComunidad(comunidad: String): List<String> = when (comunidad.normalizar()) {
        "cataluna", "barcelona" -> listOf("catalunya", "catalonia", "barcelona", "girona", "tarragona", "lleida", "rac1", "rac105", "flaix", "icat", "beteve", "badalona", "sabadell", "terrassa", "cornella", "3cat")
        "madrid" -> listOf("madrid", "telemadrid", "onda madrid", "esradio", "intereconomia", "gestiona", "alcala", "getafe", "leganes", "mostoles")
        "valencia" -> listOf("valencia", "alicante", "alacant", "castellon", "castello", "apunt", "a punt", "levante", "plaza radio", "elche", "benidorm")
        "andalucia" -> listOf("andalucia", "andalusia", "sevilla", "malaga", "granada", "cordoba", "cadiz", "huelva", "jaen", "almeria", "canal sur", "flamenco", "radiole", "marbella")
        "galicia" -> listOf("galicia", "galega", "coruna", "vigo", "santiago", "lugo", "ourense", "pontevedra", "ferrol")
        "pais vasco" -> listOf("vasco", "euskadi", "basque", "bilbao", "donostia", "san sebastian", "vitoria", "gasteiz", "eitb", "gaztea", "radio euskadi")
        "aragon" -> listOf("aragon", "zaragoza", "huesca", "teruel")
        "castilla y leon" -> listOf("castilla", "leon", "valladolid", "burgos", "salamanca", "segovia", "avila", "soria", "palencia", "zamora")
        "canarias" -> listOf("canarias", "tenerife", "gran canaria", "las palmas", "lanzarote", "fuerteventura", "canaria")
        "murcia" -> listOf("murcia", "cartagena", "lorca", "onda regional")
        "baleares" -> listOf("baleares", "balears", "mallorca", "menorca", "ibiza", "eivissa", "palma", "ib3")
        else -> emptyList()
    }

    private fun filtrarLocalesPorZona(lista: List<Emisora>, provincia: String): List<Emisora> {
        if (provincia == "Todas") return lista
        if (provincia == "Nacional") return lista.filter { it.provincia.equals("Nacional", true) }
        val kws = keywordsComunidad(provincia)
        return lista.filter { em ->
            em.provincia.equals("Nacional", true) ||
                em.provincia.normalizar().contains(provincia.normalizar()) ||
                kws.any { kw -> "${em.nombre} ${em.provincia}".normalizar().contains(kw) }
        }
    }

    override fun obtenerEmisoras(codigoPais: String, provincia: String): Flow<List<Emisora>> = flow {
        val esEspana = codigoPais.equals("ES", ignoreCase = true)
        val catalogoCompleto = if (esEspana) cargarCatalogoLocalJson() else emptyList()
        var base = if (esEspana) filtrarLocalesPorZona(catalogoCompleto, provincia) else emptyList()

        if (base.isNotEmpty()) emit(base)

        if (esEspana) {
            actualizarCatalogoEnCaliente()?.let { actualizado ->
                base = filtrarLocalesPorZona(actualizado, provincia)
                emit(base)
            }
        }

        try {
            val limiteApi = if (esEspana) 220 else 90
            val remotasCrudas = api.obtenerEmisorasPorZona(codigoPais = codigoPais, provincia = null, limite = limiteApi)
            val kws = if (esEspana) keywordsComunidad(provincia) else emptyList()

            val remotas = remotasCrudas.mapNotNull { it.aDominio(codigoPais, provincia) }.filter { em ->
                if (!esEspana || provincia == "Todas") true
                else if (provincia == "Nacional") {
                    val t = "${em.nombre} ${em.provincia}".normalizar()
                    t.contains("nacional") || t.contains("espana") || t.contains("rne") || t.contains("ser ") || t.contains("cope") || t.contains("onda cero") || t.contains("los40")
                } else {
                    val texto = "${em.nombre} ${em.provincia} ${em.genero}".normalizar()
                    kws.any { kw -> texto.contains(kw) }
                }
            }

            if (remotas.isNotEmpty()) {
                val existentes = base.map { it.streamUrl.lowercase() }.toSet()
                val nuevas = remotas.filter { it.streamUrl.lowercase() !in existentes }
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
        val qNorm = q.normalizar()
        val locales = base.filter {
            it.nombre.normalizar().contains(qNorm) ||
                it.frecuencia.normalizar().contains(qNorm) ||
                it.provincia.normalizar().contains(qNorm) ||
                it.genero.normalizar().contains(qNorm)
        }
        try {
            val remotas = api.buscarEmisoras(nombre = q, limite = 50).mapNotNull { it.aDominio("ES", "Todas") }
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
        val provFinal = estado?.takeIf { it.isNotBlank() } ?: if (provFiltro != "Todas") provFiltro else codigoPais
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