package com.tecnotactil.smartwms.infrastructure.components


import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.tecnotactil.smartwms.infrastructure.theme.AbellisTheme
import kotlin.math.abs
import kotlin.math.max
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------
// Tipos públicos (equivalen a FadeContentEffect / FadeContentStaggerFrom / trigger)
// ---------------------------------------------------------------------------

enum class FadeContentEffect { Fade, Focus, Develop, Dissolve, Mist, Pixel }

enum class FadeContentStaggerFrom { Start, End, Center, Edges, Random }

enum class FadeContentTrigger { Scroll, Mount }

/** Misma curva por defecto que el Svelte: cubic-bezier(0.23, 1, 0.32, 1). */
val DefaultFadeEase: Easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

// ---------------------------------------------------------------------------
// Aspecto de cada efecto: valores "desde" (el "hasta" es siempre el aspecto neutro)
// ---------------------------------------------------------------------------

private class Look(
    val blur: Float, // dp
    val saturation: Float,
    val contrast: Float,
    val brightness: Float,
    val scale: Float,
)

/** Equivale a fromFilter() + fromTransform(): grayscale(1) == saturación 0. */
private fun fromLook(effect: FadeContentEffect, amount: Float): Look = when (effect) {
    FadeContentEffect.Fade -> Look(amount, 1f, 1f, 1f, 1f)
    FadeContentEffect.Focus -> Look(12f + amount, 1f, 1f, 1f, 0.97f)
    FadeContentEffect.Develop -> Look(max(amount, 2f), 0f, 0.55f, 1.3f, 1f)
    FadeContentEffect.Dissolve -> Look(6f + amount, 1f, 1.15f, 1f, 1f)
    FadeContentEffect.Mist -> Look(14f + amount, 0.4f, 1f, 1f, 1f)
    FadeContentEffect.Pixel -> Look(4f + amount, 1f, 1.2f, 1f, 1.02f)
}

/**
 * Saturación -> contraste -> brillo combinados en una sola matriz
 * (mismo orden que la lista de filtros CSS). null = identidad.
 */
private fun colorMatrixFor(saturation: Float, contrast: Float, brightness: Float): ColorMatrix? {
    if (saturation == 1f && contrast == 1f && brightness == 1f) return null
    val s = saturation
    val k = contrast * brightness
    val o = 0.5f * (1f - contrast) * brightness * 255f
    return ColorMatrix(
        floatArrayOf(
            k * (0.213f + 0.787f * s), k * (0.715f - 0.715f * s), k * (0.072f - 0.072f * s), 0f, o,
            k * (0.213f - 0.213f * s), k * (0.715f + 0.285f * s), k * (0.072f - 0.072f * s), 0f, o,
            k * (0.213f - 0.213f * s), k * (0.715f - 0.715f * s), k * (0.072f + 0.928f * s), 0f, o,
            0f, 0f, 0f, 1f, 0f,
        ),
    )
}

@Immutable
internal data class FadeSpec(
    val effect: FadeContentEffect,
    val blurDp: Float,
    val startOpacity: Float,
    val staggerMillis: Int,
)

/** Capa gráfica que aplica el efecto según el progreso (ya suavizado por la curva). */
private fun Modifier.fadeLayer(
    spec: () -> FadeSpec,
    active: () -> Boolean,
    revealed: () -> Boolean,
    progress: () -> Float,
): Modifier = graphicsLayer {
    if (!active()) return@graphicsLayer
    if (!revealed()) { // visibility: hidden hasta que arranca la reproducción
        alpha = 0f
        return@graphicsLayer
    }
    val s = spec()
    val p = progress().coerceIn(0f, 1f)
    val from = fromLook(s.effect, s.blurDp)

    alpha = lerp(s.startOpacity, 1f, p)
    val scale = lerp(from.scale, 1f, p)
    scaleX = scale
    scaleY = scale

    // Sin efecto en Android < 12 (RenderEffect no disponible): queda el fundido y la escala
    val blurPx = lerp(from.blur, 0f, p) * density
    if (blurPx > 0.5f) renderEffect = BlurEffect(blurPx, blurPx, TileMode.Decal)

    colorMatrixFor(
        lerp(from.saturation, 1f, p),
        lerp(from.contrast, 1f, p),
        lerp(from.brightness, 1f, p),
    )?.let { colorFilter = ColorFilter.colorMatrix(it) }
}

private fun staggerOrder(n: Int, from: FadeContentStaggerFrom): List<Int> {
    val indices = (0 until n).toList()
    val mid = (n - 1) / 2f
    return when (from) {
        FadeContentStaggerFrom.Start -> indices
        FadeContentStaggerFrom.End -> indices.reversed()
        FadeContentStaggerFrom.Center -> indices.sortedBy { abs(it - mid) }
        FadeContentStaggerFrom.Edges -> indices.sortedByDescending { abs(it - mid) }
        FadeContentStaggerFrom.Random -> indices.shuffled()
    }
}

// ---------------------------------------------------------------------------
// Scope para el stagger: en la web se animaban los hijos del DOM; en Compose cada
// hijo se declara con `Item { … }` (equivale a `node.children`).
// ---------------------------------------------------------------------------

