package com.tecnotactil.smartwms.infrastructure.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.input.key.Key
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tecnotactil.smartwms.infrastructure.theme.AbellisTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay

// ---------------------------------------------------------------------------
// Tema y paleta (variables --pc-* del CSS; solo estas tres están en el material recibido)
// ---------------------------------------------------------------------------

enum class DeskTheme { Light, Dark }

@Immutable
data class DeskPalette(
    val ink: Color, // --pc-ink
    val glassOff: Color, // --pc-glass-off (pantalla apagada)
    val ledOff: Color, // --pc-led-off
)

val DeskPaletteLight = DeskPalette(
    ink = Color(0xFF1D1F27),
    glassOff = Color(0xFFC5C8D2),
    ledOff = Color(0xFF5A5D6A),
)

val DeskPaletteDark = DeskPalette(
    ink = Color(0xFFE8E9EF),
    glassOff = Color(0xFF3A3D4A),
    ledOff = Color(0xFF2A2D38),
)

// ---------------------------------------------------------------------------
// Contrato del motor (misma API que `DeskEngine` en TypeScript)
// ---------------------------------------------------------------------------

interface DeskEngine {
    fun replayIntro()
    fun setMuted(muted: Boolean)
    fun destroy()
}

/**
 * Entorno que recibe el motor al montarse. Sustituye a `{ stage, svg, status, muted }`:
 *  - `announce`  -> el `<span role="status" aria-live="polite">`
 *  - `onKeyEvent` -> el motor lo asigna; el escenario le reenvía el teclado mientras tiene foco
 *  - `palette` / `muted` -> siempre vigentes (se actualizan si cambian tema o sonido)
 */
@Stable
class DeskMountScope internal constructor(
    private val paletteProvider: () -> DeskPalette,
    private val mutedProvider: () -> Boolean,
    private val announcer: (String) -> Unit,
) {
    val palette: DeskPalette get() = paletteProvider()
    val muted: Boolean get() = mutedProvider()

    fun announce(message: String) = announcer(message)

    /** Devuelve true si el motor consumió la tecla. */
    var onKeyEvent: ((KeyEvent) -> Boolean)? = null
}

private enum class DeskLoad { Loading, Ready, Failed }

// ---------------------------------------------------------------------------
// DeskComputer — carcasa del componente
// ---------------------------------------------------------------------------

/**
 * PC isométrico de los 90 con el que se puede interactuar.
 *
 * Esta pieza porta la parte de Svelte que recibí (props, estados loading/ready/failed,
 * ciclo de vida, foco, accesibilidad y tema). El dibujo y la lógica interactiva
 * (teclas, ratón, CD, CRT, audio) viven detrás de [mountEngine] y [art].
 *
 * @param mountEngine equivale a `fetch(src)` + `mountDeskComputer(...)`: se ejecuta al
 *        entrar en composición, se cancela al salir (como `AbortController`) y, si lanza
 *        una excepción, se muestra [errorMessage].
 * @param art el dibujo; recibe la paleta vigente. Solo se compone cuando el motor está listo.
 * @param stageDescription etiqueta de accesibilidad del escenario (el `aria-label` original).
 * @param fill true = ocupa todo el espacio del padre; false = ancho máximo 720 dp centrado
 *        (suposición: el CSS completo no incluía las reglas de `data-fill`).
 */
