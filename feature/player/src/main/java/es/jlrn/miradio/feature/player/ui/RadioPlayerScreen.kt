package es.jlrn.miradio.feature.player.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import es.jlrn.miradio.core.domain.model.Emisora
import es.jlrn.miradio.core.domain.model.EstadoReproduccion
import es.jlrn.miradio.core.domain.model.PerfilEcualizador
import es.jlrn.miradio.feature.player.viewmodel.RadioPlayerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadioPlayerScreen(viewModel: RadioPlayerViewModel = hiltViewModel()) {
    val estado by viewModel.estadoReproduccion.collectAsState()
    val emisoras by viewModel.emisorasFiltradas.collectAsState()
    val busqueda by viewModel.busqueda.collectAsState()
    val banda by viewModel.bandaSeleccionada.collectAsState()
    val categoria by viewModel.categoriaSeleccionada.collectAsState()
    val frecuenciaDial by viewModel.frecuenciaDial.collectAsState()
    val minutosApagado by viewModel.minutosApagado.collectAsState()
    val perfilEq by viewModel.perfilEcualizador.collectAsState()
    val escaneando by viewModel.escaneando.collectAsState()
    val paisSel by viewModel.paisSeleccionado.collectAsState()
    val provSel by viewModel.provinciaSeleccionada.collectAsState()

    var mostrarMenuTimer by remember { mutableStateOf(false) }
    var mostrarMenuEq by remember { mutableStateOf(false) }
    var mostrarBuscador by remember { mutableStateOf(false) }
    var menuPais by remember { mutableStateOf(false) }
    var menuProv by remember { mutableStateOf(false) }

    val categorias = listOf("Todas", "Favoritas", "Generalista", "Noticias", "Música", "Rock", "Cultura")
    val paises = listOf("ES" to "🇪🇸 España", "FR" to "🇫🇷 Francia", "GB" to "🇬🇧 Reino Unido", "US" to "🇺🇸 EE.UU.", "AR" to "🇦🇷 Argentina", "MX" to "🇲🇽 México")
    val provinciasEs = listOf("Todas", "Nacional", "Cataluña", "Madrid", "Andalucía", "Valencia", "Galicia", "País Vasco", "Aragón", "Castilla y León", "Canarias", "Murcia", "Baleares")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("NRadio", fontWeight = FontWeight.ExtraBold) },
                actions = {
                    IconButton(onClick = { mostrarBuscador = !mostrarBuscador; if (!mostrarBuscador) viewModel.onBusquedaCambio("") }) {
                        val colorIcono = MaterialTheme.colorScheme.onSurface
                        Canvas(modifier = Modifier.size(20.dp)) {
                            if (mostrarBuscador) {
                                drawLine(colorIcono, Offset(2f, 2f), Offset(size.width - 2f, size.height - 2f), 4f, StrokeCap.Round)
                                drawLine(colorIcono, Offset(size.width - 2f, 2f), Offset(2f, size.height - 2f), 4f, StrokeCap.Round)
                            } else {
                                val r = size.minDimension * 0.34f
                                val c = Offset(size.width * 0.42f, size.height * 0.42f)
                                drawCircle(colorIcono, radius = r, center = c, style = Stroke(width = 4f))
                                drawLine(colorIcono, Offset(c.x + r * 0.7f, c.y + r * 0.7f), Offset(size.width - 2f, size.height - 2f), 4.5f, StrokeCap.Round)
                            }
                        }
                    }
                    Box {
                        TextButton(onClick = { mostrarMenuEq = true }) { Text("EQ: ${perfilEq.name}") }
                        DropdownMenu(expanded = mostrarMenuEq, onDismissRequest = { mostrarMenuEq = false }) {
                            PerfilEcualizador.entries.forEach { perfil ->
                                DropdownMenuItem(text = { Text(perfil.name) }, onClick = { viewModel.cambiarPerfilEcualizador(perfil); mostrarMenuEq = false })
                            }
                        }
                    }
                    Box {
                        TextButton(onClick = { mostrarMenuTimer = true }) {
                            Text(if (minutosApagado != null) "Off: ${minutosApagado}m" else "Timer")
                        }
                        DropdownMenu(expanded = mostrarMenuTimer, onDismissRequest = { mostrarMenuTimer = false }) {
                            DropdownMenuItem(text = { Text("Desactivar") }, onClick = { viewModel.programarApagado(null); mostrarMenuTimer = false })
                            DropdownMenuItem(text = { Text("15 minutos") }, onClick = { viewModel.programarApagado(15); mostrarMenuTimer = false })
                            DropdownMenuItem(text = { Text("30 minutos") }, onClick = { viewModel.programarApagado(30); mostrarMenuTimer = false })
                            DropdownMenuItem(text = { Text("60 minutos") }, onClick = { viewModel.programarApagado(60); mostrarMenuTimer = false })
                        }
                    }
                }
            )
        },
        bottomBar = { ReproductorInferior(estado, viewModel::alternarPlayPause, viewModel::detener) }
    ) { padding ->        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PanelDialAnalogico(
                banda = banda,
                frecuencia = frecuenciaDial,
                enDirecto = estado is EstadoReproduccion.Reproduciendo,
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
                    placeholder = { Text("Buscar cadena, ciudad o frecuencia...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box {
                    AssistChip(onClick = { menuPais = true }, label = { Text(paises.find { it.first == paisSel }?.second ?: paisSel, fontWeight = FontWeight.Bold) })
                    DropdownMenu(expanded = menuPais, onDismissRequest = { menuPais = false }) {
                        paises.forEach { (cod, nom) ->
                            DropdownMenuItem(text = { Text(nom) }, onClick = { viewModel.seleccionarPais(cod); menuPais = false })
                        }
                    }
                }
                if (paisSel == "ES") {
                    Box {
                        AssistChip(onClick = { menuProv = true }, label = { Text("Prov: $provSel", fontWeight = FontWeight.Bold) })
                        DropdownMenu(expanded = menuProv, onDismissRequest = { menuProv = false }) {
                            provinciasEs.forEach { p ->
                                DropdownMenuItem(text = { Text(p) }, onClick = { viewModel.seleccionarProvincia(p); menuProv = false })
                            }
                        }
                    }
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categorias) { cat ->
                    FilterChip(selected = categoria == cat, onClick = { viewModel.seleccionarCategoria(cat) }, label = { Text(cat) })
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(emisoras) { emisora ->
                    TarjetaEmisora(
                        emisora = emisora,
                        seleccionada = estado.emisoraActiva()?.id == emisora.id,
                        onClick = { viewModel.sintonizar(emisora) },
                        onToggleFav = { viewModel.alternarFavorito(emisora) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaEmisora(emisora: Emisora, seleccionada: Boolean, onClick: () -> Unit, onToggleFav: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = if (seleccionada) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${emisora.frecuencia} · ${emisora.provincia}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text(emisora.nombre, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(emisora.genero, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onToggleFav) {
                Text(text = if (emisora.esFavorita) "♥" else "♡", style = MaterialTheme.typography.titleLarge, color = if (emisora.esFavorita) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ReproductorInferior(estado: EstadoReproduccion, onPlayPause: () -> Unit, onStop: () -> Unit) {
    val emisora = estado.emisoraActiva() ?: return
    Surface(tonalElevation = 8.dp, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val sub = when (estado) {
                    is EstadoReproduccion.Cargando -> "Sintonizando señal..."
                    is EstadoReproduccion.Reproduciendo -> "EN DIRECTO • " + emisora.frecuencia
                    is EstadoReproduccion.Pausado -> "PAUSADO • " + emisora.frecuencia
                    is EstadoReproduccion.Error -> estado.mensaje
                    else -> ""
                }
                Text(text = sub, style = MaterialTheme.typography.labelSmall, color = if (estado is EstadoReproduccion.Error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text(emisora.nombre, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (estado is EstadoReproduccion.Cargando) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                } else {
                    Button(onClick = onPlayPause) { Text(if (estado is EstadoReproduccion.Reproduciendo) "Pausa" else "Play") }
                    OutlinedButton(onClick = onStop) { Text("Stop") }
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