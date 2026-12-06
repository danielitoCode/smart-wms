package com.tecnotactil.smartwms.infrastructure.components


import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.tecnotactil.smartwms.infrastructure.theme.AbellisTheme
import kotlinx.coroutines.delay

// ---------------------------------------------------------------------------
// Textos (el Svelte los tenía fijos en inglés): llegan de fuera para it/es/en
// ---------------------------------------------------------------------------

@Immutable
data class DeliveryCardLabels(
    val processing: String, // 0%
    val inTransit: String, // 1..99%
    val delivered: String, // 100%
    val arrivesToday: String,
    val arrived: String,
)

// ---------------------------------------------------------------------------
// Paleta propia de la tarjeta (zinc/ámbar planos). Sigue el modo del tema Abellis.
// ---------------------------------------------------------------------------

private class DeliveryPalette(
    val border: Color,
    val background: Color,
    val notch: Color,
    val head: Color,
    val mainBorder: Color,
    val mainBackground: Color,
    val amber: Color,
    val track: Color,
    val dotEnd: Color,
    val pin: Color,
    val ago: Color,
)

private val LightPalette = DeliveryPalette(
    border = Color(0xFF18181B).copy(alpha = 0.5f),
    background = Color(0xFF27272A),
    notch = Color(0xFF3F3F46),
    head = Color(0xFF52525B),
    mainBorder = Color(0xFF18181B).copy(alpha = 0.8f),
    mainBackground = Color(0xFF3F3F46),
    amber = Color(0xFFFBBF24),
    track = Color(0xFF71717A),
    dotEnd = Color(0xFF52525B),
    pin = Color(0xFFA1A1AA),
    ago = Color(0xFFA1A1AA),
)

private val DarkPalette = DeliveryPalette(
    border = Color(0xFF09090B),
    background = Color(0xFF18181B),
    notch = Color(0xFF27272A),
    head = Color(0xFF3F3F46),
    mainBorder = Color(0xFF09090B),
    mainBackground = Color(0xFF27272A),
    amber = Color(0xFFFCD34D),
    track = Color(0xFF52525B),
    dotEnd = Color(0xFF3F3F46),
    pin = Color(0xFF71717A),
    ago = Color(0xFF71717A),
)

private val TruckInk = Color(0xFF451A03)
private val EaseInOutCss = CubicBezierEasing(0.42f, 0f, 0.58f, 1f) // transition: ease-in-out

// ---------------------------------------------------------------------------
// DeliveryCard — tamaño fijo 208 x 208 dp (13rem), como el original
// ---------------------------------------------------------------------------

/**
 * Mini tarjeta de seguimiento (llegada, progreso y ubicación).
 *
 * @param progress porcentaje 0..100 (se recorta).
 * @param timeAgo texto completo ya localizado, p. ej. "hace 30 min" (en el Svelte se
 *        concatenaba " ago" dentro del componente).
 * @param simulateProgress demo: avanza +30 cada 3 s y vuelve a 0 tras llegar a 100.
 */
