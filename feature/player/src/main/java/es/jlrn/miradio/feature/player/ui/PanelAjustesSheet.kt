package es.jlrn.miradio.feature.player.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import es.jlrn.miradio.core.domain.model.GeografiaEspana
import es.jlrn.miradio.core.domain.model.PerfilEcualizador
import es.jlrn.miradio.core.domain.model.TemaVisual

@Composable
internal fun PanelAjustesContenido(
    paisSel: String,
    comunidadSel: String,
    provinciaSel: String,
    perfilEq: PerfilEcualizador,
    minutosApagado: Int?,
    temaVisual: TemaVisual = TemaVisual.ESTUDIO_AMBAR,
    onSelectTema: (TemaVisual) -> Unit = {},
    alarmaTexto: String? = null,
    onSelectAlarma: (Int?, Int?) -> Unit = { _, _ -> },
    onSelectPais: (String) -> Unit,
    onSelectComunidad: (String) -> Unit,
    onSelectProvincia: (String) -> Unit,
    onSelectEq: (PerfilEcualizador) -> Unit,
    onSelectTimer: (Int?) -> Unit,
    onCerrar: () -> Unit
) {
    var dialogoActivo by remember { mutableStateOf<String?>(null) }

    val paises = listOf(
        "ES" to "🇪🇸 España",
        "FR" to "🇫🇷 Francia",
        "GB" to "🇬🇧 Reino Unido",
        "US" to "🇺🇸 EE.UU.",
        "AR" to "🇦🇷 Argentina",
        "MX" to "🇲🇽 México"
    )
    val opcionesTimer = listOf(
        null to "Desactivado",
        15 to "15 minutos",
        30 to "30 minutos",
        60 to "60 minutos"
    )

    when (dialogoActivo) {
        "PAIS" -> DialogoListaSeleccion(
            titulo = "Seleccionar País",
            opciones = paises.map { it.second },
            seleccionada = paises.find { it.first == paisSel }?.second ?: paisSel,
            onElegir = { elegido -> paises.find { it.second == elegido }?.first?.let(onSelectPais); dialogoActivo = null },
            onCerrar = { dialogoActivo = null }
        )
        "CCAA" -> DialogoListaSeleccion(
            titulo = "Comunidad Autónoma (19)",
            opciones = GeografiaEspana.listaComunidades,
            seleccionada = comunidadSel,
            onElegir = { onSelectComunidad(it); dialogoActivo = null },
            onCerrar = { dialogoActivo = null }
        )
        "PROV" -> DialogoListaSeleccion(
            titulo = "Provincia de $comunidadSel",
            opciones = GeografiaEspana.provinciasDe(comunidadSel),
            seleccionada = provinciaSel,
            onElegir = { onSelectProvincia(it); dialogoActivo = null },
            onCerrar = { dialogoActivo = null }
        )
        "EQ" -> DialogoListaSeleccion(
            titulo = "Perfil de Ecualizador DSP",
            opciones = PerfilEcualizador.entries.map { it.name },
            seleccionada = perfilEq.name,
            onElegir = { nombre -> PerfilEcualizador.entries.find { it.name == nombre }?.let(onSelectEq); dialogoActivo = null },
            onCerrar = { dialogoActivo = null }
        )
        "TIMER" -> DialogoListaSeleccion(
            titulo = "Temporizador de Apagado",
            opciones = opcionesTimer.map { it.second },
            seleccionada = opcionesTimer.find { it.first == minutosApagado }?.second ?: "Desactivado",
            onElegir = { etiq -> opcionesTimer.find { it.second == etiq }?.let { onSelectTimer(it.first) }; dialogoActivo = null },
            onCerrar = { dialogoActivo = null }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Ajustes del Receptor",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = onCerrar,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Text("Listo", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        }

        Text("ZONA DE RECEPCIÓN", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)

        TarjetaDesplegable(
            etiqueta = "País",
            valorActual = paises.find { it.first == paisSel }?.second ?: paisSel,
            onClick = { dialogoActivo = "PAIS" }
        )

        if (paisSel == "ES") {
            TarjetaDesplegable(
                etiqueta = "Comunidad Autónoma",
                valorActual = comunidadSel,
                onClick = { dialogoActivo = "CCAA" }
            )
            if (comunidadSel != "Todas" && comunidadSel != "Nacional") {
                TarjetaDesplegable(
                    etiqueta = "Provincia",
                    valorActual = provinciaSel,
                    onClick = { dialogoActivo = "PROV" }
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text("SONIDO Y TEMPORIZADOR", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)

        TarjetaDesplegable(
            etiqueta = "Ecualizador DSP",
            valorActual = perfilEq.name,
            onClick = { dialogoActivo = "EQ" }
        )

        TarjetaDesplegable(
            etiqueta = "Apagado automático",
            valorActual = opcionesTimer.find { it.first == minutosApagado }?.second ?: "Desactivado",
            onClick = { dialogoActivo = "TIMER" }
        )

        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun TarjetaDesplegable(etiqueta: String, valorActual: String, onClick: () -> Unit) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(etiqueta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(valorActual, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Text("▾", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        }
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