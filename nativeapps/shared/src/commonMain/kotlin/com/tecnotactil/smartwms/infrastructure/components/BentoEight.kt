package com.tecnotactil.smartwms.infrastructure.components


import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.tecnotactil.smartwms.infrastructure.theme.AbellisTheme
import kotlin.math.ceil
import kotlinx.coroutines.delay

// ---------------------------------------------------------------------------
// Modelo de UI: todo el texto llega de fuera (stringResource it/es/en).
// ---------------------------------------------------------------------------

@Immutable
data class BentoBar(val progress: Int, val label: String)

@Immutable
data class BentoEightUi(
    val ratingKicker: String,
    val rating: String, // p. ej. "4.8"
    val counterTarget: Int, // p. ej. 179
    val counterSuffix: String, // p. ej. "k+ movimientos / día"
    val avatarUrls: List<String>,
    val avatarsMore: String, // p. ej. "+12"
    val aiTitle: String,
    val aiQuestion: String,
    val aiAnswer: String, // texto que se "escribe"
    val reportTitle: String,
    val brandWord: String, // p. ej. "WMS"
    val bars: List<BentoBar>,
    val barsCaption: String,
    val pills: List<String>, // 3 etiquetas
    val wideTitle: String,
    val wideDescription: String,
)

// ---------------------------------------------------------------------------
// Paleta propia del bloque (colores planos de la demo, no salen del tema)
// ---------------------------------------------------------------------------

private object Bento {
    val Yellow = Color(0xFFFDE047); val YellowInk = Color(0xFFA16207)
    val Violet = Color(0xFF8B5CF6); val VioletSoft = Color(0xFFEDE9FE); val VioletInk = Color(0xFF5B21B6)
    val Orange = Color(0xFFFDBA74); val OrangeInk = Color(0xFF9A3412)
    val OrangeTitle = Color(0xFF7C2D12); val OrangeAnswer = Color(0xFF431407)
    val Lime = Color(0xFFBEF264); val LimeInk = Color(0xFF3F6212)
    val LimeAccent = Color(0xFF65A30D); val LimeDark = Color(0xFF365314)
    val Zinc = Color(0xFFD4D4D8); val ZincInk = Color(0xFF27272A)
    val Green = Color(0xFFBBF7D0); val GreenBar = Color(0xFF4ADE80)
    val GreenLabel = Color(0xFF166534); val GreenCaption = Color(0xFF14532D)
    val Rose = Color(0xFFFDA4AF); val RosePill = Color(0xFFFB7185)
    val Blue = Color(0xFFBFDBFE); val BlueInk = Color(0xFF1E3A8A); val BlueText = Color(0xFF1E40AF)
}

private val EaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val EaseCss = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)
private val EaseOutCubic = Easing { f -> val i = 1f - f; 1f - i * i * i }

private val CardShape = RoundedCornerShape(16.dp)
private val GridGap = 12.dp
private val RowMinHeight = 136.dp // 8.5rem

// ---------------------------------------------------------------------------
// Estilos de texto: display = Space Grotesk del tema; body = Inter del tema
// ---------------------------------------------------------------------------

@Composable
private fun disp(size: TextUnit, weight: FontWeight, lineHeight: Float = 1.1f, spacing: TextUnit = (-0.02).em): TextStyle =
    MaterialTheme.typography.headlineLarge.copy(
        fontSize = size,
        lineHeight = size * lineHeight,
        fontWeight = weight,
        letterSpacing = spacing,
    )

@Composable
private fun body(size: TextUnit, weight: FontWeight = FontWeight.Normal, lineHeight: Float = 1.3f): TextStyle =
    MaterialTheme.typography.bodyMedium.copy(
        fontSize = size,
        lineHeight = size * lineHeight,
        fontWeight = weight,
    )

@Composable
private fun BentoCard(
    color: Color,
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.clip(CardShape).background(color).padding(16.dp),
        horizontalAlignment = horizontalAlignment,
        verticalArrangement = verticalArrangement,
        content = content,
    )
}

/** Una fila del grid de 4 columnas: altura mínima 8.5rem y celdas que igualan la altura. */
@Composable
private fun BentoRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = RowMinHeight)
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(GridGap),
        content = content,
    )
}

// ---------------------------------------------------------------------------
// BentoEight
//
// Layout según el ANCHO DEL CONTENEDOR (válido dentro de paneles de Nav3):
//   < 600dp  -> 1 columna apilada
//   >= 600dp -> grid de 4 columnas: [1·2·1] [2·2] [1·1·2]
//   >= 768dp -> la tarjeta lima pasa a fila y las píldoras giran más
// ---------------------------------------------------------------------------

