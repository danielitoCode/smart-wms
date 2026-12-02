package com.tecnotactil.smartwms.infrastructure.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.tecnotactil.smartwms.infrastructure.theme.AbellisTheme
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

// ---------------------------------------------------------------------------
// Tokens locales (--aperture-ground / --aperture-ink / --aperture-opening).
// Son propios del bloque (escena cinematográfica oscura), no salen del tema.
// ---------------------------------------------------------------------------

@Immutable
data class ApertureColors(
    val ground: Color = Color(0xFF0D0E12),
    val ink: Color = Color(0xFFE9E7E1),
    val opening: Color = Color(0xFF1D1F26),
)

// ---------------------------------------------------------------------------
// Forma de apertura: clip-path: circle(R% at 50% 45%)
// En CSS el porcentaje del radio es relativo a sqrt(w² + h²) / √2.
// ---------------------------------------------------------------------------

private class ApertureShape(private val percent: Float) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val reference = sqrt((size.width * size.width + size.height * size.height) / 2f)
        val radius = percent / 100f * reference
        return Outline.Generic(
            Path().apply {
                addOval(Rect(center = Offset(size.width * 0.5f, size.height * 0.45f), radius = radius))
            },
        )
    }
}

private fun apertureRadiusPercent(progress: Float): Float {
    val inv = 1f - progress
    val eased = 1f - inv * inv * inv // ease-out cúbico
    return 4f + (150f - 4f) * eased // minR 4%, maxR 150%
}

private fun clamp01(v: Float) = v.coerceIn(0f, 1f)

