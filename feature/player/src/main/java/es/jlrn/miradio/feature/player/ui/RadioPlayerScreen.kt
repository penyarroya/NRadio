package es.jlrn.miradio.feature.player.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import es.jlrn.miradio.core.domain.model.Emisora
import es.jlrn.miradio.core.domain.model.EstadoReproduccion
import es.jlrn.miradio.feature.player.viewmodel.RadioPlayerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadioPlayerScreen(viewModel: RadioPlayerViewModel = hiltViewModel()) {
    val estado by viewModel.estadoReproduccion.collectAsState()
    val emisoras by viewModel.emisorasFiltradas.collectAsState()
    val busqueda by viewModel.busqueda.collectAsState()
    val banda by viewModel.bandaSeleccionada.collectAsState()
    val pais by viewModel.paisSeleccionado.collectAsState()
    val comunidad by viewModel.comunidadSeleccionada.collectAsState()
    val provincia by viewModel.provinciaSeleccionada.collectAsState()
    val categoria by viewModel.categoriaSeleccionada.collectAsState()
    val freqDial by viewModel.frecuenciaDial.collectAsState()
    val radioEncendida by viewModel.radioEncendida.collectAsState()
    val auriculares by viewModel.auricularesConectados.collectAsState()
    val autoPlayAuriculares by viewModel.autoPlayAuriculares.collectAsState()
    val perfilEq by viewModel.perfilEcualizador.collectAsState()
    val minutosApagado by viewModel.minutosApagado.collectAsState()
    val escaneando by viewModel.escaneando.collectAsState()
    val dialBloqueado by viewModel.dialBloqueado.collectAsState()
    val idsFavoritos by viewModel.idsFavoritos.collectAsState()
    val grabando by viewModel.grabando.collectAsState()
    val segundosGrab by viewModel.segundosGrabacion.collectAsState()
    val metadatosDirecto by viewModel.metadatosDirecto.collectAsState()
    val temaVisual by viewModel.temaVisual.collectAsState()
    val modoCoche by viewModel.modoCoche.collectAsState()
    val alarmaTexto by viewModel.alarmaTexto.collectAsState()

    val contexto = LocalContext.current
    var mostrarAjustes by remember { mutableStateOf(false) }
    var mostrarBuscador by remember { mutableStateOf(false) }
    var menuGenero by remember { mutableStateOf(false) }
    var menuNRadio by remember { mutableStateOf(false) }
    var menuPildoraAlarma by remember { mutableStateOf(false) }
    var subMenuTema by remember { mutableStateOf(false) }
    val abrirSelectorHora = {
        val cal = java.util.Calendar.getInstance()
        android.app.TimePickerDialog(
            contexto,
            { _, hSel, mSel -> viewModel.programarDespertador(hSel, mSel) },
            cal.get(java.util.Calendar.HOUR_OF_DAY),
            cal.get(java.util.Calendar.MINUTE),
            true
        ).show()
    }
    var ultimoGenero by remember { mutableStateOf("Todas") }

    val generosDisponibles = listOf("Todas", "Generalista", "Noticias", "Deportes", "Música", "Pop / Hits", "Rock", "Clásica / Jazz", "Cultura", "Local")
    val activa = estado.emisoraActiva()
    val listState = rememberLazyListState()

    LaunchedEffect(Unit) {
        val act = (contexto as? android.app.Activity)
        if (act?.intent?.getBooleanExtra("DISPARAR_DESPERTADOR", false) == true) {
            act.intent?.removeExtra("DISPARAR_DESPERTADOR")
            viewModel.dispararAlarmaAhora()
            viewModel.programarDespertador(null, null)
        }
    }
    LaunchedEffect(activa?.id, emisoras.size) {
        if (activa != null) {
            val idx = emisoras.indexOfFirst { it.id == activa.id }
            if (idx >= 0) listState.animateScrollToItem(idx)
        }
    }

    if (mostrarAjustes && !dialBloqueado) {
        ModalBottomSheet(onDismissRequest = { mostrarAjustes = false }) {
            PanelAjustesContenido(
                paisSel = pais,
                onSelectPais = viewModel::seleccionarPais,
                comunidadSel = comunidad,
                onSelectComunidad = viewModel::seleccionarComunidad,
                provinciaSel = provincia,
                onSelectProvincia = viewModel::seleccionarProvincia,
                perfilEq = perfilEq,
                onSelectEq = viewModel::cambiarPerfilEcualizador,
                minutosApagado = minutosApagado,
                onSelectTimer = viewModel::programarApagado,
                temaVisual = temaVisual,
                onSelectTema = viewModel::cambiarTemaVisual,
                alarmaTexto = alarmaTexto,
                onSelectAlarma = viewModel::programarDespertador,
                onCerrar = { mostrarAjustes = false }
            )
        }
    }
    val bordeExt = Color(temaVisual.bordeDialHex)
    val coloresTema = if (temaVisual.esClaro) lightColorScheme(primary = Color(temaVisual.acentoDialHex), background = Color(temaVisual.fondoAppHex), surface = Color(temaVisual.superficieHex), onSurface = Color(temaVisual.textoPrincipalHex), primaryContainer = Color(temaVisual.acentoDialHex).copy(alpha = 0.16f)) else darkColorScheme(primary = Color(temaVisual.acentoDialHex), background = Color(temaVisual.fondoAppHex), surface = Color(temaVisual.superficieHex), onSurface = Color(temaVisual.textoPrincipalHex), primaryContainer = Color(temaVisual.acentoDialHex).copy(alpha = 0.22f))
    MaterialTheme(colorScheme = coloresTema) {
    val acentoExt = Color(temaVisual.acentoDialHex)
    Surface(
        modifier = Modifier.fillMaxSize().systemBarsPadding().padding(6.dp),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(2.dp, Brush.verticalGradient(listOf(acentoExt, bordeExt, acentoExt))),
        color = Color(temaVisual.fondoAppHex)
    ) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = acentoExt.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, acentoExt.copy(alpha = 0.5f)),
                                modifier = Modifier.clickable { menuNRadio = true; subMenuTema = false }
                            ) {
                                Text(
                                    text = "NRadio ▾",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Black,
                                    color = acentoExt,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            DropdownMenu(expanded = menuNRadio, onDismissRequest = { menuNRadio = false }) {
                                DropdownMenuItem(
                                    text = { Text(if (modoCoche) "🚗 Salir Modo Salpicadero" else "🚗 Modo Salpicadero", fontWeight = FontWeight.Bold) },
                                    onClick = { viewModel.alternarModoCoche(); menuNRadio = false }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("⏰ Programar Despertador (${alarmaTexto ?: "Off"})", fontWeight = FontWeight.SemiBold) },
                                    onClick = { menuNRadio = false; abrirSelectorHora() }
                                )
                                if (alarmaTexto != null) {
                                    DropdownMenuItem(
                                        text = { Text("   ✕ Apagar Despertador ($alarmaTexto)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) },
                                        onClick = { viewModel.programarDespertador(null, null); menuNRadio = false }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("🎨 Look & Feel ▸", fontWeight = FontWeight.SemiBold) },
                                    onClick = { subMenuTema = !subMenuTema }
                                )
                                if (subMenuTema) {
                                    es.jlrn.miradio.core.domain.model.TemaVisual.entries.forEach { t ->
                                        DropdownMenuItem(
                                            text = { Text("   • ${t.titulo}", style = MaterialTheme.typography.bodySmall, fontWeight = if (temaVisual == t) FontWeight.Bold else FontWeight.Normal) },
                                            onClick = { viewModel.cambiarTemaVisual(t); menuNRadio = false }
                                        )
                                    }
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (auriculares) Color(0xFF00C853).copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (auriculares) BorderStroke(1.dp, Color(0xFF00C853)) else null,
                            modifier = Modifier.clickable {
                                val intentPanel = android.content.Intent("com.android.settings.panel.action.MEDIA_OUTPUT")
                                    .putExtra("com.android.settings.panel.extra.PACKAGE_NAME", contexto.packageName)
                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                try {
                                    contexto.startActivity(intentPanel)
                                } catch (_: Exception) {
                                    contexto.startActivity(
                                        android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)
                                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            }
                        ) {
                            Text(
                                text = if (auriculares) "🎧 ON" else "🎧",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (auriculares) Color(0xFF00E676) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                        if (alarmaTexto != null) {
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = acentoExt.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, acentoExt),
                                    modifier = Modifier.clickable { menuPildoraAlarma = true }
                                ) {
                                    Text(
                                        text = "⏰ $alarmaTexto",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Black,
                                        color = acentoExt,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                                DropdownMenu(expanded = menuPildoraAlarma, onDismissRequest = { menuPildoraAlarma = false }) {
                                    DropdownMenuItem(
                                        text = { Text("⏰ Cambiar hora...", fontWeight = FontWeight.SemiBold) },
                                        onClick = { menuPildoraAlarma = false; abrirSelectorHora() }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("✕ Cancelar alarma", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) },
                                        onClick = { menuPildoraAlarma = false; viewModel.programarDespertador(null, null) }
                                    )
                                }
                            }
                        }
                    }
                },
                actions = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = viewModel::alternarBloqueoDial, modifier = Modifier.size(36.dp)) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (dialBloqueado) Color(0xFFFF1744).copy(alpha = 0.22f) else Color.Transparent,
                                border = if (dialBloqueado) BorderStroke(1.dp, Color(0xFFFF1744)) else null
                            ) {
                                Text(
                                    text = if (dialBloqueado) "🔒" else "🔓",
                                    color = if (dialBloqueado) Color(0xFFFF1744) else MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                        IconButton(onClick = { mostrarBuscador = !mostrarBuscador }, modifier = Modifier.size(34.dp)) {
                            Text("🔍", style = MaterialTheme.typography.bodyLarge)
                        }
                        IconButton(onClick = { mostrarAjustes = true }, modifier = Modifier.size(34.dp)) {
                            Text("⚙", style = MaterialTheme.typography.titleMedium)
                        }
                        FilledTonalButton(
                            onClick = viewModel::alternarEncendido,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (radioEncendida) Color(0xFF00C853) else Color(0xFFD32F2F),
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text(if (radioEncendida) "⏻ ON" else "⏻ OFF", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                }
            )
        },
        bottomBar = {
            if (activa != null) {
                ReproductorInferior(
                    estado = estado,
                    esFavorita = activa.id in idsFavoritos,
                    grabando = grabando,
                    segundosGrabacion = segundosGrab,
                    onToggleFav = { viewModel.alternarFavorito(activa) },
                    onToggleRec = viewModel::alternarGrabacion,
                    onPlayPause = viewModel::alternarPlayPause,
                    onStop = viewModel::detener
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (modoCoche) {
                PanelModoConduccion(
                    activa = activa,
                    reproduciendo = estado is EstadoReproduccion.Reproduciendo,
                    emisorasLista = emisoras,
                    colorAcento = acentoExt,
                    onSelectEmisora = viewModel::sintonizar,
                    onAnterior = { viewModel.saltarEmisora(false) },
                    onPlayPause = viewModel::alternarPlayPause,
                    onSiguiente = { viewModel.saltarEmisora(true) },
                    onSalirModoCoche = viewModel::alternarModoCoche
                )
            } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PanelDialAnalogico(
                    banda = banda,
                    frecuencia = freqDial,
                    enDirecto = radioEncendida && estado is EstadoReproduccion.Reproduciendo,
                    metadatosDirecto = metadatosDirecto,
                    temaVisual = temaVisual,
                    onCambioBanda = viewModel::cambiarBanda,
                    onCambioFrecuencia = viewModel::moverDial,
                    onSoltarDial = viewModel::sintonizarPorDial,
                    escaneando = escaneando,
                    onScanAtras = { viewModel.iniciarBarridoAutomatico(false) },
                    onScanAdelante = { viewModel.iniciarBarridoAutomatico(true) }
                )

                if (mostrarBuscador) {
                    OutlinedTextField(
                        value = busqueda,
                        onValueChange = viewModel::onBusquedaCambio,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("Buscar cadena, ciudad o frecuencia...") }
                    )
                }

                val esGenero = categoria in generosDisponibles
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    item {
                        Box {
                            FilterChip(
                                selected = esGenero,
                                onClick = { if (!esGenero) viewModel.seleccionarCategoria(ultimoGenero) else menuGenero = true },
                                label = { Text(if (ultimoGenero == "Todas") "Todas ▾" else "$ultimoGenero ▾", fontWeight = FontWeight.Bold) }
                            )
                            DropdownMenu(expanded = menuGenero, onDismissRequest = { menuGenero = false }) {
                                generosDisponibles.forEach { gen ->
                                    DropdownMenuItem(
                                        text = { Text(if (gen == "Todas") "Todas las emisoras" else gen, fontWeight = if (categoria == gen) FontWeight.Bold else FontWeight.Normal) },
                                        onClick = { ultimoGenero = gen; viewModel.seleccionarCategoria(gen); menuGenero = false }
                                    )
                                }
                            }
                        }
                    }
                    items(listOf("Favoritas", "Recientes", "Grabaciones")) { tab ->
                        FilterChip(selected = categoria == tab, onClick = { viewModel.seleccionarCategoria(tab) }, label = { Text(tab) })
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth().weight(1f).alpha(if (dialBloqueado) 0.65f else 1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(emisoras, key = { it.id }) { emisora ->
                        TarjetaEmisora(
                            emisora = emisora,
                            activa = activa?.id == emisora.id,
                            onClick = { if (!dialBloqueado) viewModel.sintonizar(emisora) },
                            onToggleFav = { if (!dialBloqueado) { if (emisora.id.startsWith("rec_")) viewModel.eliminarGrabacion(emisora) else viewModel.alternarFavorito(emisora) } }
                        )
                    }
                }
            }
            }

        }
    }
    }
}
}

