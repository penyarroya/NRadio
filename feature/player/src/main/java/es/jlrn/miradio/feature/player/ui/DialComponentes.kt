package es.jlrn.miradio.feature.player.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import es.jlrn.miradio.core.domain.model.BandaRadio
import es.jlrn.miradio.core.domain.model.Emisora
import java.util.Locale

@Composable
internal fun PanelDialAnalogico(
    banda: BandaRadio,
    frecuencia: Float,
    enDirecto: Boolean,
    onCambioBanda: (BandaRadio) -> Unit,
    onCambioFrecuencia: (Float) -> Unit,
    onSoltarDial: (Float) -> Unit,
    escaneando: Boolean = false,
    onScanAtras: () -> Unit = {},
    onScanAdelante: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val minFreq = if (banda == BandaRadio.FM) 87.5f else 530f
    val maxFreq = if (banda == BandaRadio.FM) 108.0f else 1700f
    var ultimaMarcaHaptica by remember { mutableFloatStateOf(frecuencia) }
    val colorAcento = if (banda == BandaRadio.FM) Color(0xFF00E5FF) else Color(0xFFFFAB40)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141820)),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = banda == BandaRadio.FM,
                        onClick = { onCambioBanda(BandaRadio.FM) },
                        label = { Text("FM", fontWeight = FontWeight.Bold) }
                    )
                    FilterChip(
                        selected = banda == BandaRadio.AM,
                        onClick = { onCambioBanda(BandaRadio.AM) },
                        label = { Text("AM / OM", fontWeight = FontWeight.Bold) }
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (enDirecto) Color(0xFF00E676) else Color(0xFF546E7A))
                    )
                    Text(
                        text = if (banda == BandaRadio.FM) "FM STEREO" else "AM MONO",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (enDirecto) colorAcento else Color.Gray,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.Bottom
            ) {
                val textoFreq = if (banda == BandaRadio.FM) String.format(Locale.US, "%.1f", frecuencia) else String.format(Locale.US, "%.0f", frecuencia)
                Text(text = textoFreq, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Black, color = colorAcento)
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = if (banda == BandaRadio.FM) "MHz" else "kHz", style = MaterialTheme.typography.titleMedium, color = Color.LightGray, modifier = Modifier.padding(bottom = 6.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF0B0E14), Color(0xFF1C222D))))
                    .border(1.dp, Color(0xFF2C3545), RoundedCornerShape(10.dp))
                    .pointerInput(banda) {
                        detectHorizontalDragGestures(onDragEnd = { onSoltarDial(frecuencia) }) { change, _ ->
                            change.consume()
                            val ratio = (change.position.x / size.width).coerceIn(0f, 1f)
                            val calc = minFreq + ratio * (maxFreq - minFreq)
                            val paso = if (banda == BandaRadio.FM) 0.3f else 25f
                            if (kotlin.math.abs(calc - ultimaMarcaHaptica) >= paso) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                ultimaMarcaHaptica = calc
                            }
                            onCambioFrecuencia(calc)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
                    val totalMarcas = 40
                    val pasoX = size.width / totalMarcas
                    for (i in 0..totalMarcas) {
                        val x = i * pasoX
                        val esMayor = i % 5 == 0
                        val alto = if (esMayor) size.height * 0.48f else size.height * 0.25f
                        drawLine(
                            color = if (esMayor) Color(0xFFB0BEC5) else Color(0xFF455A64),
                            start = Offset(x, size.height - alto),
                            end = Offset(x, size.height),
                            strokeWidth = if (esMayor) 2.5f else 1.5f
                        )
                    }
                    val progreso = ((frecuencia - minFreq) / (maxFreq - minFreq)).coerceIn(0f, 1f)
                    val agujaX = progreso * size.width
                    drawLine(color = Color(0xFFFF3D00), start = Offset(agujaX, 4f), end = Offset(agujaX, size.height - 4f), strokeWidth = 5f, cap = StrokeCap.Round)
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                val marcas = if (banda == BandaRadio.FM) listOf("88", "92", "96", "100", "104", "108") else listOf("540", "750", "1000", "1250", "1500", "1700")
                marcas.forEach { m -> Text(m, style = MaterialTheme.typography.labelSmall, color = Color(0xFF90A4AE)) }
            }
        }
    }
}
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FilaPresintonias(
    presintonias: Map<Int, Emisora>,
    emisoraActivaId: String?,
    onPulsarSlot: (Int) -> Unit,
    onMantenerSlot: (Int) -> Unit
) {
    Column {
        Text(
            text = "PRESINTONÍAS (Mantén pulsado para guardar actual)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (slot in 1..6) {
                val guardada = presintonias[slot]
                val activa = guardada != null && guardada.id == emisoraActivaId
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (activa) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, if (guardada != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                        .combinedClickable(onClick = { onPulsarSlot(slot) }, onLongClick = { onMantenerSlot(slot) })
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$slot",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (activa) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = guardada?.frecuencia?.replace(" MHz", "")?.replace(" kHz", "") ?: "Vacío",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (activa) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}