@Stable
internal class FadeItemState {
    val progress = Animatable(0f)
}

@Stable
class FadeContentScope internal constructor(
    private val specProvider: () -> FadeSpec,
    private val revealed: () -> Boolean,
) {
    internal val items = mutableStateListOf<FadeItemState>()

    /** true si hay `stagger > 0` y al menos un `Item`: entonces animan los ítems, no el contenedor. */
    internal val staggering: Boolean
        get() = specProvider().staggerMillis > 0 && items.isNotEmpty()

    /** Un hijo animado individualmente cuando `staggerMillis > 0`. Sin stagger es un contenedor normal. */
    @Composable
    fun Item(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
        val state = remember { FadeItemState() }
        DisposableEffect(state) {
            items.add(state)
            onDispose { items.remove(state) }
        }
        Box(
            modifier = modifier.fadeLayer(
                spec = specProvider,
                active = { staggering },
                revealed = revealed,
                progress = { state.progress.value },
            ),
        ) { content() }
    }
}

// ---------------------------------------------------------------------------
// FadeContent
// ---------------------------------------------------------------------------

/**
 * Revela su contenido con fundido y filtros (fade, focus, develop, dissolve, mist, pixel).
 *
 * Unidades: todo en milisegundos y dp (el Svelte aceptaba segundos o ms según el valor).
 * `blur = true` del original equivale a `blur = 10.dp`.
 *
 * @param trigger Scroll = arranca cuando el componente es visible al menos [threshold];
 *        Mount = arranca al componerse.
 * @param once si es false, al salir de pantalla se reinicia y vuelve a reproducirse al entrar.
 * @param staggerMillis > 0 anima por separado los hijos declarados con `Item { }`.
 * @param reducedMotion true = muestra el contenido ya revelado, sin animación.
 */
@Composable
fun FadeContent(
    modifier: Modifier = Modifier,
    effect: FadeContentEffect = FadeContentEffect.Fade,
    blur: Dp = 0.dp,
    durationMillis: Int = 1000,
    ease: Easing = DefaultFadeEase,
    delayMillis: Int = 0,
    threshold: Float = 0.1f,
    initialOpacity: Float = 0f,
    staggerMillis: Int = 0,
    staggerFrom: FadeContentStaggerFrom = FadeContentStaggerFrom.Start,
    trigger: FadeContentTrigger = FadeContentTrigger.Scroll,
    once: Boolean = true,
    disappearAfterMillis: Int = 0,
    disappearDurationMillis: Int = 500,
    reducedMotion: Boolean = false,
    onStart: () -> Unit = {},
    onComplete: () -> Unit = {},
    onDisappearanceComplete: () -> Unit = {},
    content: @Composable FadeContentScope.() -> Unit,
) {
    val spec = FadeSpec(
        effect = effect,
        blurDp = blur.value.coerceAtLeast(0f),
        startOpacity = initialOpacity.coerceIn(0f, 1f),
        staggerMillis = staggerMillis,
    )
    val specState = rememberUpdatedState(spec)
    val easeState = rememberUpdatedState(ease)
    val onStartState = rememberUpdatedState(onStart)
    val onCompleteState = rememberUpdatedState(onComplete)
    val onDisappearState = rememberUpdatedState(onDisappearanceComplete)

    var played by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    val containerProgress = remember { Animatable(0f) }
    val scope = remember {
        FadeContentScope(specProvider = { specState.value }, revealed = { played })
    }

    LaunchedEffect(
        effect, blur, durationMillis, delayMillis, threshold, staggerMillis, staggerFrom,
        trigger, once, initialOpacity, disappearAfterMillis, disappearDurationMillis, reducedMotion,
    ) {
        suspend fun resetAll() {
            played = false
            containerProgress.snapTo(0f)
            scope.items.toList().forEach { it.progress.snapTo(0f) }
        }

        suspend fun play() {
            onStartState.value()
            val staggered = staggerMillis > 0 && scope.items.isNotEmpty()
            val targets = if (staggered) scope.items.toList().map { it.progress } else listOf(containerProgress)
            val order = staggerOrder(targets.size, staggerFrom)
            val easing = easeState.value

            coroutineScope {
                order.forEachIndexed { rank, index ->
                    launch {
                        targets[index].animateTo(
                            1f,
                            tween(
                                durationMillis = durationMillis.coerceAtLeast(10),
                                delayMillis = delayMillis + rank * staggerMillis,
                                easing = easing,
                            ),
                        )
                    }
                }
            }
            onCompleteState.value()

            if (disappearAfterMillis > 0) {
                delay(disappearAfterMillis.toLong())
                coroutineScope {
                    targets.forEach { target ->
                        launch {
                            target.animateTo(
                                0f,
                                tween(disappearDurationMillis.coerceAtLeast(10), easing = easing),
                            )
                        }
                    }
                }
                onDisappearState.value()
            }
        }

        resetAll()

        if (reducedMotion) {
            onStartState.value()
            played = true
            containerProgress.snapTo(1f)
            scope.items.toList().forEach { it.progress.snapTo(1f) }
            onCompleteState.value()
            return@LaunchedEffect
        }

        when (trigger) {
            FadeContentTrigger.Mount -> {
                withFrameNanos { } // equivale a requestAnimationFrame: deja registrarse a los Item
                played = true
                play()
            }
            FadeContentTrigger.Scroll ->
                if (once) {
                    snapshotFlow { visible }.first { it }
                    played = true
                    play() // sigue aunque el usuario se aleje, como al desconectar el IntersectionObserver
                } else {
                    snapshotFlow { visible }.collectLatest { isVisible ->
                        if (isVisible) {
                            played = true
                            play()
                        } else {
                            resetAll() // cancela la reproducción en curso y vuelve a ocultar
                        }
                    }
                }
        }
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                // Fracción visible = área recortada por los ancestros / área total (≈ IntersectionObserver)
                val area = coords.size.width.toFloat() * coords.size.height
                visible = if (area <= 0f) {
                    false
                } else {
                    val bounds = coords.boundsInWindow()
                    val ratio = (bounds.width * bounds.height) / area
                    if (threshold <= 0f) ratio > 0f else ratio >= threshold
                }
            }
            .fadeLayer(
                spec = { specState.value },
                active = { !scope.staggering },
                revealed = { played },
                progress = { containerProgress.value },
            ),
    ) { scope.content() }
}