@Composable
private fun TarjetaEmisora(emisora: Emisora, activa: Boolean, onClick: () -> Unit, onToggleFav: () -> Unit) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (activa) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(emisora.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${emisora.frecuencia} • ${emisora.genero}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onToggleFav) {
                Text(
                    text = if (emisora.id.startsWith("rec_")) "🗑" else if (emisora.esFavorita) "♥" else "♡",
                    style = MaterialTheme.typography.titleLarge,
                    color = if (emisora.id.startsWith("rec_")) MaterialTheme.colorScheme.error else if (emisora.esFavorita) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ReproductorInferior(
    estado: EstadoReproduccion,
    esFavorita: Boolean,
    grabando: Boolean,
    segundosGrabacion: Int,
    onToggleFav: () -> Unit,
    onToggleRec: () -> Unit,
    onPlayPause: () -> Unit,
    onStop: () -> Unit
) {
    val emisora = estado.emisoraActiva() ?: return
    val esGrabacionLocal = emisora.id.startsWith("rec_")

    Surface(tonalElevation = 8.dp, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (!esGrabacionLocal) {
                IconButton(onClick = onToggleFav) {
                    Text(
                        text = if (esFavorita) "♥" else "♡",
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (esFavorita) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                val sub = when (estado) {
                    is EstadoReproduccion.Cargando -> "Cargando audio..."
                    is EstadoReproduccion.Reproduciendo -> (if (esGrabacionLocal) "GRABACIÓN • " else "EN DIRECTO • ") + emisora.frecuencia
                    is EstadoReproduccion.Pausado -> "PAUSADO • " + emisora.frecuencia
                    is EstadoReproduccion.Error -> estado.mensaje
                    else -> ""
                }
                Text(text = sub, style = MaterialTheme.typography.labelSmall, color = if (estado is EstadoReproduccion.Error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text(emisora.nombre, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (estado is EstadoReproduccion.Cargando) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                } else {
                    if (!esGrabacionLocal) {
                        val mins = segundosGrabacion / 60
                        val segs = segundosGrabacion % 60
                        val tiempoRec = String.format(java.util.Locale.US, "%02d:%02d", mins, segs)
                        Button(
                            onClick = onToggleRec,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (grabando) Color(0xFFD32F2F) else MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = if (grabando) Color.White else MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Text(if (grabando) "■ $tiempoRec" else "● REC", fontWeight = FontWeight.Bold)
                        }
                    }
                    Button(onClick = onPlayPause, contentPadding = PaddingValues(horizontal = 10.dp)) {
                        Text(if (estado is EstadoReproduccion.Reproduciendo) "Pausa" else "Play")
                    }
                    OutlinedButton(onClick = onStop, contentPadding = PaddingValues(horizontal = 8.dp)) {
                        Text("Stop")
                    }
                }
            }
        }
    }
}

private fun EstadoReproduccion.emisoraActiva(): Emisora? = when (this) {
    is EstadoReproduccion.Cargando -> emisora
    is EstadoReproduccion.Reproduciendo -> emisora
    is EstadoReproduccion.Pausado -> emisora
    is EstadoReproduccion.Error -> emisora
    EstadoReproduccion.Detenido -> null
}
@Composable
private fun PanelModoConduccion(
    activa: Emisora?,
    reproduciendo: Boolean,
    emisorasLista: List<Emisora>,
    colorAcento: Color,
    onSelectEmisora: (Emisora) -> Unit,
    onAnterior: () -> Unit,
    onPlayPause: () -> Unit,
    onSiguiente: () -> Unit,
    onSalirModoCoche: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colorAcento.copy(alpha = 0.16f),
            border = BorderStroke(1.5.dp, colorAcento),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("MODO SALPICADERO (${emisorasLista.size} emisoras)", style = MaterialTheme.typography.labelMedium, color = colorAcento, fontWeight = FontWeight.Black)
                Spacer(modifier = Modifier.height(4.dp))
                Text(activa?.nombre ?: "Toca una emisora", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(activa?.frecuencia ?: "--.- MHz", style = MaterialTheme.typography.titleMedium, color = colorAcento, fontWeight = FontWeight.Bold)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(emisorasLista, key = { it.id }) { em ->
                val esActiva = activa?.id == em.id
                Button(
                    onClick = { onSelectEmisora(em) },
                    modifier = Modifier.fillMaxWidth().height(68.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (esActiva) colorAcento else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (esActiva) Color.Black else MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(em.nombre, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 8.dp))
                        Text(em.frecuencia, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledTonalButton(onClick = onAnterior, modifier = Modifier.weight(1f).height(62.dp), shape = RoundedCornerShape(16.dp)) {
                Text("⏮", style = MaterialTheme.typography.headlineMedium)
            }
            Button(onClick = onPlayPause, modifier = Modifier.weight(1.4f).height(62.dp), shape = RoundedCornerShape(16.dp)) {
                Text(if (reproduciendo) "⏸ PAUSA" else "▶ PLAY", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
            }
            FilledTonalButton(onClick = onSiguiente, modifier = Modifier.weight(1f).height(62.dp), shape = RoundedCornerShape(16.dp)) {
                Text("⏭", style = MaterialTheme.typography.headlineMedium)
            }
        }

        OutlinedButton(onClick = onSalirModoCoche, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Text("Salir de Modo Salpicadero", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}