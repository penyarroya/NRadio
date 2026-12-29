package es.jlrn.miradio.core.network.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import es.jlrn.miradio.core.domain.model.BandaRadio
import es.jlrn.miradio.core.domain.model.Emisora
import es.jlrn.miradio.core.domain.model.GeografiaEspana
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
    private fun keywordsZona(comunidad: String, provincia: String): List<String> {
        val baseList = mutableListOf<String>()
        val zonas = if (provincia != "Todas" && provincia != "Nacional") listOf(provincia)
        else if (comunidad != "Todas" && comunidad != "Nacional") listOf(comunidad) + GeografiaEspana.provinciasDe(comunidad).filter { it != "Todas" }
        else emptyList()

        for (z in zonas) {
            val zn = z.normalizar()
            baseList.add(zn)
            when (zn) {
                "barcelona" -> baseList.addAll(listOf("rac1", "rac105", "flaix", "icat", "beteve", "cornella", "badalona", "sabadell", "terrassa", "mataro", "hospitalet", "catalunya", "3cat"))
                "cataluna" -> baseList.addAll(listOf("catalunya", "catalonia", "rac1", "flaix", "icat", "3cat"))
                "illes balears" -> baseList.addAll(listOf("baleares", "balears", "mallorca", "menorca", "ibiza", "eivissa", "palma", "ib3"))
                "a coruna" -> baseList.addAll(listOf("coruna", "la coruna", "santiago", "ferrol", "galega", "galicia"))
                "pontevedra" -> baseList.addAll(listOf("vigo", "pontevedra", "galega"))
                "alava" -> baseList.addAll(listOf("araba", "vitoria", "gasteiz", "eitb"))
                "gipuzkoa" -> baseList.addAll(listOf("guipuzcoa", "donostia", "san sebastian", "eitb", "gaztea"))
                "bizkaia" -> baseList.addAll(listOf("vizcaya", "bilbao", "eitb", "radio euskadi"))
                "madrid" -> baseList.addAll(listOf("telemadrid", "onda madrid", "esradio", "alcala", "getafe", "leganes"))
                "sevilla" -> baseList.addAll(listOf("canal sur", "andalucia", "radiole"))
                "malaga" -> baseList.addAll(listOf("marbella", "costa del sol", "canal sur"))
                "valencia" -> baseList.addAll(listOf("apunt", "a punt", "levante", "plaza radio"))
                "alicante" -> baseList.addAll(listOf("alacant", "elche", "benidorm"))
                "castellon" -> baseList.addAll(listOf("castello", "vila-real"))
                "asturias" -> baseList.addAll(listOf("oviedo", "gijon", "rtpa"))
                "cantabria" -> baseList.addAll(listOf("santander", "torrelavega"))
                "la rioja" -> baseList.addAll(listOf("logrono", "rioja"))
                "navarra" -> baseList.addAll(listOf("pamplona", "iruna", "euskalerria"))
                "murcia" -> baseList.addAll(listOf("cartagena", "lorca", "onda regional"))
                "las palmas" -> baseList.addAll(listOf("gran canaria", "lanzarote", "fuerteventura", "canarias"))
                "santa cruz de tenerife" -> baseList.addAll(listOf("tenerife", "la palma", "gomera", "hierro", "canarias"))
            }
        }
        return baseList.distinct()
    }

    private fun filtrarLocales(lista: List<Emisora>, comunidad: String, provincia: String): List<Emisora> {
        if (comunidad == "Todas" && provincia == "Todas") return lista
        if (comunidad == "Nacional" || provincia == "Nacional") return lista.filter { it.provincia.equals("Nacional", true) }
        val kws = keywordsZona(comunidad, provincia)
        return lista.filter { em ->
            em.provincia.equals("Nacional", true) || kws.any { kw -> "${em.nombre} ${em.provincia}".normalizar().contains(kw) }
        }
    }

    override fun obtenerEmisoras(codigoPais: String, comunidad: String, provincia: String): Flow<List<Emisora>> = flow {
        val esEspana = codigoPais.equals("ES", ignoreCase = true)
        val catalogoCompleto = if (esEspana) cargarCatalogoLocalJson() else emptyList()
        var base = if (esEspana) filtrarLocales(catalogoCompleto, comunidad, provincia) else emptyList()
        if (base.isNotEmpty()) emit(base)

        if (esEspana) {
            actualizarCatalogoEnCaliente()?.let { actualizado ->
                base = filtrarLocales(actualizado, comunidad, provincia)
                emit(base)
            }
            val tdtLista = TdtChannelsParser.descargarEmisorasEspana(okHttpClient)
            if (tdtLista.isNotEmpty()) {
                val tdtFiltradas = filtrarLocales(tdtLista, comunidad, provincia)
                val urlsBase = base.map { it.streamUrl.lowercase() }.toSet()
                val nombresBase = base.map { it.nombre.normalizar() }.toSet()
                val nuevasTdt = tdtFiltradas.filter {
                    it.streamUrl.lowercase() !in urlsBase && it.nombre.normalizar() !in nombresBase
                }
                if (nuevasTdt.isNotEmpty()) {
                    base = base + nuevasTdt
                    emit(base)
                }
            }
        }

        try {
            val limiteApi = if (esEspana) 250 else 100
            val generales = api.obtenerEmisorasPorZona(codigoPais = codigoPais, provincia = null, limite = limiteApi)
            val localesEspecificas = if (esEspana && provincia != "Todas" && provincia != "Nacional") {
                try { api.buscarEmisoras(nombre = provincia, limite = 60) } catch (_: Exception) { emptyList() }
            } else if (esEspana && comunidad != "Todas" && comunidad != "Nacional") {
                try { api.buscarEmisoras(nombre = comunidad, limite = 60) } catch (_: Exception) { emptyList() }
            } else emptyList()
            val remotasCrudas = (localesEspecificas + generales).distinctBy { it.id }
            val kws = if (esEspana) keywordsZona(comunidad, provincia) else emptyList()

            val remotas = remotasCrudas.mapNotNull { it.aDominio(codigoPais, comunidad, provincia) }.filter { em ->
                if (!esEspana || (comunidad == "Todas" && provincia == "Todas")) true
                else if (comunidad == "Nacional" || provincia == "Nacional") {
                    val t = "${em.nombre} ${em.provincia}".normalizar()
                    t.contains("nacional") || t.contains("espana") || t.contains("rne") || t.contains("ser ") || t.contains("cope") || t.contains("onda cero") || t.contains("los40")
                } else {
                    val texto = "${em.nombre} ${em.provincia} ${em.genero}".normalizar()
                    kws.any { kw -> texto.contains(kw) }
                }
            }

            if (remotas.isNotEmpty()) {
                val existentes = base.map { it.streamUrl.lowercase() }.toSet(); val nombresExistentes = base.map { it.nombre.normalizar() }.toSet()
                val nuevas = remotas.filter { it.streamUrl.lowercase() !in existentes && it.nombre.normalizar() !in nombresExistentes && listOf("cope sevilla", "herri irratia", "radio popular", "onda vasca").none { bl -> it.nombre.normalizar().contains(bl) } }
                emit(base + nuevas)
            } else if (base.isEmpty()) emit(emptyList())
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
            it.nombre.normalizar().contains(qNorm) || it.frecuencia.normalizar().contains(qNorm) ||
                it.provincia.normalizar().contains(qNorm) || it.genero.normalizar().contains(qNorm)
        }
        try {
            val remotas = api.buscarEmisoras(nombre = q, limite = 50).mapNotNull { it.aDominio("ES", "Todas", "Todas") }
            (locales + remotas).distinctBy { it.streamUrl }
        } catch (_: Exception) { locales }
    }

    private fun RadioStationDto.aDominio(codigoPais: String, comFiltro: String, provFiltro: String): Emisora? {
        val url = urlResuelta?.trim() ?: return null
        if (activa != 1 || !url.startsWith("http", ignoreCase = true) || url.endsWith(".pls", true) || url.endsWith(".m3u", true) || url.endsWith(".html", true) || nombre.equals("Local News", ignoreCase = true)) return null
        val regexFm = Regex("""(\d{2,3}[.,]\d)\s*(FM|MHz)?""", RegexOption.IGNORE_CASE)
        val match = regexFm.find(nombre)
        val numFreq = match?.groupValues?.get(1)?.replace(',', '.')?.toFloatOrNull()
        val freq = numFreq?.let { "$it MHz" } ?: "DIGITAL"
        val cat = tags?.split(",")?.firstOrNull()?.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() } ?: "General"
        val provFinal = when {
            !estado.isNullOrBlank() -> estado
            provFiltro != "Todas" -> provFiltro
            comFiltro != "Todas" -> comFiltro
            else -> codigoPais
        }
        return Emisora(id = id, frecuencia = freq, nombre = nombre.trim(), streamUrl = url, genero = cat,
            banda = BandaRadio.FM, frecuenciaNumerica = numFreq ?: 98.0f, pais = codigoPais, provincia = provFinal)
    }
}