// ---------------------------------------------------------------------------
// Escenario (sin estado): dibuja la escena fija para un progreso 0..1.
// Úsalo con cualquier fuente de scroll (ScrollState, LazyListState, gesto, animación).
// Ocupa el tamaño que le dé el padre (equivale al "pin" de 100vh).
// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApertureRevealStage(
    progress: () -> Float, // se lee en fases de layout/draw: no recompone por cuadro
    modifier: Modifier = Modifier,
    colors: ApertureColors = ApertureColors(),
    /** true = apertura completa, sin clip ni velo (equivale a prefers-reduced-motion). */
    reducedMotion: Boolean = false,
    media: @Composable () -> Unit,
    lead: @Composable () -> Unit,
    trail: @Composable () -> Unit,
    caption: (@Composable () -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
    hint: (@Composable () -> Unit)? = null,
) {
    val p: () -> Float = if (reducedMotion) ({ 1f }) else progress
    val typography = MaterialTheme.typography

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.ground)
            .clipToBounds(),
    ) {
        // clamp(1.85rem, 6vw, 3.75rem) -> 30..60sp según el ancho del contenedor
        val headlineSize = (maxWidth.value * 0.06f).coerceIn(30f, 60f)
        val headlineStyle = typography.headlineLarge.copy(
            fontSize = headlineSize.sp,
            lineHeight = (headlineSize * 1.05f).sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.035).em,
            textAlign = TextAlign.Center,
        )
        val captionStyle = typography.bodyLarge.copy(
            fontSize = 15.2.sp,
            lineHeight = 25.sp,
            textAlign = TextAlign.Center,
        )
        val hintStyle = typography.labelSmall.copy(
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.14.em,
        )

        // 1) Media recortada por la apertura circular
        Box(
            modifier = Modifier.fillMaxSize().then(
                if (reducedMotion) {
                    Modifier
                } else {
                    Modifier.graphicsLayer {
                        shape = ApertureShape(apertureRadiusPercent(p()))
                        clip = true
                    }
                },
            ),
        ) { media() }

        // 2) Velo radial que se disipa con el progreso
        if (!reducedMotion) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 1f - p() * 0.85f }
                    .drawBehind {
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.45f
                        // "farthest-corner": distancia al vértice más lejano
                        val radius = hypot(max(cx, size.width - cx), max(cy, size.height - cy))
                        drawRect(
                            Brush.radialGradient(
                                0f to colors.ground.copy(alpha = 0f), // evita franja oscura al interpolar
                                0.42f to colors.ground,
                                1f to colors.ground,
                                center = Offset(cx, cy),
                                radius = radius,
                            ),
                        )
                    },
            )
        }

        // 3) Copy: titular + caption + acción
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.92f)
                .widthIn(max = 896.dp) // 56rem
                .padding(horizontal = 20.dp)
                .graphicsLayer { translationY = -p() * 12.dp.toPx() },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CompositionLocalProvider(
                LocalTextStyle provides headlineStyle,
                LocalContentColor provides colors.ink,
            ) {
                FlowRow(
                    modifier = Modifier.semantics(mergeDescendants = true) { heading() },
                    horizontalArrangement = Arrangement.spacedBy(
                        (headlineSize * 0.2f).dp,
                        Alignment.CenterHorizontally,
                    ),
                    verticalArrangement = Arrangement.spacedBy((headlineSize * 0.15f).dp),
                ) {
                    Box(Modifier.align(Alignment.CenterVertically)) { lead() }

                    // Barra "opening": ancho (4 + 28·p)ch, alto 0.15em. 1ch ≈ 0.55em.
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .layout { measurable, constraints ->
                                val em = headlineSize.sp.toPx()
                                val w = ((4f + p() * 28f) * em * 0.55f)
                                    .roundToInt()
                                    .coerceAtMost(constraints.maxWidth)
                                val h = (em * 0.15f).roundToInt().coerceAtLeast(1)
                                val placeable = measurable.measure(Constraints.fixed(w, h))
                                layout(w, h) { placeable.place(0, 0) }
                            }
                            .clip(CircleShape)
                            .background(colors.opening.copy(alpha = 0.35f)),
                    )

                    Box(Modifier.align(Alignment.CenterVertically)) { trail() }
                }
            }

            if (caption != null) {
                Column(
                    modifier = Modifier
                        .padding(top = 28.dp)
                        .widthIn(max = 576.dp) // 36rem
                        .graphicsLayer { alpha = clamp01((p() - 0.35f) / 0.35f) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CompositionLocalProvider(
                        LocalTextStyle provides captionStyle,
                        LocalContentColor provides colors.ink.copy(alpha = 0.82f),
                    ) { caption() }

                    if (action != null) {
                        Box(Modifier.padding(top = 20.dp)) { action() }
                    }
                }
            }
        }

        // 4) Pista inferior ("desplázate")
        if (hint != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp)
                    .graphicsLayer { alpha = clamp01(1f - p() * 2.2f) },
            ) {
                CompositionLocalProvider(
                    LocalTextStyle provides hintStyle,
                    LocalContentColor provides colors.ink.copy(alpha = 0.55f),
                ) { hint() }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Botón de acción (equivale a `.ap-action a`)
// ---------------------------------------------------------------------------

@Composable
fun ApertureActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: ApertureColors = ApertureColors(),
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(colors.ink.copy(alpha = 0.12f))
            .border(1.dp, colors.ink.copy(alpha = 0.22f), CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = colors.ink,
        )
    }
}

// ---------------------------------------------------------------------------
// Contenedor con scroll propio: ideal cuando la sección ES la pantalla
// (un destino de Nav3 completo). Crea un recorrido de `length` veces el alto
// visible y mantiene el escenario fijo mientras el usuario desliza.
// ---------------------------------------------------------------------------

