package es.jlrn.miradio.feature.player.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.unit.dp
import es.jlrn.miradio.core.domain.model.BandaRadio
import java.util.Locale

@Composable
internal fun PanelDialAnalogico(
    banda: BandaRadio,
    frecuencia: Float,
    enDirecto: Boolean,
    metadatosDirecto: String = "",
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
        Column(modifier = Modifier.padding(12.dp)) {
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onScanAtras,
                    enabled = !escaneando,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text("◀ SCAN", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }

                Row(verticalAlignment = Alignment.Bottom) {
                    val textoFreq = if (banda == BandaRadio.FM) String.format(Locale.US, "%.1f", frecuencia) else String.format(Locale.US, "%.0f", frecuencia)
                    Text(text = textoFreq, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, color = colorAcento)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = if (banda == BandaRadio.FM) "MHz" else "kHz", style = MaterialTheme.typography.labelLarge, color = Color.LightGray, modifier = Modifier.padding(bottom = 4.dp))
                }

                FilledTonalButton(
                    onClick = onScanAdelante,
                    enabled = !escaneando,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text(if (escaneando) "BUSCANDO..." else "SCAN ▶", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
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
@Composable
private fun VumetroEstereoLed(enDirecto: Boolean) {
    val inf = androidx.compose.animation.core.rememberInfiniteTransition(label = "vu_meter")
    val nivelL by inf.animateFloat(
        initialValue = 0.25f,
        targetValue = if (enDirecto) 0.95f else 0.0f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(290, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "ledL"
    )
    val nivelR by inf.animateFloat(
        initialValue = 0.35f,
        targetValue = if (enDirecto) 0.88f else 0.0f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(230, easing = androidx.compose.animation.core.LinearOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "ledR"
    )

    Canvas(modifier = Modifier.width(86.dp).height(14.dp)) {
        val total = 10
        val wLed = (size.width - (total - 1) * 2.dp.toPx()) / total
        val hLed = 4.5.dp.toPx()
        val actL = if (enDirecto) (nivelL * total).toInt() else 0
        val actR = if (enDirecto) (nivelR * total).toInt() else 0

        for (i in 0 until total) {
            val c = when {
                i >= 8 -> Color(0xFFFF1744)
                i >= 6 -> Color(0xFFFFC400)
                else -> Color(0xFF00E676)
            }
            val x = i * (wLed + 2.dp.toPx())
            drawRect(color = if (i < actL) c else c.copy(alpha = 0.2f), topLeft = Offset(x, 1.dp.toPx()), size = androidx.compose.ui.geometry.Size(wLed, hLed))
            drawRect(color = if (i < actR) c else c.copy(alpha = 0.2f), topLeft = Offset(x, 8.dp.toPx()), size = androidx.compose.ui.geometry.Size(wLed, hLed))
        }
    }
}