@Composable
fun BentoEight(
    ui: BentoEightUi,
    modifier: Modifier = Modifier,
    /** true = sin animaciones (prefers-reduced-motion). Decídelo desde la plataforma. */
    reducedMotion: Boolean = false,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val w = maxWidth
        val grid = w >= 600.dp
        val wide = w >= 768.dp

        if (!grid) {
            val full = Modifier.fillMaxWidth()
            Column(verticalArrangement = Arrangement.spacedBy(GridGap)) {
                RatingCard(ui, w, reducedMotion, full)
                CounterCard(ui, w, reducedMotion, full)
                AiCard(ui, wide, reducedMotion, full)
                ReportCard(ui, w, wide, full)
                BrandCard(ui, w, reducedMotion, full)
                BarsCard(ui, reducedMotion, full)
                PillsCard(ui, wide, full)
                WideCard(ui, full)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(GridGap)) {
                BentoRow {
                    RatingCard(ui, w, reducedMotion, Modifier.weight(1f).fillMaxHeight())
                    CounterCard(ui, w, reducedMotion, Modifier.weight(2f).fillMaxHeight())
                    AiCard(ui, wide, reducedMotion, Modifier.weight(1f).fillMaxHeight())
                }
                BentoRow {
                    ReportCard(ui, w, wide, Modifier.weight(2f).fillMaxHeight())
                    BrandCard(ui, w, reducedMotion, Modifier.weight(2f).fillMaxHeight())
                }
                BentoRow {
                    BarsCard(ui, reducedMotion, Modifier.weight(1f).fillMaxHeight())
                    PillsCard(ui, wide, Modifier.weight(1f).fillMaxHeight())
                    WideCard(ui, Modifier.weight(2f).fillMaxHeight())
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 1 · Valoración con ticker
// ---------------------------------------------------------------------------

@Composable
private fun RatingCard(ui: BentoEightUi, width: Dp, reducedMotion: Boolean, modifier: Modifier) {
    val fontSize = (width.value * 0.06f).coerceIn(36f, 68f).sp // clamp(2.25rem, 6vw, 4.25rem)
    BentoCard(Bento.Yellow, modifier) {
        Text(ui.ratingKicker, style = body(14.4.sp, FontWeight.Bold), color = Bento.YellowInk)
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.Top) {
            Ticker(ui.rating, fontSize, reducedMotion)
            Text(
                "★",
                style = body(20.sp, FontWeight.Normal, 1f),
                color = Bento.YellowInk,
                modifier = Modifier.padding(start = 2.dp, top = 6.dp),
            )
        }
    }
}

@Composable
private fun Ticker(text: String, fontSize: TextUnit, reducedMotion: Boolean) {
    var ready by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) { ready = true }

    val style = disp(fontSize, FontWeight.Black, 1f, (-0.04).em)
    Row {
        text.forEachIndexed { index, ch ->
            val delayMs = index * 60
            val moveSpec: AnimationSpec<Float> =
                if (reducedMotion) snap() else tween(550, delayMs, EaseOut)
            val fadeSpec: AnimationSpec<Float> =
                if (reducedMotion) snap() else tween(400, delayMs, EaseCss)
            val offset by animateFloatAsState(if (ready) 0f else 1f, moveSpec, label = "digitMove")
            val alpha by animateFloatAsState(if (ready) 1f else 0f, fadeSpec, label = "digitFade")

            Text(
                text = ch.toString(),
                style = style,
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier.graphicsLayer {
                    translationY = offset * 0.4f * fontSize.toPx() // translateY(0.4em)
                    this.alpha = alpha
                },
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 2 · Contador + avatares
// ---------------------------------------------------------------------------

@Composable
private fun CounterCard(ui: BentoEightUi, width: Dp, reducedMotion: Boolean, modifier: Modifier) {
    val fontSize = (width.value * 0.03f).coerceIn(21.6f, 28f).sp // clamp(1.35rem, 3vw, 1.75rem)
    BentoCard(Bento.Violet, modifier) {
        CounterText(ui.counterTarget, ui.counterSuffix, fontSize, reducedMotion)
        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((-9).dp), // solape, como margin-left -0.55rem
        ) {
            ui.avatarUrls.forEachIndexed { i, url ->
                AsyncImage(
                    model = url,
                    contentDescription = null, // decorativo
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .zIndex((ui.avatarUrls.size - i).toFloat()) // el primero queda arriba
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Bento.VioletSoft)
                        .border(2.dp, Bento.Violet, CircleShape),
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Bento.VioletSoft)
                    .border(2.dp, Bento.Violet, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(ui.avatarsMore, style = body(10.4.sp, FontWeight.Bold, 1f), color = Bento.VioletInk)
            }
        }
    }
}

@Composable
private fun CounterText(target: Int, suffix: String, fontSize: TextUnit, reducedMotion: Boolean) {
    val value = remember { Animatable(if (reducedMotion) target.toFloat() else 0f) }
    LaunchedEffect(target, reducedMotion) {
        if (reducedMotion) {
            value.snapTo(target.toFloat())
        } else {
            value.snapTo(0f)
            value.animateTo(target.toFloat(), tween(1400, easing = EaseOutCubic))
        }
    }
    Text(
        text = "${ceil(value.value).toInt()}$suffix",
        style = disp(fontSize, FontWeight.Bold, 1.2f),
        color = Color.White,
    )
}

// ---------------------------------------------------------------------------
// 3 · IA integrada (icono bot + texto que se escribe)
// ---------------------------------------------------------------------------

@Composable
private fun AiCard(ui: BentoEightUi, wide: Boolean, reducedMotion: Boolean, modifier: Modifier) {
    BentoCard(Bento.Orange, modifier) {
        BotIcon(if (wide) 44.dp else 32.dp, Bento.OrangeInk)
        Text(
            ui.aiTitle,
            style = body(14.sp, FontWeight.Bold),
            color = Bento.OrangeTitle,
            modifier = Modifier.padding(top = 6.dp),
        )
        Spacer(Modifier.weight(1f))
        Text(ui.aiQuestion, style = body(12.8.sp, FontWeight.SemiBold), color = Bento.OrangeInk)
        TypingLine(ui.aiAnswer, reducedMotion)
    }
}

/** Icono "bot" de Lucide (viewBox 24x24, trazo 2, extremos redondeados). */
@Composable
private fun BotIcon(iconSize: Dp, color: Color) {
    Canvas(Modifier.size(iconSize)) {
        val s = this.size.width / 24f
        val strokeW = 2f * s
        val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)

        drawPath(
            Path().apply {
                moveTo(12f * s, 8f * s); lineTo(12f * s, 4f * s); lineTo(8f * s, 4f * s)
            },
            color = color, style = stroke,
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(4f * s, 8f * s),
            size = Size(16f * s, 12f * s),
            cornerRadius = CornerRadius(2f * s),
            style = stroke,
        )
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(
            color, Offset(x1 * s, y1 * s), Offset(x2 * s, y2 * s),
            strokeWidth = strokeW, cap = StrokeCap.Round,
        )
        line(2f, 14f, 4f, 14f); line(20f, 14f, 22f, 14f)
        line(15f, 13f, 15f, 15f); line(9f, 13f, 9f, 15f)
    }
}

@Composable
private fun TypingLine(full: String, reducedMotion: Boolean) {
    var typed by remember { mutableStateOf(if (reducedMotion) full else "") }

    LaunchedEffect(full, reducedMotion) {
        if (reducedMotion) {
            typed = full
            return@LaunchedEffect
        }
        delay(900)
        while (true) {
            for (i in 0..full.length) {
                typed = full.take(i)
                delay(55)
            }
            delay(2200)
            typed = ""
            delay(900)
        }
    }

    // Cursor parpadeante (steps(1) a 1s: 500 ms visible, 500 ms oculto)
    val caretAlpha by rememberInfiniteTransition(label = "caret").animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1000
                1f at 0
                1f at 499
                0f at 500
                0f at 999
            },
            repeatMode = RepeatMode.Restart,
        ),
        label = "caretAlpha",
    )

    Row(Modifier.heightIn(min = 20.dp), verticalAlignment = Alignment.Bottom) {
        Text(
            text = typed,
            style = body(16.sp, FontWeight.Bold, 1.25f),
            color = Bento.OrangeAnswer,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (!reducedMotion) {
            Box(
                Modifier
                    .padding(start = 1.dp, bottom = 2.dp)
                    .size(width = 7.dp, height = 16.dp)
                    .graphicsLayer { alpha = caretAlpha }
                    .background(Bento.OrangeAnswer),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 4 · Informe de progreso (título + mock de documento)
// ---------------------------------------------------------------------------

@Composable
private fun ReportCard(ui: BentoEightUi, width: Dp, wide: Boolean, modifier: Modifier) {
    val titleSize = (width.value * 0.025f).coerceIn(18.4f, 24f).sp // clamp(1.15rem, 2.5vw, 1.5rem)
    val title: @Composable (Modifier) -> Unit = { m ->
        Text(
            ui.reportTitle,
            style = disp(titleSize, FontWeight.Black, 1.15f),
            color = Bento.LimeInk,
            modifier = m,
        )
    }

    BentoCard(Bento.Lime, modifier, verticalArrangement = Arrangement.Center) {
        if (wide) {
            // row-reverse: documento a la izquierda, título a la derecha
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ReportMock()
                title(Modifier.weight(1f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                title(Modifier)
                ReportMock()
            }
        }
    }
}

@Composable
private fun ReportMock() {
    Column(
        modifier = Modifier
            .width(152.dp) // 9.5rem
            .heightIn(max = 112.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.7f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(Modifier.fillMaxWidth(0.55f).height(9.dp).clip(CircleShape).background(Bento.LimeAccent))
        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Bento.LimeDark.copy(alpha = 0.18f)))
        Box(Modifier.fillMaxWidth(0.7f).height(6.dp).clip(CircleShape).background(Bento.LimeDark.copy(alpha = 0.18f)))
        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(3) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(32.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Bento.LimeAccent.copy(alpha = 0.25f)),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 5 · Palabra de marca (hover/pulsación: la palabra pequeña crece sobre la grande)
// ---------------------------------------------------------------------------

@Composable
private fun BrandCard(ui: BentoEightUi, width: Dp, reducedMotion: Boolean, modifier: Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var pressed by remember { mutableStateOf(false) }
    val active = hovered || pressed

    val spec: AnimationSpec<Float> = if (reducedMotion) snap() else tween(300, easing = EaseOut)
    val t by animateFloatAsState(if (active) 1f else 0f, spec, label = "brandHover")

    val big = (width.value * 0.08f).coerceIn(40f, 88f).sp // clamp(2.5rem, 8vw, 5.5rem)
    val small = (width.value * 0.025f).coerceIn(17.6f, 28f) // clamp(1.1rem, 2.5vw, 1.75rem)
    val smallScale = small / big.value
    val style = disp(big, FontWeight.Black, 1f, (-0.04).em)

    BentoCard(
        color = Bento.Zinc,
        modifier = modifier
            .hoverable(interaction)
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    pressed = true
                    tryAwaitRelease()
                    pressed = false
                })
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
            Text(
                text = ui.brandWord,
                style = style,
                color = Bento.ZincInk.copy(alpha = 0.14f),
                modifier = Modifier.graphicsLayer { alpha = lerp(1f, 0.55f, t) },
            )
            // Se dibuja ya en tamaño grande y se escala: evita re-medir texto en cada cuadro
            Text(
                text = ui.brandWord,
                style = style,
                color = Bento.ZincInk,
                modifier = Modifier.graphicsLayer {
                    val s = lerp(smallScale, 1f, t)
                    scaleX = s
                    scaleY = s
                },
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 6 · Gráfico de barras semanal
// ---------------------------------------------------------------------------

@Composable
private fun BarsCard(ui: BentoEightUi, reducedMotion: Boolean, modifier: Modifier) {
    var on by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) {
        if (!reducedMotion) delay(120)
        on = true
    }

    BentoCard(Bento.Green, modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().height(100.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ui.bars.forEach { bar ->
                val spec: AnimationSpec<Float> = if (reducedMotion) snap() else tween(700, easing = EaseOut)
                val fraction by animateFloatAsState(
                    targetValue = if (on) bar.progress / 100f else 0f,
                    animationSpec = spec,
                    label = "bar",
                )
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                        Box(
                            Modifier
                                .heightIn(min = 2.dp)
                                .fillMaxHeight(fraction)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp, 8.dp, 4.dp, 4.dp))
                                .background(Bento.GreenBar),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(bar.label, style = body(10.4.sp, FontWeight.Bold, 1f), color = Bento.GreenLabel)
                }
            }
        }
        Text(
            ui.barsCaption,
            style = body(14.4.sp, FontWeight.Bold),
            color = Bento.GreenCaption,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

// ---------------------------------------------------------------------------
// 7 · Píldoras inclinadas
// ---------------------------------------------------------------------------

@Composable
private fun PillsCard(ui: BentoEightUi, wide: Boolean, modifier: Modifier) {
    val tilt = if (wide) 4f else 2f
    BentoCard(Bento.Rose, modifier, verticalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterVertically)) {
        ui.pills.forEachIndexed { i, label ->
            val angle = when (i) { 0 -> -tilt; 1 -> tilt; else -> 0f }
            Text(
                text = label,
                style = body(14.sp, FontWeight.SemiBold, 1.2f),
                color = Color.White,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { rotationZ = angle }
                    .clip(CircleShape)
                    .background(Bento.RosePill)
                    .border(1.dp, Bento.RosePill, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 8 · Recordatorios (mock de lista + copy)
// ---------------------------------------------------------------------------

@Composable
private fun WideCard(ui: BentoEightUi, modifier: Modifier) {
    val chips = listOf(Color(0xFF3B82F6), Color(0xFF60A5FA), Color(0xFF93C5FD))
    val lineWidths = listOf(1f, 0.75f, 0.5f)

    BentoCard(Bento.Blue, modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.55f))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            chips.forEachIndexed { i, chip ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(24.dp).clip(RoundedCornerShape(6.dp)).background(chip))
                    Box(
                        Modifier
                            .fillMaxWidth(lineWidths[i])
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(Bento.BlueText.copy(alpha = 0.18f)),
                    )
                }
            }
        }
        Column(Modifier.padding(top = 14.dp)) {
            Text(ui.wideTitle, style = disp(16.8.sp, FontWeight.Black, 1.2f), color = Bento.BlueInk)
            Text(
                ui.wideDescription,
                style = body(13.sp, FontWeight.Normal, 1.4f),
                color = Bento.BlueText,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
    }
}


// ---------------------------------------------------------------------------
// Datos mock (mismos textos del bloque Svelte)
// ---------------------------------------------------------------------------

internal val BentoEightMock = BentoEightUi(
    ratingKicker = "Alta valoración",
    rating = "4.8",
    counterTarget = 179,
    counterSuffix = "k+ movimientos / día",
    avatarUrls = (1..5).map { "https://i.pravatar.cc/80?u=wms$it" },
    avatarsMore = "+12",
    aiTitle = "IA integrada",
    aiQuestion = "¿Stock de SKU-88?",
    aiAnswer = "SKU-88: 240 u. en Nave 2",
    reportTitle = "Generar informe de progreso",
    brandWord = "WMS",
    bars = listOf(
        BentoBar(30, "L"), BentoBar(70, "M"), BentoBar(60, "X"), BentoBar(90, "J"),
        BentoBar(45, "V"), BentoBar(20, "S"), BentoBar(55, "D"),
    ),
    barsCaption = "Revisión semanal",
    pills = listOf("Receiving", "Picking", "Shipping"),
    wideTitle = "Recordatorios diarios",
    wideDescription = "Mantén el foco en olas, conteos y cierres de muelle.",
)

// ---------------------------------------------------------------------------
// Host del preview
// ---------------------------------------------------------------------------

/** El IDE no descarga imágenes de red: los avatares se pintan como bloques de color. */
@OptIn(ExperimentalCoilApi::class)
@Composable
private fun BentoEightPreviewHost(darkTheme: Boolean) {
    val imageHandler = remember {
        AsyncImagePreviewHandler { ColorImage(Color(0xFFC4B5FD).toArgb()) }
    }

    CompositionLocalProvider(LocalAsyncImagePreviewHandler provides imageHandler) {
        AbellisTheme(darkTheme = darkTheme) {
            Box(
                Modifier
                    .background(MaterialTheme.colorScheme.background)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            ) {
                BentoEight(
                    ui = BentoEightMock,
                    reducedMotion = true, // fotograma final estático para la captura
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Previews: un ancho por cada variante de layout
// ---------------------------------------------------------------------------

@Preview(name = "Compact · 1 columna", widthDp = 380, heightDp = 1500, showBackground = true)
@Composable
private fun BentoCompactPreview() = BentoEightPreviewHost(darkTheme = false)

@Preview(name = "Medium · grid 4 col", widthDp = 700, heightDp = 640, showBackground = true)
@Composable
private fun BentoMediumPreview() = BentoEightPreviewHost(darkTheme = false)

@Preview(name = "Expanded · grid + fila", widthDp = 1000, heightDp = 620, showBackground = true)
@Composable
private fun BentoExpandedPreview() = BentoEightPreviewHost(darkTheme = false)

@Preview(name = "Expanded · oscuro", widthDp = 1000, heightDp = 620, showBackground = true)
@Composable
private fun BentoExpandedDarkPreview() = BentoEightPreviewHost(darkTheme = true)

// Interactiva: con animaciones reales (ticker, contador, escritura, barras, hover).
@Preview(name = "Interactivo · animado", widthDp = 1000, heightDp = 620, showBackground = true)
@Composable
private fun BentoAnimatedPreview() {
    AbellisTheme(darkTheme = false) {
        Box(Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp)) {
            BentoEight(ui = BentoEightMock)
        }
    }
}