@Composable
fun ApertureReveal(
    modifier: Modifier = Modifier,
    length: Float = 2.5f,
    colors: ApertureColors = ApertureColors(),
    reducedMotion: Boolean = false,
    media: @Composable () -> Unit,
    lead: @Composable () -> Unit,
    trail: @Composable () -> Unit,
    caption: (@Composable () -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
    hint: (@Composable () -> Unit)? = null,
) {
    if (reducedMotion) {
        ApertureRevealStage(
            progress = { 1f },
            modifier = modifier,
            colors = colors,
            reducedMotion = true,
            media = media, lead = lead, trail = trail,
            caption = caption, action = action, hint = hint,
        )
        return
    }

    val scrollState = rememberScrollState()

    BoxWithConstraints(modifier.fillMaxSize()) {
        // Capa inferior: solo aporta el recorrido de scroll (invisible)
        Column(Modifier.fillMaxSize().verticalScroll(scrollState)) {
            Spacer(Modifier.fillMaxWidth().height(this@BoxWithConstraints.maxHeight * length))
        }
        // Capa superior: escenario fijo. Sin gestos propios, así el arrastre y la
        // rueda llegan a la capa de scroll (el botón de acción sí captura su toque).
        ApertureRevealStage(
            progress = { scrollState.fraction() },
            colors = colors,
            media = media, lead = lead, trail = trail,
            caption = caption, action = action, hint = hint,
        )
    }
}

/** 0..1 según el recorrido; 1 si no hay recorrido (como `total <= 0` en la versión web). */
private fun ScrollState.fraction(): Float = when {
    maxValue == Int.MAX_VALUE -> 0f // aún sin medir
    maxValue <= 0 -> 1f
    else -> clamp01(value.toFloat() / maxValue)
}


// ---------------------------------------------------------------------------
// Mock: paleta Abellis oscura aplicada a los tokens del bloque
// ---------------------------------------------------------------------------

private val AbellisApertureColors = ApertureColors(
    ground = Color(0xFF07131F), // --bg (oscuro)
    ink = Color(0xFFE6EDF6), // --ink (oscuro)
    opening = Color(0xFF12283E), // --surface-3 (oscuro)
)

/** Stand-in de la imagen/video: degradado azul de marca → oro. En producción: AsyncImage Crop. */
@Composable
private fun DemoMedia() {
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF004C8B), Color(0xFF8FB4DA), Color(0xFFE9A50B)),
                ),
            ),
    )
}

@Composable
private fun ApertureDemoStage(progress: Float, darkTheme: Boolean = true) {
    AbellisTheme(darkTheme = darkTheme) {
        ApertureRevealStage(
            progress = { progress },
            colors = AbellisApertureColors,
            media = { DemoMedia() },
            lead = { Text("Abre") },
            trail = { Text("el piso") },
            caption = {
                Text("Recepción, putaway, picking y expedición en un solo flujo.")
            },
            action = {
                ApertureActionButton(
                    text = "Ver el producto",
                    onClick = {},
                    colors = AbellisApertureColors,
                )
            },
            hint = { Text("Desplázate".uppercase()) }, // el uppercase lo aplica quien llama
        )
    }
}

// ---------------------------------------------------------------------------
// Previews estáticas: un fotograma por valor de progreso
// ---------------------------------------------------------------------------

@Preview(name = "Compact · p=0", widthDp = 400, heightDp = 800, showBackground = true)
@Composable
private fun ApertureStart() = ApertureDemoStage(progress = 0f)

@Preview(name = "Compact · p=0.5", widthDp = 400, heightDp = 800, showBackground = true)
@Composable
private fun ApertureMid() = ApertureDemoStage(progress = 0.5f)

@Preview(name = "Compact · p=1", widthDp = 400, heightDp = 800, showBackground = true)
@Composable
private fun ApertureEnd() = ApertureDemoStage(progress = 1f)

@Preview(name = "Expanded · p=0.6", widthDp = 1000, heightDp = 640, showBackground = true)
@Composable
private fun ApertureExpanded() = ApertureDemoStage(progress = 0.6f)

// ---------------------------------------------------------------------------
// Preview interactiva: contenedor con scroll propio (usa el modo interactivo del IDE
// o ejecútala en un emulador y desliza).
// ---------------------------------------------------------------------------

@Preview(name = "Interactivo · scroll", widthDp = 400, heightDp = 800, showBackground = true)
@Composable
private fun ApertureScrollable() {
    AbellisTheme(darkTheme = true) {
        ApertureReveal(
            colors = AbellisApertureColors,
            media = { DemoMedia() },
            lead = { Text("Abre") },
            trail = { Text("el piso") },
            caption = { Text("Recepción, putaway, picking y expedición en un solo flujo.") },
            action = {
                ApertureActionButton("Ver el producto", onClick = {}, colors = AbellisApertureColors)
            },
            hint = { Text("Desplázate".uppercase()) },
        )
    }
}