@Composable
fun DeliveryCard(
    labels: DeliveryCardLabels,
    modifier: Modifier = Modifier,
    progress: Int = 42,
    arrivalTime: String = "09:26",
    location: String = "",
    timeAgo: String = "",
    simulateProgress: Boolean = false,
    /** true = sin animación de la barra (prefers-reduced-motion). */
    reducedMotion: Boolean = false,
) {
    val palette = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) DarkPalette else LightPalette

    var demoProgress by remember { mutableIntStateOf(progress) }
    LaunchedEffect(simulateProgress, progress) {
        if (!simulateProgress) return@LaunchedEffect
        demoProgress = progress
        while (true) {
            delay(3000)
            demoProgress = if (demoProgress >= 100) 0 else minOf(100, demoProgress + 30)
        }
    }

    val clamped = (if (simulateProgress) demoProgress else progress).coerceIn(0, 100)
    val status = when {
        clamped <= 0 -> labels.processing
        clamped >= 100 -> labels.delivered
        else -> labels.inTransit
    }
    val headline = if (clamped >= 100) labels.arrived else labels.arrivesToday

    val fractionSpec: AnimationSpec<Float> = if (reducedMotion) snap() else tween(500, easing = EaseInOutCss)
    val fraction by animateFloatAsState(clamped / 100f, fractionSpec, label = "deliveryProgress")

    val density = LocalDensity.current
    var headHeightPx by remember { mutableIntStateOf(0) }
    val headHeight = with(density) { headHeightPx.toDp() }
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .size(208.dp)
            .shadow(12.dp, shape)
            .clip(shape)
            .background(palette.background)
            .border(1.dp, palette.border, shape),
    ) {
        // Cuerpo: cabecera + zona principal
        Column(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { headHeightPx = it.height }
                    .background(palette.head)
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp),
            ) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp, lineHeight = 13.sp, fontWeight = FontWeight.Medium,
                    ),
                    color = Color.White.copy(alpha = 0.85f),
                )
                Text(
                    text = arrivalTime,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 22.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = (-0.02).em,
                        fontFeatureSettings = "tnum",
                    ),
                    color = Color.White,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(palette.mainBackground)
                    .drawBehind { // border-top: 2px
                        drawRect(palette.mainBorder, Offset.Zero, Size(size.width, 2.dp.toPx()))
                    }
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 16.dp),
            ) {
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp, lineHeight = 13.sp, fontWeight = FontWeight.Medium,
                    ),
                    color = palette.amber,
                )

                ProgressTrack(fraction = fraction, palette = palette)

                Spacer(Modifier.weight(1f))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                    DeliveryIcon(
                        kind = DeliveryIconKind.Pin,
                        iconSize = 16.dp,
                        color = palette.pin,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = location,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold,
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = timeAgo,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.sp, lineHeight = 13.sp, fontFeatureSettings = "tnum",
                            ),
                            color = palette.ago,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
        }

        // Talón del ticket (z 10) con muesca inferior
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 8.dp)
                .zIndex(10f)
                .size(width = 20.dp, height = 112.dp)
                .background(Color.White.copy(alpha = 0.3f)),
        ) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 8.dp)
                    .fillMaxWidth()
                    .height(16.dp)
                    .graphicsLayer { rotationZ = 45f }
                    .background(palette.notch),
            )
        }

        // Línea de corte sobre el talón, solo en la zona de cabecera (z 20)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 8.dp)
                .zIndex(20f)
                .width(20.dp)
                .height(headHeight),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.fillMaxHeight().width(2.dp).background(palette.head))
        }
    }
}

// ---------------------------------------------------------------------------
// Pista de progreso: línea base, punto inicial/final, barra ámbar y camión en la punta
// ---------------------------------------------------------------------------