// ---------------------------------------------------------------------------
// Mock: tarjeta de colores con degradado azul → oro, para que los filtros
// (desaturación, contraste, desenfoque) se aprecien bien.
// ---------------------------------------------------------------------------

@Composable
private fun DemoCard(label: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF004C8B), Color(0xFF8FB4DA), Color(0xFFE9A50B))))
            .padding(16.dp),
        contentAlignment = Alignment.BottomStart,
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium, color = Color.White)
    }
}

private val AllEffects = FadeContentEffect.entries

// ---------------------------------------------------------------------------
// 1 · Estado final de los seis efectos (reducedMotion = true → captura estática)
// ---------------------------------------------------------------------------

@Preview(name = "Seis efectos · estado final", widthDp = 400, heightDp = 640, showBackground = true)
@Composable
private fun FadeEffectsFinalPreview() {
    AbellisTheme(darkTheme = false) {
        Column(
            Modifier
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AllEffects.forEach { effect ->
                FadeContent(effect = effect, reducedMotion = true) {
                    DemoCard(effect.name, Modifier.fillMaxWidth().height(80.dp))
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 2 · Interactiva: los seis efectos al montar, con botón para repetir
// ---------------------------------------------------------------------------

@Preview(name = "Interactivo · efectos al montar", widthDp = 400, heightDp = 700, showBackground = true)
@Composable
private fun FadeEffectsAnimatedPreview() {
    AbellisTheme(darkTheme = false) {
        var replay by remember { mutableIntStateOf(0) }
        Column(
            Modifier
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(onClick = { replay++ }) { Text("Repetir") }

            key(replay) { // al cambiar la clave, todo se recompone desde cero y vuelve a animar
                AllEffects.forEachIndexed { i, effect ->
                    FadeContent(
                        effect = effect,
                        trigger = FadeContentTrigger.Mount,
                        blur = 4.dp,
                        durationMillis = 1200,
                        delayMillis = i * 150, // escalonado manual para comparar
                    ) {
                        DemoCard(effect.name, Modifier.fillMaxWidth().height(80.dp))
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 3 · Stagger desde el centro: cada Item se anima por separado
// ---------------------------------------------------------------------------

@Preview(name = "Interactivo · stagger desde el centro", widthDp = 400, heightDp = 200, showBackground = true)
@Composable
private fun FadeStaggerPreview() {
    AbellisTheme(darkTheme = false) {
        var replay by remember { mutableIntStateOf(0) }
        Column(
            Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(onClick = { replay++ }) { Text("Repetir") }

            key(replay) {
                FadeContent(
                    effect = FadeContentEffect.Focus,
                    trigger = FadeContentTrigger.Mount,
                    staggerMillis = 150,
                    staggerFrom = FadeContentStaggerFrom.Center,
                    durationMillis = 800,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(5) { i ->
                            Item { DemoCard("${i + 1}", Modifier.size(56.dp)) }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 4 · Trigger por scroll con once = false: se reinicia al salir y repite al volver
// ---------------------------------------------------------------------------

@Preview(name = "Interactivo · scroll (repite)", widthDp = 400, heightDp = 480, showBackground = true)
@Composable
private fun FadeScrollPreview() {
    AbellisTheme(darkTheme = false) {
        Column(
            Modifier
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Desplázate hacia abajo ↓", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Box(Modifier.height(480.dp)) // espacio para forzar el scroll

            FadeContent(
                effect = FadeContentEffect.Develop,
                trigger = FadeContentTrigger.Scroll,
                once = false,
                threshold = 0.3f,
                durationMillis = 1200,
            ) {
                DemoCard("Develop · al entrar en pantalla", Modifier.fillMaxWidth().height(160.dp))
            }

            Box(Modifier.height(480.dp))
        }
    }
}

