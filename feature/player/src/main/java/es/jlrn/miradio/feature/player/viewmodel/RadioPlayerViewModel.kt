package es.jlrn.miradio.feature.player.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.jlrn.miradio.core.domain.audio.RadioAudioController
import es.jlrn.miradio.core.domain.model.*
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
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context,
    private val emisorasRepo: EmisorasRepository,
    private val favoritosRepo: FavoritosRepository,
    private val audioController: RadioAudioController
) : ViewModel() {

    val estadoReproduccion: StateFlow<EstadoReproduccion> = audioController.estado
    val perfilEcualizador: StateFlow<PerfilEcualizador> = audioController.perfilEcualizador
    val auricularesConectados: StateFlow<Boolean> = audioController.auricularesConectados
    val grabando: StateFlow<Boolean> = audioController.grabando
    val segundosGrabacion: StateFlow<Int> = audioController.segundosGrabacion
    val metadatosDirecto: StateFlow<String> = audioController.metadatosDirecto

    private val _autoPlayAuriculares = MutableStateFlow(true)
    val autoPlayAuriculares: StateFlow<Boolean> = _autoPlayAuriculares.asStateFlow()

    private val _radioEncendida = MutableStateFlow(false)
    val radioEncendida: StateFlow<Boolean> = _radioEncendida.asStateFlow()

    private val _todasEmisoras = MutableStateFlow<List<Emisora>>(emptyList())
    private val _busqueda = MutableStateFlow("")
    val busqueda: StateFlow<String> = _busqueda.asStateFlow()

    private val _bandaSeleccionada = MutableStateFlow(BandaRadio.FM)
    val bandaSeleccionada: StateFlow<BandaRadio> = _bandaSeleccionada.asStateFlow()

    private val _paisSeleccionado = MutableStateFlow("ES")
    val paisSeleccionado: StateFlow<String> = _paisSeleccionado.asStateFlow()

    private val _comunidadSeleccionada = MutableStateFlow("Todas")
    val comunidadSeleccionada: StateFlow<String> = _comunidadSeleccionada.asStateFlow()

    private val _provinciaSeleccionada = MutableStateFlow("Todas")
    val provinciaSeleccionada: StateFlow<String> = _provinciaSeleccionada.asStateFlow()

    private val _categoriaSeleccionada = MutableStateFlow("Todas")
    val categoriaSeleccionada: StateFlow<String> = _categoriaSeleccionada.asStateFlow()

    private val _frecuenciaDial = MutableStateFlow(88.2f)
    val frecuenciaDial: StateFlow<Float> = _frecuenciaDial.asStateFlow()

    private val _minutosApagado = MutableStateFlow<Int?>(null)
    val minutosApagado: StateFlow<Int?> = _minutosApagado.asStateFlow()

    private val _escaneando = MutableStateFlow(false)
    private val _grabaciones = MutableStateFlow<List<Emisora>>(emptyList())
    val escaneando: StateFlow<Boolean> = _escaneando.asStateFlow()

    private val _dialBloqueado = MutableStateFlow(false)
    private val prefsUi = context.getSharedPreferences("nradio_ui_prefs", android.content.Context.MODE_PRIVATE)
    private val _temaVisual = MutableStateFlow(runCatching { TemaVisual.valueOf(prefsUi.getString("tema", "ESTUDIO_AMBAR") ?: "ESTUDIO_AMBAR") }.getOrDefault(TemaVisual.ESTUDIO_AMBAR))
    private val _modoCoche = MutableStateFlow(false)
    val modoCoche: StateFlow<Boolean> = _modoCoche.asStateFlow()
    private val _alarmaTexto = MutableStateFlow<String?>(prefsUi.getString("alarma_hora", null))
    val alarmaTexto: StateFlow<String?> = _alarmaTexto.asStateFlow()
    private var jobAlarma: kotlinx.coroutines.Job? = null
    val temaVisual: StateFlow<TemaVisual> = _temaVisual.asStateFlow()
    val dialBloqueado: StateFlow<Boolean> = _dialBloqueado.asStateFlow()

    val idsFavoritos: StateFlow<Set<String>> = favoritosRepo.observarIdsFavoritos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val emisorasFiltradas: StateFlow<List<Emisora>> = combine(
        _todasEmisoras,
        favoritosRepo.observarIdsFavoritos(),
        favoritosRepo.observarTodasFavoritas(),
        favoritosRepo.observarRecientes(),
        _grabaciones,
        _bandaSeleccionada,
        _categoriaSeleccionada
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val lista = arr[0] as List<Emisora>
        @Suppress("UNCHECKED_CAST")
        val favIds = arr[1] as Set<String>
        @Suppress("UNCHECKED_CAST")
        val favGlobales = arr[2] as List<Emisora>
        @Suppress("UNCHECKED_CAST")
        val recientes = arr[3] as List<Emisora>
        @Suppress("UNCHECKED_CAST") val grabacionesActuales = arr[4] as List<Emisora>
        val banda = arr[5] as BandaRadio
        val categoria = arr[6] as String

        if (categoria == "Favoritas") {
            return@combine favGlobales.map { it.copy(esFavorita = true) }
        }
        if (categoria == "Grabaciones") { return@combine grabacionesActuales }
        if (categoria == "Recientes") {
            return@combine recientes.map { it.copy(esFavorita = it.id in favIds) }
        }
        val mapeadas = lista.filter { it.banda == banda }.map { it.copy(esFavorita = it.id in favIds) }
        when (categoria) {
            "Todas" -> mapeadas
            "Generalista" -> mapeadas.filter { listOf("general", "talk", "ser", "cope", "onda cero", "rac1", "rne", "catalunya").any { k -> it.genero.contains(k, true) || it.nombre.contains(k, true) } }
            "Noticias" -> mapeadas.filter { listOf("noticia", "news", "info", "actualidad", "24h", "radio 5").any { k -> it.genero.contains(k, true) || it.nombre.contains(k, true) } }
            "Deportes" -> mapeadas.filter { listOf("deport", "sport", "marca", "esport", "gol", "futbol").any { k -> it.genero.contains(k, true) || it.nombre.contains(k, true) } }
            "Música" -> mapeadas.filter { listOf("music", "música", "musica", "pop", "hits", "dance", "latino", "top", "40", "dial", "europa", "kiss", "icat", "flaix").any { k -> it.genero.contains(k, true) || it.nombre.contains(k, true) } }
            "Pop / Hits" -> mapeadas.filter { listOf("pop", "hits", "top", "40", "europa", "kiss", "cadena 100", "dial", "flaix").any { k -> it.genero.contains(k, true) || it.nombre.contains(k, true) } }
            "Rock" -> mapeadas.filter { listOf("rock", "metal", "indie", "alternat").any { k -> it.genero.contains(k, true) || it.nombre.contains(k, true) } }
            "Clásica / Jazz" -> mapeadas.filter { listOf("clasic", "clásic", "classic", "jazz", "opera", "sinfonic", "rne 2", "catalunya musica").any { k -> it.genero.contains(k, true) || it.nombre.contains(k, true) } }
            "Cultura" -> mapeadas.filter { listOf("cultur", "radio 3", "arte", "literatura", "icat", "educa").any { k -> it.genero.contains(k, true) || it.nombre.contains(k, true) } }
            "Local" -> mapeadas.filter { listOf("local", "municipal", "cornella", "sabadell", "terrassa", "badalona", "comarcal").any { k -> it.genero.contains(k, true) || it.nombre.contains(k, true) || it.provincia.contains(k, true) } }
            else -> mapeadas.filter { it.genero.contains(categoria, ignoreCase = true) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private var ultimaEmisora: Emisora? = null
    private var jobCargaZona: Job? = null
    private var jobBusqueda: Job? = null
    private var jobTimer: Job? = null
    private var jobScan: Job? = null
    private var ultimoIdAutorreparado: String? = null

    init {
        cargarCatalogo()
        observarAutorreparacion()
        viewModelScope.launch {
            val prev = favoritosRepo.observarRecientes().firstOrNull()?.firstOrNull()
            if (prev != null && ultimaEmisora == null) {
                ultimaEmisora = prev
                _bandaSeleccionada.value = prev.banda
                _frecuenciaDial.value = prev.frecuenciaNumerica
            }
        }
        audioController.alConectarAuriculares {
            if (_autoPlayAuriculares.value) {
                _radioEncendida.value = true
                val objetivo = ultimaEmisora ?: _todasEmisoras.value.firstOrNull()
                if (objetivo != null) sintonizar(objetivo)
            }
        }
    }

    private fun cargarCatalogo() {
        jobCargaZona?.cancel()
        jobCargaZona = viewModelScope.launch {
            emisorasRepo.obtenerEmisoras(_paisSeleccionado.value, _comunidadSeleccionada.value, _provinciaSeleccionada.value).collect { lista ->
                if (_busqueda.value.isBlank()) _todasEmisoras.value = lista
            }
        }
    }

    private val urlsIntentadas = mutableSetOf<String>()

    private fun observarAutorreparacion() {
        viewModelScope.launch {
            estadoReproduccion.collect { st ->
                if (st is EstadoReproduccion.Error && _radioEncendida.value) {
                    val fallida = st.emisora ?: return@collect
                    urlsIntentadas.add(fallida.streamUrl)
                    val nombreLimpio = fallida.nombre
                        .replace(Regex("[+()\\-]"), " ")
                        .replace(Regex("\\b(FM|AM|OM|MHz|kHz)\\b", RegexOption.IGNORE_CASE), "")
                        .replace(Regex("\\s+"), " ")
                        .trim()
                    val alternativas = emisorasRepo.buscarEmisoras(nombreLimpio)
                    val siguiente = alternativas.firstOrNull {
                        it.streamUrl !in urlsIntentadas && it.streamUrl.startsWith("http", true)
                    }
                    if (siguiente != null) {
                        urlsIntentadas.add(siguiente.streamUrl)
                        audioController.sintonizar(fallida.copy(streamUrl = siguiente.streamUrl))
                    }
                } else if (st is EstadoReproduccion.Reproduciendo) {
                    urlsIntentadas.clear()
                    ultimoIdAutorreparado = null
                }
            }
        }
    }

    fun alternarEncendido() {
        val nuevoEstado = !_radioEncendida.value
        _radioEncendida.value = nuevoEstado
        if (!nuevoEstado) {
            jobScan?.cancel()
            _escaneando.value = false
            audioController.detener()
        } else {
            val objetivo = ultimaEmisora ?: emisorasFiltradas.value.firstOrNull() ?: _todasEmisoras.value.firstOrNull()
            if (objetivo != null) sintonizar(objetivo)
        }
    }

    fun setAutoPlayAuriculares(activo: Boolean) { _autoPlayAuriculares.value = activo }

    fun seleccionarPais(codigoPais: String) {
        _paisSeleccionado.value = codigoPais
        _comunidadSeleccionada.value = "Todas"
        _provinciaSeleccionada.value = "Todas"
        cargarCatalogo()
    }

    fun seleccionarComunidad(comunidad: String) {
        _comunidadSeleccionada.value = comunidad
        _provinciaSeleccionada.value = "Todas"
        cargarCatalogo()
    }

    fun seleccionarProvincia(provincia: String) {
        _provinciaSeleccionada.value = provincia
        cargarCatalogo()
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
        if (categoria == "Grabaciones") recargarGrabaciones()
    }

    fun recargarGrabaciones() {
        _grabaciones.value = audioController.obtenerGrabaciones()
    }

    fun eliminarGrabacion(emisora: Emisora) {
        val activaId = when (val st = estadoReproduccion.value) {
            is EstadoReproduccion.Cargando -> st.emisora?.id
            is EstadoReproduccion.Reproduciendo -> st.emisora?.id
            is EstadoReproduccion.Pausado -> st.emisora?.id
            is EstadoReproduccion.Error -> st.emisora?.id
            else -> null
        }
        if (activaId == emisora.id) detener()
        _grabaciones.value = _grabaciones.value.filterNot { it.id == emisora.id }
        audioController.eliminarGrabacion(emisora)
    }

    fun moverDial(nuevaFreq: Float) {
        _frecuenciaDial.value = if (_bandaSeleccionada.value == BandaRadio.FM) (nuevaFreq * 10).toInt() / 10f else ((nuevaFreq / 9f).toInt() * 9f).coerceIn(530f, 1700f)
    }

    fun sintonizarPorDial(freqObjetivo: Float) {
        val candidatas = _todasEmisoras.value.filter { it.banda == _bandaSeleccionada.value }
        candidatas.minByOrNull { abs(it.frecuenciaNumerica - freqObjetivo) }?.let { sintonizar(it) }
    }

    fun sintonizar(emisora: Emisora) {
        _radioEncendida.value = true
        ultimaEmisora = emisora
        _bandaSeleccionada.value = emisora.banda
        _frecuenciaDial.value = emisora.frecuenciaNumerica
        audioController.sintonizar(emisora)
        if (!emisora.id.startsWith("rec_")) {
            viewModelScope.launch { favoritosRepo.registrarReciente(emisora) }
        }
    }

    fun alternarFavorito(emisora: Emisora) {
        viewModelScope.launch { favoritosRepo.alternarFavorito(emisora) }
    }

    fun programarApagado(minutos: Int?) {
        jobTimer?.cancel()
        _minutosApagado.value = minutos
        if (minutos != null && minutos > 0) {
            jobTimer = viewModelScope.launch {
                for (m in minutos downTo 1) { _minutosApagado.value = m; delay(60_000L) }
                _minutosApagado.value = null
                _radioEncendida.value = false
                audioController.detener()
            }
        }
    }

    fun iniciarBarridoAutomatico(haciaArriba: Boolean) {
        jobScan?.cancel()
        val bandaActual = _bandaSeleccionada.value
        val baseScan = emisorasFiltradas.value.ifEmpty { _todasEmisoras.value }
        val candidatas = baseScan.filter { it.banda == bandaActual }.sortedBy { it.frecuenciaNumerica }
        if (candidatas.isEmpty()) return

        val freqInicio = _frecuenciaDial.value
        val destino = if (haciaArriba) candidatas.firstOrNull { it.frecuenciaNumerica > freqInicio + 0.05f } ?: candidatas.first()
        else candidatas.lastOrNull { it.frecuenciaNumerica < freqInicio - 0.05f } ?: candidatas.last()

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

    fun alternarBloqueoDial() { _dialBloqueado.value = !_dialBloqueado.value }
    fun cambiarTemaVisual(tema: TemaVisual) { _temaVisual.value = tema; prefsUi.edit().putString("tema", tema.name).apply() }
    fun alternarModoCoche() { _modoCoche.value = !_modoCoche.value }
    fun dispararAlarmaAhora() {
        val objetivo = ultimaEmisora ?: _todasEmisoras.value.firstOrNull()
        if (objetivo != null) sintonizar(objetivo)
        programarDespertador(null, null)
    }

    fun programarDespertador(hora: Int?, minuto: Int?) {
        jobAlarma?.cancel()
        val am = context.getSystemService(android.content.Context.ALARM_SERVICE) as android.app.AlarmManager
        val intentAlarma = android.content.Intent().setClassName(context.packageName, "es.jlrn.miradio.alarm.DespertadorReceiver")
        val pi = android.app.PendingIntent.getBroadcast(
            context, 9100, intentAlarma,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pi)

        if (hora == null || minuto == null) {
            _alarmaTexto.value = null
            prefsUi.edit().remove("alarma_hora").apply()
            return
        }

        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, hora)
            set(java.util.Calendar.MINUTE, minuto)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(java.util.Calendar.DAY_OF_YEAR, 1)
        }

        val horaStr = String.format(java.util.Locale.US, "%02d:%02d", hora, minuto)
        _alarmaTexto.value = horaStr
        prefsUi.edit().putString("alarma_hora", horaStr).apply()

        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
                val intentPerm = android.content.Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = android.net.Uri.parse("package:${context.packageName}")
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(intentPerm) }
            } else {
                val info = android.app.AlarmManager.AlarmClockInfo(cal.timeInMillis, pi)
                am.setAlarmClock(info, pi)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
        }
    }
    fun saltarEmisora(adelante: Boolean) {
        val lista = emisorasFiltradas.value.ifEmpty { _todasEmisoras.value }
        if (lista.isEmpty()) return
        val actualId = ultimaEmisora?.id
        val idx = lista.indexOfFirst { it.id == actualId }
        val n: Int = lista.size; val nuevoIdx: Int = if (idx < 0) 0 else if (adelante) (idx + 1) % n else (idx - 1 + n) % n
        sintonizar(lista[nuevoIdx])
    }
    fun cambiarPerfilEcualizador(perfil: PerfilEcualizador) = audioController.aplicarPerfilEcualizador(perfil)
    fun alternarGrabacion() {
        audioController.alternarGrabacion()
        viewModelScope.launch { delay(400L); recargarGrabaciones() }
    }
    fun alternarPlayPause() = audioController.alternarPlayPause()
    fun detener() { _radioEncendida.value = false; audioController.detener() }
}