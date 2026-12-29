package es.jlrn.miradio.core.network.repository

import es.jlrn.miradio.core.domain.model.BandaRadio
import es.jlrn.miradio.core.domain.model.Emisora
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

internal object TdtChannelsParser {

    private val tdtRadioUrl = "https://www.tdtchannels." + "com/lists/radio.json"

    fun descargarEmisorasEspana(okHttpClient: OkHttpClient): List<Emisora> {
        return try {
            val req = Request.Builder()
                .url(tdtRadioUrl)
                .header("User-Agent", "NRadio-Android/6.4")
                .build()

            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val body = resp.body?.string() ?: return emptyList()
                parsearJsonTdt(body)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parsearJsonTdt(jsonTexto: String): List<Emisora> {
        val resultado = mutableListOf<Emisora>()
        val root = JSONObject(jsonTexto)
        val countries = root.optJSONArray("countries") ?: return emptyList()

        for (c in 0 until countries.length()) {
            val countryObj = countries.getJSONObject(c)
            val countryName = countryObj.optString("name", "")
            if (!countryName.contains("Spain", true) && !countryName.contains("España", true)) continue

            val ambits = countryObj.optJSONArray("ambits") ?: continue
            for (a in 0 until ambits.length()) {
                val ambitObj = ambits.getJSONObject(a)
                val ambitoRaw = ambitObj.optString("name", "Nacional").trim()
                val provinciaEtiqueta = if (ambitoRaw.equals("Nacionales", true) || ambitoRaw.equals("Generalistas", true)) "Nacional" else ambitoRaw

                val channels = ambitObj.optJSONArray("channels") ?: continue
                for (ch in 0 until channels.length()) {
                    val chObj = channels.getJSONObject(ch)
                    val nombre = chObj.optString("name", "").trim()
                    if (nombre.isEmpty()) continue

                    val options = chObj.optJSONArray("options") ?: continue
                    var urlValida: String? = null
                    for (o in 0 until options.length()) {
                        val optObj = options.getJSONObject(o)
                        val format = optObj.optString("format", "")
                        val url = optObj.optString("url", "").trim()
                        if (url.startsWith("http", true) &&
                            !url.endsWith(".pls", true) &&
                            !url.endsWith(".m3u", true) &&
                            !url.endsWith(".html", true) &&
                            (format.equals("m3u8", true) || format.equals("mp3", true) || format.equals("aac", true) || url.contains(".m3u8", true) || url.contains(".mp3", true) || url.contains(".aac", true))
                        ) {
                            urlValida = url
                            break
                        }
                    }

                    if (urlValida != null) {
                        resultado.add(
                            Emisora(
                                id = "tdt_${nombre.lowercase().hashCode()}",
                                frecuencia = "DIGITAL",
                                nombre = nombre,
                                streamUrl = urlValida,
                                genero = if (provinciaEtiqueta == "Nacional") "Generalista" else "Regional / Local",
                                banda = BandaRadio.FM,
                                frecuenciaNumerica = 98.0f,
                                pais = "ES",
                                provincia = provinciaEtiqueta
                            )
                        )
                    }
                }
            }
        }
        return resultado.distinctBy { it.streamUrl.lowercase() }
    }
}