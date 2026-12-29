package es.jlrn.miradio.feature.player.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import es.jlrn.miradio.core.domain.model.GeografiaEspana
import es.jlrn.miradio.core.domain.model.PerfilEcualizador

@Composable
internal fun PanelAjustesContenido(
    paisSel: String,
    comunidadSel: String,
    provinciaSel: String,
    perfilEq: PerfilEcualizador,
    minutosApagado: Int?,
    onSelectPais: (String) -> Unit,
    onSelectComunidad: (String) -> Unit,
    onSelectProvincia: (String) -> Unit,
    onSelectEq: (PerfilEcualizador) -> Unit,
    onSelectTimer: (Int?) -> Unit,
    onCerrar: () -> Unit
) {
    var dialogoPais by remember { mutableStateOf(false) }
    var dialogoCom by remember { mutableStateOf(false) }
    var dialogoProv by remember { mutableStateOf(false) }

    val paises = listOf(
        "ES" to "🇪🇸 España",
        "FR" to "🇫🇷 Francia",
        "GB" to "🇬🇧 Reino Unido",
        "US" to "🇺🇸 EE.UU.",
        "AR" to "🇦🇷 Argentina",
        "MX" to "🇲🇽 México"
    )

    if (dialogoPais) {
        DialogoListaSeleccion(
            titulo = "Seleccionar País",
            opciones = paises.map { it.second },
            seleccionada = paises.find { it.first == paisSel }?.second ?: paisSel,
            onElegir = { elegido ->
                paises.find { it.second == elegido }?.first?.let { onSelectPais(it) }
                dialogoPais = false
            },
            onCerrar = { dialogoPais = false }
        )
    }

    if (dialogoCom) {
        DialogoListaSeleccion(
            titulo = "Comunidad Autónoma (19)",
            opciones = GeografiaEspana.listaComunidades,
            seleccionada = comunidadSel,
            onElegir = { onSelectComunidad(it); dialogoCom = false },
            onCerrar = { dialogoCom = false }
        )
    }

    if (dialogoProv) {
        DialogoListaSeleccion(
            titulo = "Provincia de $comunidadSel",
            opciones = GeografiaEspana.provinciasDe(comunidadSel),
            seleccionada = provinciaSel,
            onElegir = { onSelectProvincia(it); dialogoProv = false },
            onCerrar = { dialogoProv = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Configuración del Receptor", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            TextButton(onClick = onCerrar) { Text("Listo", fontWeight = FontWeight.Bold) }
        }

        Text("ZONA DE RECEPCIÓN", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)

        OutlinedButton(onClick = { dialogoPais = true }, modifier = Modifier.fillMaxWidth()) {
            Text("País: ${paises.find { it.first == paisSel }?.second ?: paisSel}", fontWeight = FontWeight.Bold)
        }

        if (paisSel == "ES") {
            OutlinedButton(onClick = { dialogoCom = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Comunidad Autónoma: $comunidadSel", fontWeight = FontWeight.Bold)
            }

            if (comunidadSel != "Todas" && comunidadSel != "Nacional") {
                FilledTonalButton(onClick = { dialogoProv = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Provincia: $provinciaSel", fontWeight = FontWeight.Bold)
                }
            }
        }

        Text("ECUALIZADOR DE AUDIO (DSP)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PerfilEcualizador.entries.forEach { p ->
                FilterChip(selected = perfilEq == p, onClick = { onSelectEq(p) }, label = { Text(p.name, style = MaterialTheme.typography.labelSmall) })
            }
        }

        Text("TEMPORIZADOR DE APAGADO", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(null to "Off", 15 to "15m", 30 to "30m", 60 to "60m").forEach { (mins, etiq) ->
                FilterChip(selected = minutosApagado == mins, onClick = { onSelectTimer(mins) }, label = { Text(etiq) })
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun DialogoListaSeleccion(
    titulo: String,
    opciones: List<String>,
    seleccionada: String,
    onElegir: (String) -> Unit,
    onCerrar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(titulo, fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                items(opciones) { item ->
                    ListItem(
                        headlineContent = {
                            Text(
                                text = item,
                                fontWeight = if (item == seleccionada) FontWeight.Black else FontWeight.Normal,
                                color = if (item == seleccionada) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        modifier = Modifier.clickable { onElegir(item) }
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onCerrar) { Text("Cerrar") } }
    )
}