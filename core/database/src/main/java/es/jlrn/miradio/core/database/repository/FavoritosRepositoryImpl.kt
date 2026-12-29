package es.jlrn.miradio.core.database.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import es.jlrn.miradio.core.database.dao.RadioDao
import es.jlrn.miradio.core.database.entity.FavoritoEntity
import es.jlrn.miradio.core.database.entity.PresintoniaEntity
import es.jlrn.miradio.core.domain.model.BandaRadio
import es.jlrn.miradio.core.domain.model.Emisora
import es.jlrn.miradio.core.domain.repository.FavoritosRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class FavoritosRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: RadioDao
) : FavoritosRepository {

    private val favFile = File(context.filesDir, "favoritos_globales.json")
    private val recFile = File(context.filesDir, "historial_recientes.json")

    private val _favoritasGlobales = MutableStateFlow(cargarLista(favFile, esFav = true))
    private val _recientes = MutableStateFlow(cargarLista(recFile, esFav = false).filterNot { it.id.startsWith("rec_") })

    override fun observarIdsFavoritos(): Flow<Set<String>> =
        _favoritasGlobales.map { lista -> lista.map { it.id }.toSet() }

    override fun observarTodasFavoritas(): Flow<List<Emisora>> =
        _favoritasGlobales.asStateFlow()

    override fun observarRecientes(): Flow<List<Emisora>> =
        _recientes.asStateFlow()

    override fun observarPresintonias(): Flow<Map<Int, Emisora>> =
        dao.observarPresintonias().map { lista ->
            lista.associate {
                it.slot to Emisora(it.emisoraId, it.frecuencia, it.nombre, it.streamUrl, genero = it.genero, esFavorita = true)
            }
        }

    override suspend fun alternarFavorito(emisora: Emisora) {
        val actual = _favoritasGlobales.value.toMutableList()
        if (actual.any { it.id == emisora.id }) {
            actual.removeAll { it.id == emisora.id }
            try { dao.eliminarFavorito(emisora.id) } catch (_: Exception) { }
        } else {
            actual.add(emisora.copy(esFavorita = true))
            try { dao.insertarFavorito(FavoritoEntity(emisora.id, emisora.frecuencia, emisora.nombre, emisora.streamUrl, emisora.genero)) } catch (_: Exception) { }
        }
        _favoritasGlobales.value = actual
        guardarLista(favFile, actual)
    }

    override suspend fun registrarReciente(emisora: Emisora) {
        val actual = _recientes.value.toMutableList()
        actual.removeAll { it.id == emisora.id }
        actual.add(0, emisora)
        val recortada = actual.take(15)
        _recientes.value = recortada
        guardarLista(recFile, recortada)
    }

    override suspend fun guardarPresintonia(slot: Int, emisora: Emisora) {
        dao.guardarPresintonia(
            PresintoniaEntity(slot, emisora.id, emisora.frecuencia, emisora.nombre, emisora.streamUrl, emisora.genero)
        )
    }

    private fun cargarLista(archivo: File, esFav: Boolean): List<Emisora> {
        if (!archivo.exists()) return emptyList()
        return try {
            val arr = JSONArray(archivo.readText())
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Emisora(
                    id = o.getString("id"),
                    frecuencia = o.optString("frecuencia", "FM"),
                    nombre = o.getString("nombre"),
                    streamUrl = o.getString("streamUrl"),
                    genero = o.optString("genero", "General"),
                    banda = if (o.optString("banda", "FM").equals("AM", true)) BandaRadio.AM else BandaRadio.FM,
                    frecuenciaNumerica = o.optDouble("frecuenciaNumerica", 90.0).toFloat(),
                    pais = o.optString("pais", "España"),
                    provincia = o.optString("provincia", "Nacional"),
                    esFavorita = esFav
                )
            }
        } catch (_: Exception) { emptyList() }
    }

    private fun guardarLista(archivo: File, lista: List<Emisora>) {
        try {
            val arr = JSONArray()
            lista.forEach { em ->
                arr.put(JSONObject().apply {
                    put("id", em.id)
                    put("frecuencia", em.frecuencia)
                    put("nombre", em.nombre)
                    put("streamUrl", em.streamUrl)
                    put("genero", em.genero)
                    put("banda", em.banda.name)
                    put("frecuenciaNumerica", em.frecuenciaNumerica.toDouble())
                    put("pais", em.pais)
                    put("provincia", em.provincia)
                })
            }
            archivo.writeText(arr.toString())
        } catch (_: Exception) { }
    }
}