@Composable
private fun ProgressTrack(fraction: Float, palette: DeliveryPalette) {
    // margin: 1rem 0.125rem 1.25rem
    Box(
        modifier = Modifier
            .padding(start = 2.dp, end = 2.dp, top = 16.dp, bottom = 20.dp)
            .fillMaxWidth()
            .height(2.dp)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f) }
            .background(palette.track),
    ) {
        // requiredSize: los puntos y el camión son más grandes que la pista de 2 dp
        Box(
            Modifier.align(Alignment.CenterStart).requiredSize(12.dp).clip(CircleShape).background(palette.amber),
        )
        Box(Modifier.fillMaxWidth(fraction).height(2.dp).background(palette.amber))
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .zIndex(10f)
                .requiredSize(12.dp)
                .clip(CircleShape)
                .background(palette.dotEnd),
        )
        // Camión centrado en el extremo de la barra
        Box(Modifier.fillMaxWidth(fraction).height(2.dp).zIndex(50f)) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = 16.dp) // translate(50%, -50%) de un círculo de 32 dp
                    .requiredSize(32.dp)
                    .clip(CircleShape)
                    .background(palette.amber),
                contentAlignment = Alignment.Center,
            ) {
                DeliveryIcon(DeliveryIconKind.Truck, 18.4.dp, TruckInk)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Iconos Lucide (viewBox 24x24, trazo 2). Las rutas SVG se parsean tal cual.
// ---------------------------------------------------------------------------

private enum class DeliveryIconKind { Truck, Pin }

private val TruckPaths = listOf(
    "M14 18V6a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2v11a1 1 0 0 0 1 1h2",
    "M15 18H9",
    "M19 18h2a1 1 0 0 0 1-1v-3.65a1 1 0 0 0-.22-.624l-3.48-4.35A1 1 0 0 0 17.52 8H14",
)
private const val PinPath =
    "M20 10c0 4.993-5.539 10.193-7.399 11.799a1 1 0 0 1-1.202 0C9.539 20.193 4 14.993 4 10a8 8 0 0 1 16 0"

@Composable
private fun DeliveryIcon(
    kind: DeliveryIconKind,
    iconSize: Dp,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val paths: List<Path> = remember(kind) {
        when (kind) {
            DeliveryIconKind.Truck -> TruckPaths.map { PathParser().parsePathString(it).toPath() }
            DeliveryIconKind.Pin -> listOf(PathParser().parsePathString(PinPath).toPath())
        }
    }

    Canvas(modifier.size(iconSize)) {
        val s = size.width / 24f
        val stroke = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        scale(s, s, pivot = Offset.Zero) {
            paths.forEach { drawPath(it, color, style = stroke) }
            when (kind) {
                DeliveryIconKind.Truck -> {
                    drawCircle(color, radius = 2f, center = Offset(17f, 18f), style = stroke)
                    drawCircle(color, radius = 2f, center = Offset(7f, 18f), style = stroke)
                }
                DeliveryIconKind.Pin ->
                    drawCircle(color, radius = 3f, center = Offset(12f, 10f), style = stroke)
            }
        }
    }
}


// ---------------------------------------------------------------------------
// Datos mock (textos en español orientados a Smart WMS)
// ---------------------------------------------------------------------------

private val DeliveryLabelsMock = DeliveryCardLabels(
    processing = "Procesando",
    inTransit = "En tránsito",
    delivered = "Entregado",
    arrivesToday = "Llega hoy",
    arrived = "Llegó",
)

@Composable
private fun DeliveryCardsRow(darkTheme: Boolean) {
    AbellisTheme(darkTheme = darkTheme) {
        Row(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 0% -> "Procesando" | 42% -> "En tránsito" | 100% -> "Entregado"
            listOf(0, 42, 100).forEach { value ->
                DeliveryCard(
                    labels = DeliveryLabelsMock,
                    progress = value,
                    arrivalTime = "09:26",
                    location = "Nave 2 · Muelle 4",
                    timeAgo = "hace 30 min",
                    reducedMotion = true,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Previews
// ---------------------------------------------------------------------------

@Preview(name = "Claro · 0% / 42% / 100%", widthDp = 720, heightDp = 250, showBackground = true)
@Composable
private fun DeliveryCardLightPreview() = DeliveryCardsRow(darkTheme = false)

@Preview(name = "Oscuro · 0% / 42% / 100%", widthDp = 720, heightDp = 250, showBackground = true)
@Composable
private fun DeliveryCardDarkPreview() = DeliveryCardsRow(darkTheme = true)

// Interactiva: la barra avanza +30% cada 3 s (modo interactivo del IDE o en dispositivo).
@Preview(name = "Interactivo · simulación", widthDp = 250, heightDp = 250, showBackground = true)
@Composable
private fun DeliveryCardSimulatedPreview() {
    AbellisTheme(darkTheme = false) {
        Box(Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp)) {
            DeliveryCard(
                labels = DeliveryLabelsMock,
                progress = 0,
                arrivalTime = "09:26",
                location = "Nave 2 · Muelle 4",
                timeAgo = "hace 30 min",
                simulateProgress = true,
            )
        }
    }
}
