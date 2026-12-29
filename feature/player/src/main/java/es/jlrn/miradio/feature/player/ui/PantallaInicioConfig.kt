package es.jlrn.miradio.feature.player.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import es.jlrn.miradio.core.domain.model.GeografiaEspana
import es.jlrn.miradio.core.domain.model.PerfilEcualizador

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PantallaInicioConfig(
    paisSel: String,
    comunidadSel: String,
    provinciaSel: String,
    perfilEq: PerfilEcualizador,
    minutosApagado: Int?,
    auricularesConectados: Boolean,
    autoPlayAuriculares: Boolean,
    totalEmisoras: Int,
    onSelectPais: (String) -> Unit,
    onSelectComunidad: (String) -> Unit,
    onSelectProvincia: (String) -> Unit,
    onSelectEq: (PerfilEcualizador) -> Unit,
    onSelectTimer: (Int?) -> Unit,
    onToggleAutoPlayAuriculares: (Boolean) -> Unit,
    onEntrarRadio: () -> Unit
) {
    var menuPais by remember { mutableStateOf(false) }
    var menuCom by remember { mutableStateOf(false) }
    var menuProv by remember { mutableStateOf(false) }

    val paises = listOf("ES" to "🇪🇸 España", "FR" to "🇫🇷 Francia", "GB" to "🇬🇧 Reino Unido", "US" to "🇺🇸 EE.UU.", "AR" to "🇦🇷 Argentina", "MX" to "🇲🇽 México")

    Scaffold(
        topBar = { TopAppBar(title = { Text("NRadio · Centro de Control", fontWeight = FontWeight.ExtraBold) }) },
        bottomBar = {
            Surface(tonalElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onEntrarRadio,
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp).height(54.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("SINTONIZAR RADIO ($totalEmisoras emisoras)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("ZONA DE RECEPCIÓN", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(onClick = { menuPais = true }, modifier = Modifier.fillMaxWidth()) {
                                Text(paises.find { it.first == paisSel }?.second ?: paisSel, maxLines = 1)
                            }
                            DropdownMenu(expanded = menuPais, onDismissRequest = { menuPais = false }) {
                                paises.forEach { (c, n) -> DropdownMenuItem(text = { Text(n) }, onClick = { onSelectPais(c); menuPais = false }) }
                            }
                        }
                        if (paisSel == "ES") {
                            Box(modifier = Modifier.weight(1f)) {
                                OutlinedButton(onClick = { menuCom = true }, modifier = Modifier.fillMaxWidth()) {
                                    Text("CCAA: $comunidadSel", maxLines = 1)
                                }
                                DropdownMenu(expanded = menuCom, onDismissRequest = { menuCom = false }, modifier = Modifier.heightIn(max = 320.dp)) {
                                    GeografiaEspana.listaComunidades.forEach { com ->
                                        DropdownMenuItem(text = { Text(com) }, onClick = { onSelectComunidad(com); menuCom = false })
                                    }
                                }
                            }
                        }
                    }
                    if (paisSel == "ES" && comunidadSel != "Todas" && comunidadSel != "Nacional") {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            FilledTonalButton(onClick = { menuProv = true }, modifier = Modifier.fillMaxWidth()) {
                                Text("Provincia: $provinciaSel (Pulsa para cambiar)")
                            }
                            DropdownMenu(expanded = menuProv, onDismissRequest = { menuProv = false }) {
                                GeografiaEspana.provinciasDe(comunidadSel).forEach { prov ->
                                    DropdownMenuItem(text = { Text(prov) }, onClick = { onSelectProvincia(prov); menuProv = false })
                                }
                            }
                        }
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("AURICULARES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (auricularesConectados) "● CONECTADOS" else "○ DESCONECTADOS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (auricularesConectados) Color(0xFF00C853) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Encender radio al conectar cascos", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(checked = autoPlayAuriculares, onCheckedChange = onToggleAutoPlayAuriculares)
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ECUALIZADOR DE AUDIO (DSP)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PerfilEcualizador.entries.forEach { p ->
                            FilterChip(selected = perfilEq == p, onClick = { onSelectEq(p) }, label = { Text(p.name, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("TEMPORIZADOR DE APAGADO", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(null to "Off", 15 to "15m", 30 to "30m", 60 to "60m").forEach { (mins, etiq) ->
                            FilterChip(selected = minutosApagado == mins, onClick = { onSelectTimer(mins) }, label = { Text(etiq) })
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}