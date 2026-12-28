package es.jlrn.miradio.feature.player.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.jlrn.miradio.core.domain.audio.RadioAudioController
import es.jlrn.miradio.core.domain.model.BandaRadio
import es.jlrn.miradio.core.domain.model.Emisora
import es.jlrn.miradio.core.domain.model.EstadoReproduccion
import es.jlrn.miradio.core.domain.model.PerfilEcualizador
import es.jlrn.miradio.core.domain.repository.EmisorasRepository
import es.jlrn.miradio.core.domain.repository.FavoritosRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.abs

@HiltViewModel
class RadioPlayerViewModel @Inject constructor(
    private val emisorasRepo: EmisorasRepository,
    private val favoritosRepo: FavoritosRepository,
    private val audioController: RadioAudioController
) : ViewModel() {

    val estadoReproduccion: StateFlow<EstadoReproduccion> = audioController.estado
    val perfilEcualizador: StateFlow<PerfilEcualizador> = audioController.perfilEcualizador

    private val _todasEmisoras = MutableStateFlow<List<Emisora>>(emptyList())
    private val _busqueda = MutableStateFlow("")
    val busqueda: StateFlow<String> = _busqueda.asStateFlow()

    private val _bandaSeleccionada = MutableStateFlow(BandaRadio.FM)
    val bandaSeleccionada: StateFlow<BandaRadio> = _bandaSeleccionada.asStateFlow()

    private val _categoriaSeleccionada = MutableStateFlow("Todas")
    val categoriaSeleccionada: StateFlow<String> = _categoriaSeleccionada.asStateFlow()

    private val _frecuenciaDial = MutableStateFlow(88.2f)
    val frecuenciaDial: StateFlow<Float> = _frecuenciaDial.asStateFlow()

    private val _minutosApagado = MutableStateFlow<Int?>(null)
    val minutosApagado: StateFlow<Int?> = _minutosApagado.asStateFlow()

    val presintonias: StateFlow<Map<Int, Emisora>> = favoritosRepo.observarPresintonias()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val emisorasFiltradas: StateFlow<List<Emisora>> = combine(
        _todasEmisoras,
        favoritosRepo.observarIdsFavoritos(),
        _bandaSeleccionada,
        _categoriaSeleccionada
    ) { lista, favIds, banda, categoria ->
        val mapeadas = lista
            .filter { it.banda == banda }
            .map { it.copy(esFavorita = it.id in favIds) }
        when (categoria) {
            "Todas" -> mapeadas
            "Favoritas" -> mapeadas.filter { it.esFavorita }
            else -> mapeadas.filter { it.genero.contains(categoria, ignoreCase = true) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var jobBusqueda: Job? = null
    private var jobTimer: Job? = null

    private var ultimoIdAutorreparado: String? = null

    init {
        cargarCatalogo()
        observarAutorreparacion()
    }

    private fun observarAutorreparacion() {
        viewModelScope.launch {
            estadoReproduccion.collect { st ->
                if (st is EstadoReproduccion.Error) {
                    val fallida = st.emisora ?: return@collect
                    if (ultimoIdAutorreparado != fallida.id) {
                        ultimoIdAutorreparado = fallida.id
                        val alternativas = emisorasRepo.buscarEmisoras(fallida.nombre)
                        val nuevaUrl = alternativas.firstOrNull {
                            it.streamUrl != fallida.streamUrl && it.streamUrl.startsWith("http", true)
                        }?.streamUrl
                        if (nuevaUrl != null) {
                            val reparada = fallida.copy(streamUrl = nuevaUrl)
                            audioController.sintonizar(reparada)
                        }
                    }
                } else if (st is EstadoReproduccion.Reproduciendo) {
                    ultimoIdAutorreparado = null
                }
            }
        }
    }

    private fun cargarCatalogo() {
        viewModelScope.launch {
            emisorasRepo.obtenerEmisoras().collect { lista ->
                if (_busqueda.value.isBlank()) _todasEmisoras.value = lista
            }
        }
    }

    fun cambiarBanda(nuevaBanda: BandaRadio) {
        if (_bandaSeleccionada.value == nuevaBanda) return
        _bandaSeleccionada.value = nuevaBanda
        _frecuenciaDial.value = if (nuevaBanda == BandaRadio.FM) 88.2f else 738f
    }

    fun onBusquedaCambio(texto: String) {
        _busqueda.value = texto
        jobBusqueda?.cancel()
        jobBusqueda = viewModelScope.launch {
            delay(350)
            if (texto.isBlank()) cargarCatalogo()
            else _todasEmisoras.value = emisorasRepo.buscarEmisoras(texto)
        }
    }

    fun seleccionarCategoria(categoria: String) {
        _categoriaSeleccionada.value = categoria
    }

    fun moverDial(nuevaFreq: Float) {
        _frecuenciaDial.value = if (_bandaSeleccionada.value == BandaRadio.FM) {
            (nuevaFreq * 10).toInt() / 10f
        } else {
            ((nuevaFreq / 9f).toInt() * 9f).coerceIn(530f, 1700f)
        }
    }

    fun sintonizarPorDial(freqObjetivo: Float) {
        val candidatas = _todasEmisoras.value.filter { it.banda == _bandaSeleccionada.value }
        val masCercana = candidatas.minByOrNull { abs(it.frecuenciaNumerica - freqObjetivo) }
        if (masCercana != null) sintonizar(masCercana)
    }

    fun sintonizar(emisora: Emisora) {
        _bandaSeleccionada.value = emisora.banda
        _frecuenciaDial.value = emisora.frecuenciaNumerica
        audioController.sintonizar(emisora)
    }

    fun alternarFavorito(emisora: Emisora) {
        viewModelScope.launch { favoritosRepo.alternarFavorito(emisora) }
    }

    fun guardarEnPresintonia(slot: Int) {
        val actual = when (val st = estadoReproduccion.value) {
            is EstadoReproduccion.Reproduciendo -> st.emisora
            is EstadoReproduccion.Cargando -> st.emisora
            is EstadoReproduccion.Pausado -> st.emisora
            is EstadoReproduccion.Error -> st.emisora
            else -> _todasEmisoras.value.firstOrNull {
                it.banda == _bandaSeleccionada.value && kotlin.math.abs(it.frecuenciaNumerica - _frecuenciaDial.value) < 0.2f
            }
        } ?: return
        viewModelScope.launch { favoritosRepo.guardarPresintonia(slot, actual) }
    }

    fun programarApagado(minutos: Int?) {
        jobTimer?.cancel()
        _minutosApagado.value = minutos
        if (minutos != null && minutos > 0) {
            jobTimer = viewModelScope.launch {
                for (m in minutos downTo 1) {
                    _minutosApagado.value = m
                    delay(60_000L)
                }
                _minutosApagado.value = null
                audioController.detener()
            }
        }
    }

    fun cambiarPerfilEcualizador(perfil: PerfilEcualizador) = audioController.aplicarPerfilEcualizador(perfil)
    private val _escaneando = MutableStateFlow(false)
    val escaneando: StateFlow<Boolean> = _escaneando.asStateFlow()
    private var jobScan: Job? = null

    fun iniciarBarridoAutomatico(haciaArriba: Boolean) {
        jobScan?.cancel()
        val bandaActual = _bandaSeleccionada.value
        val candidatas = _todasEmisoras.value
            .filter { it.banda == bandaActual }
            .sortedBy { it.frecuenciaNumerica }
        if (candidatas.isEmpty()) return

        val freqInicio = _frecuenciaDial.value
        val destino = if (haciaArriba) {
            candidatas.firstOrNull { it.frecuenciaNumerica > freqInicio + 0.05f } ?: candidatas.first()
        } else {
            candidatas.lastOrNull { it.frecuenciaNumerica < freqInicio - 0.05f } ?: candidatas.last()
        }

        jobScan = viewModelScope.launch {
            _escaneando.value = true
            val pasos = 14
            val inicio = _frecuenciaDial.value
            val fin = destino.frecuenciaNumerica
            for (i in 1..pasos) {
                val interp = inicio + (fin - inicio) * (i.toFloat() / pasos)
                _frecuenciaDial.value = if (bandaActual == BandaRadio.FM) (interp * 10).toInt() / 10f else interp.toInt().toFloat()
                delay(45L)
            }
            _escaneando.value = false
            sintonizar(destino)
        }
    }
    fun alternarPlayPause() = audioController.alternarPlayPause()
    fun detener() = audioController.detener()
}