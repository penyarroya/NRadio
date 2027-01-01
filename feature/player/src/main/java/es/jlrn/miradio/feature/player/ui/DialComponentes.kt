package es.jlrn.miradio.feature.player.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import es.jlrn.miradio.core.domain.model.TemaVisual
import kotlin.math.abs

@Composable
internal fun PanelDialAnalogico(
    banda: BandaRadio,
    frecuencia: Float,
    enDirecto: Boolean,
    metadatosDirecto: String = "",
    temaVisual: TemaVisual = TemaVisual.ESTUDIO_AMBAR,
    onCambioBanda: (BandaRadio) -> Unit,
    onCambioFrecuencia: (Float) -> Unit,
    onSoltarDial: (Float) -> Unit,
    escaneando: Boolean = false,
    onScanAtras: () -> Unit = {},
    onScanAdelante: () -> Unit = {}
) {
    val minFreq = if (banda == BandaRadio.FM) 87.5f else 530f
    val maxFreq = if (banda == BandaRadio.FM) 108.0f else 1700f
    val haptics = LocalHapticFeedback.current
    var ultimoPasoHaptico by remember(banda) { mutableFloatStateOf(frecuencia) }

    val colorFondo = Color(temaVisual.fondoDialHex)
    val colorBorde = Color(temaVisual.bordeDialHex)
    val colorAcento = Color(temaVisual.acentoDialHex)
    val colorMarcaMayor = if (temaVisual.esClaro) Color(0xFF1E293B) else Color(0xFFE2E8F0)
    val colorMarcaMenor = if (temaVisual.esClaro) Color(0xFF94A3B8) else Color(0xFF475569)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colorFondo,
        border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(colorBorde, colorAcento.copy(alpha = 0.85f), colorBorde))),
        shadowElevation = 6.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BandaRadio.entries.forEach { b ->
                        FilterChip(
                            selected = banda == b,
                            onClick = { onCambioBanda(b) },
                            label = { Text(b.name, fontWeight = FontWeight.Bold) }
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VumetroEstereoLed(enDirecto = enDirecto)
                    Text(
                        text = if (enDirecto) "● STEREO" else "○ STANDBY",
                        color = if (enDirecto) Color(0xFF00E676) else colorMarcaMenor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            val textoFreq = if (banda == BandaRadio.FM) {
                String.format(java.util.Locale.US, "%.1f MHz", frecuencia)
            } else {
                "${frecuencia.toInt()} kHz"
            }
            Text(
                text = textoFreq,
                color = colorAcento,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Spacer(modifier = Modifier.height(6.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .pointerInput(banda) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                val delta = (dragAmount / size.width) * (maxFreq - minFreq)
                                val nueva = (frecuencia + delta).coerceIn(minFreq, maxFreq)
                                val umbral = if (banda == BandaRadio.FM) 0.3f else 25f
                                if (abs(nueva - ultimoPasoHaptico) >= umbral) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    ultimoPasoHaptico = nueva
                                }
                                onCambioFrecuencia(nueva)
                            },
                            onDragEnd = { onSoltarDial(frecuencia) }
                        )
                    }
            ) {
                val w = size.width
                val h = size.height
                val marcas = 40
                for (i in 0..marcas) {
                    val x = (w / marcas) * i
                    val esMayor = i % 5 == 0
                    val altoMarca = if (esMayor) h * 0.46f else h * 0.24f
                    drawLine(
                        color = if (esMayor) colorMarcaMayor else colorMarcaMenor,
                        start = Offset(x, h * 0.22f),
                        end = Offset(x, h * 0.22f + altoMarca),
                        strokeWidth = if (esMayor) 3f else 1.5f
                    )
                }
                val progreso = ((frecuencia - minFreq) / (maxFreq - minFreq)).coerceIn(0f, 1f)
                val xAguja = progreso * w
                drawLine(
                    color = Color(0xFFFF3D00),
                    start = Offset(xAguja, 0f),
                    end = Offset(xAguja, h),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )
            }

            if (metadatosDirecto.isNotBlank() && enDirecto) {
                Text(
                    text = "♪ $metadatosDirecto",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (temaVisual.esClaro) Color(0xFF047857) else Color(0xFF00E676),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onScanAtras,
                    enabled = !escaneando,
                    border = BorderStroke(1.dp, colorBorde),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    Text("◀ SCAN", color = colorAcento, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onScanAdelante,
                    enabled = !escaneando,
                    border = BorderStroke(1.dp, colorBorde),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    Text("SCAN ▶", color = colorAcento, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun VumetroEstereoLed(enDirecto: Boolean) {
    val inf = rememberInfiniteTransition(label = "vu_meter")
    val nivelL by inf.animateFloat(
        initialValue = 0.25f,
        targetValue = if (enDirecto) 0.95f else 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(290, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ledL"
    )
    val nivelR by inf.animateFloat(
        initialValue = 0.35f,
        targetValue = if (enDirecto) 0.88f else 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(230, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ledR"
    )

    Canvas(modifier = Modifier.width(84.dp).height(14.dp)) {
        val total = 10
        val gap = 2.dp.toPx()
        val wLed = (size.width - (total - 1) * gap) / total
        val hLed = 4.5.dp.toPx()
        val actL = if (enDirecto) (nivelL * total).toInt() else 0
        val actR = if (enDirecto) (nivelR * total).toInt() else 0

        for (i in 0 until total) {
            val c = when {
                i >= 8 -> Color(0xFFFF1744)
                i >= 6 -> Color(0xFFFFC400)
                else -> Color(0xFF00E676)
            }
            val x = i * (wLed + gap)
            drawRect(color = if (i < actL) c else c.copy(alpha = 0.2f), topLeft = Offset(x, 1.dp.toPx()), size = Size(wLed, hLed))
            drawRect(color = if (i < actR) c else c.copy(alpha = 0.2f), topLeft = Offset(x, 8.dp.toPx()), size = Size(wLed, hLed))
        }
    }
}