@Composable
fun DeskComputer(
    mountEngine: suspend (DeskMountScope) -> DeskEngine,
    stageDescription: String,
    errorMessage: String,
    modifier: Modifier = Modifier,
    theme: DeskTheme = DeskTheme.Light,
    sound: Boolean = true,
    fill: Boolean = false,
    hint: String? = null,
    art: @Composable (DeskPalette) -> Unit,
) {
    val palette = if (theme == DeskTheme.Dark) DeskPaletteDark else DeskPaletteLight
    val currentPalette by rememberUpdatedState(palette)
    val currentSound by rememberUpdatedState(sound)

    var load by remember { mutableStateOf(DeskLoad.Loading) }
    var engine by remember { mutableStateOf<DeskEngine?>(null) }
    var mountScope by remember { mutableStateOf<DeskMountScope?>(null) }
    var status by remember { mutableStateOf("") }
    var focused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    // onMount: monta el motor; al salir (cancelación) lo destruye, como el cleanup de Svelte
    LaunchedEffect(mountEngine) {
        load = DeskLoad.Loading
        val scope = DeskMountScope(
            paletteProvider = { currentPalette },
            mutedProvider = { !currentSound },
            announcer = { status = it },
        )
        try {
            val mounted = mountEngine(scope)
            engine = mounted
            mountScope = scope
            load = DeskLoad.Ready
            try {
                awaitCancellation()
            } finally {
                mounted.destroy()
                engine = null
                mountScope = null
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Throwable) {
            load = DeskLoad.Failed
        }
    }

    // $effect(sound): engine?.setMuted(!sound)
    LaunchedEffect(engine, sound) { engine?.setMuted(!sound) }

    // $effect(theme): repetir la intro, salvo en la primera ejecución
    val firstTheme = remember { booleanArrayOf(true) }
    LaunchedEffect(theme) {
        if (firstTheme[0]) firstTheme[0] = false else engine?.replayIntro()
    }

    val frame = if (fill) Modifier.fillMaxSize() else Modifier.fillMaxWidth().widthIn(max = 720.dp)

    Column(
        modifier = modifier.then(frame),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Escenario: tabindex="0" + role="group" + aria-label
        Box(
            modifier = (if (fill) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .onFocusChanged { focused = it.isFocused }
                .focusRequester(focusRequester)
                .onKeyEvent { event -> mountScope?.onKeyEvent?.invoke(event) ?: false }
                .focusable()
                // Pulsar en el escenario le da el foco, sin consumir el gesto (el CD sigue recibiéndolo)
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.type == PointerEventType.Press) focusRequester.requestFocus()
                        }
                    }
                }
                .semantics { contentDescription = stageDescription }
                .then(
                    if (focused) {
                        Modifier.border(2.dp, palette.ink.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    } else {
                        Modifier
                    },
                ),
        ) {
            if (load == DeskLoad.Ready) art(palette)

            // <span role="status" aria-live="polite" class="pdesk__sr">: invisible, solo lectores de pantalla
            Text(
                text = status,
                color = Color.Transparent,
                fontSize = 1.sp,
                modifier = Modifier
                    .size(1.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }

        if (hint != null) {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = Color(0xFF6B7280), // .pdesk__hint
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            )
        }

        if (load == DeskLoad.Failed) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}


// ---------------------------------------------------------------------------
// MOCK: no es el motor real. Solo demuestra que la carcasa reenvía el teclado,
// anuncia estados, aplica el tema y gestiona los estados loading/ready/failed.
// ---------------------------------------------------------------------------

private class FakeDeskState {
    var typed by mutableStateOf("")
    var muted by mutableStateOf(false)
    var introCount by mutableStateOf(0)
}

private class FakeDeskEngine(
    private val state: FakeDeskState,
    scope: DeskMountScope,
) : DeskEngine {
    init {
        state.muted = scope.muted
        scope.onKeyEvent = { event ->
            if (event.type == KeyEventType.KeyDown) {
                when (event.key) {
                    Key.Backspace -> state.typed = state.typed.dropLast(1)
                    Key.Escape -> state.typed = ""
                    Key.Enter -> scope.announce("Buscando: ${state.typed}")
                    else -> {
                        val cp = event.utf16CodePoint
                        if (cp >= 32) state.typed += cp.toChar()
                    }
                }
                true
            } else {
                false
            }
        }
    }

    override fun replayIntro() { state.introCount++ }
    override fun setMuted(muted: Boolean) { state.muted = muted }
    override fun destroy() = Unit
}

/** Dibujo de relleno: un monitor simple con el texto escrito en la "pantalla". */
@Composable
private fun PlaceholderArt(state: FakeDeskState, palette: DeskPalette) {
    Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(4f / 3f)) {
            val w = size.width
            val h = size.height
            drawRoundRect(
                color = palette.ink,
                topLeft = Offset(w * 0.12f, h * 0.10f),
                size = Size(w * 0.76f, h * 0.66f),
                cornerRadius = CornerRadius(w * 0.03f),
            )
            drawRoundRect(
                color = palette.glassOff,
                topLeft = Offset(w * 0.17f, h * 0.15f),
                size = Size(w * 0.66f, h * 0.54f),
                cornerRadius = CornerRadius(w * 0.015f),
            )
            drawCircle(palette.ledOff, radius = w * 0.012f, center = Offset(w * 0.80f, h * 0.73f))
            drawRoundRect(
                color = palette.ink,
                topLeft = Offset(w * 0.36f, h * 0.80f),
                size = Size(w * 0.28f, h * 0.06f),
                cornerRadius = CornerRadius(w * 0.01f),
            )
        }
        Text(
            text = state.typed.ifEmpty { "escribe aquí…" } + "▌",
            color = palette.ink,
            fontSize = 16.sp,
            modifier = Modifier.padding(bottom = 40.dp),
        )
    }
}

@Composable
private fun DeskComputerMock(
    theme: DeskTheme,
    delayMillis: Long = 0,
    fail: Boolean = false,
) {
    val state = remember { FakeDeskState() }
    AbellisTheme(darkTheme = theme == DeskTheme.Dark) {
        Box(Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp)) {
            DeskComputer(
                theme = theme,
                hint = "Escribe con el teclado · Enter busca · Esc limpia",
                stageDescription = "Computadora de escritorio. Escribe para buscar en su pantalla; " +
                        "Enter busca; Escape o el botón de encendido del monitor cambia la pantalla.",
                errorMessage = "No se pudo cargar el dibujo.",
                mountEngine = { scope ->
                    delay(delayMillis)
                    if (fail) error("mock: dibujo no disponible")
                    FakeDeskEngine(state, scope)
                },
                art = { palette -> PlaceholderArt(state, palette) },
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Previews. El motor se monta con un LaunchedEffect: si el IDE no muestra el dibujo
// en modo estático, usa el modo interactivo (allí también puedes teclear).
// ---------------------------------------------------------------------------

@Preview(name = "Claro · listo", widthDp = 520, heightDp = 460, showBackground = true)
@Composable
private fun DeskComputerLightPreview() = DeskComputerMock(DeskTheme.Light)

@Preview(name = "Oscuro · listo", widthDp = 520, heightDp = 460, showBackground = true)
@Composable
private fun DeskComputerDarkPreview() = DeskComputerMock(DeskTheme.Dark)

@Preview(name = "Error de carga", widthDp = 520, heightDp = 160, showBackground = true)
@Composable
private fun DeskComputerFailedPreview() = DeskComputerMock(DeskTheme.Light, fail = true)

@Preview(name = "Interactivo · carga lenta", widthDp = 520, heightDp = 460, showBackground = true)
@Composable
private fun DeskComputerSlowPreview() = DeskComputerMock(DeskTheme.Light, delayMillis = 1500)
