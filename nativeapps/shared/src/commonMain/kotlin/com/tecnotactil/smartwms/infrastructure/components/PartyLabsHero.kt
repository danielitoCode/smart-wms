package com.tecnotactil.smartwms.infrastructure.components


import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.tecnotactil.smartwms.infrastructure.theme.AbellisTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

// ---------------------------------------------------------------------------
// Modelos públicos
// ---------------------------------------------------------------------------

@Immutable
data class PartyPhoto(val url: String, val portrait: Boolean)

@Immutable
data class PartyLabsHeroTexts(
    val brand: String,
    val brandDescription: String, // aria-label del logo
    val searchLabel: String,
    val searchTry: String, // "Try"
    val ideas: List<String>,
    val navHome: String,
    val navPartner: String,
    val cart: String,
    val logout: String,
    val openMenu: String,
    val closeMenu: String,
    val badge: String,
    val title: String,
    val browse: String,
    val contact: String,
)

@Immutable
data class PartyLabsHeroActions(
    val onBrand: () -> Unit = {},
    val onHome: () -> Unit = {},
    val onPartner: () -> Unit = {},
    val onCart: () -> Unit = {},
    val onLogout: () -> Unit = {},
    val onBadge: () -> Unit = {},
    val onBrowse: () -> Unit = {},
    val onContact: () -> Unit = {},
    val onSearch: (String) -> Unit = {},
)

// ---------------------------------------------------------------------------
// Paleta propia del hero (color-scheme: light; no sigue el tema)
// ---------------------------------------------------------------------------

private object P {
    val Paper = Color(0xFFF7F5F1)
    val PaperGlow = Color(0xFFFBFAF8)
    val Ink = Color(0xFF111110)
    val Ink2 = Color(0xFF3B3A37)
    val Muted = Color(0xFF8A8780)
    val Line = Color(0xFF111110).copy(alpha = 0.08f)
    val Glass = Color.White.copy(alpha = 0.62f)
    val Ring = Color(0xFF6F6AF8)
}

private val HeroEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

// ---------------------------------------------------------------------------
// Layouts del campo de fotos (porcentajes del hero)
// ---------------------------------------------------------------------------

private enum class HeroLayout { Desktop, Tablet, Mobile }

private class Spot(val x: Float, val y: Float, val d: Float, val r: Float, val portrait: Boolean)

private fun s(x: Int, y: Int, d: Float, r: Int, portrait: Boolean = false) =
    Spot(x.toFloat(), y.toFloat(), d, r.toFloat(), portrait)

private class LayoutSpec(val u: Float, val max: Float, val cards: List<Spot>)

private val Layouts: Map<HeroLayout, LayoutSpec> = mapOf(
    HeroLayout.Desktop to LayoutSpec(
        0.092f, 150f,
        listOf(
            s(15, 6, 0.5f, -12), s(8, 26, 1f, 8), s(25, 20, 0.8f, 15), s(42, 22, 0.28f, -10, true), s(59, 6, 0.32f, 10),
            s(70, 18, 0.6f, -14), s(83, 27, 0.85f, -10), s(98, 27, 1f, -12), s(94, 4, 0.5f, 10), s(19, 42, 0.3f, 6),
            s(5, 50, 0.9f, 4), s(20, 66, 0.42f, 8), s(7, 74, 0.75f, -15), s(39, 82, 0.3f, -18, true), s(27, 88, 0.55f, 10),
            s(12, 96, 0.3f, -12), s(53, 92, 0.36f, 0, true), s(64, 82, 0.5f, 15), s(81, 82, 0.72f, -10), s(87, 59, 0.85f, 8),
            s(88, 36, 0.68f, -6), s(99, 51, 0.9f, 12, true), s(97, 75, 0.8f, 10), s(74, 66, 0.26f, -12), s(76, 40, 0.26f, 8),
            s(91, 95, 0.42f, -10), s(68, 98, 0.3f, 8, true),
        ),
    ),
    HeroLayout.Tablet to LayoutSpec(
        0.15f, 140f,
        listOf(
            s(10, 15, 0.9f, -10), s(30, 12, 0.38f, 8, true), s(52, 19, 0.58f, -6), s(74, 13, 0.85f, 12), s(94, 25, 0.7f, -8),
            s(20, 29, 0.42f, 10), s(80, 32, 0.38f, -12, true), s(4, 45, 0.58f, 6), s(97, 50, 0.58f, -8), s(6, 63, 0.4f, -10, true),
            s(12, 79, 0.85f, 10), s(33, 73, 0.33f, -8), s(51, 87, 0.58f, 6, true), s(70, 76, 0.4f, 12), s(88, 83, 0.9f, -10),
            s(28, 94, 0.5f, -6), s(78, 96, 0.44f, 8), s(96, 67, 0.33f, 10),
        ),
    ),
    HeroLayout.Mobile to LayoutSpec(
        0.27f, 130f,
        listOf(
            s(14, 15, 0.85f, -10), s(45, 12, 0.38f, 8, true), s(82, 15, 0.9f, 10), s(28, 27, 0.48f, 6), s(66, 28, 0.52f, -12),
            s(97, 31, 0.33f, 8), s(3, 31, 0.33f, -8, true), s(12, 77, 0.85f, 10), s(48, 79, 0.38f, -8, true), s(85, 76, 0.8f, -10),
            s(30, 91, 0.52f, 8), s(70, 93, 0.58f, 10), s(97, 89, 0.33f, -6),
        ),
    ),
)

private fun pickLayout(w: Float, h: Float): HeroLayout = when {
    w < 640f -> HeroLayout.Mobile
    w < 1024f || h > w * 1.05f -> HeroLayout.Tablet
    else -> HeroLayout.Desktop
}

private fun photo(id: String, portrait: Boolean, width: Int = 600) =
    PartyPhoto("https://images.unsplash.com/photo-$id?w=$width&q=80", portrait)

/** Mismas 30 fotos del original (demo de Unsplash). Sustitúyelas por las tuyas. */
val DefaultPartyPhotos: List<PartyPhoto> = listOf(
    photo("1514525253161-7a46d19cd819", false), photo("1492684223066-81342ee5ff30", true),
    photo("1470225620780-dba8ba36b745", false), photo("1516450360452-9312f5e86fc7", false),
    photo("1533174072545-7a4b6ad7a6c3", true), photo("1429962714451-bb934ecdc4ec", false),
    photo("1501281668745-f7f57925c3b4", true), photo("1511795409834-ef04bbd61622", false),
    photo("1464366400600-7168b8af9bc8", true), photo("1485872299829-c673f5194813", false),
    photo("1414235077428-338989a2e8c0", false), photo("1559339352-11d035aa65de", true),
    photo("1555244162-803834f70033", false), photo("1566417713940-ae1151d5e4ef", false),
    photo("1574391884720-bbc3740c59d1", true), photo("1519677100203-a0e668c92439", false),
    photo("1524368535928-5b5e00ddc76b", false), photo("1571266028247-e6736259ff6d", true),
    photo("1545128485-c400e7702790", false), photo("1566737236501-c4e505a7c2e8", false),
    photo("1506157786151-b8491531f063", true), photo("1478144592103-25e218a04891", false),
    photo("1517248135467-4c7edcad34c4", true), photo("1514933651103-005eec06c04b", false),
    photo("1575444758702-4a6b9222336e", true), photo("1525268323446-0505ab402c48", true),
    photo("1470337458703-46ad1756a187", false), photo("1555396273-367ea4eb4db5", false),
    photo("1519677100203-a0e668c92439", false, 500), photo("1429962714451-bb934ecdc4ec", false, 500),
)

private class CardView(val spot: Spot, val src: String, val index: Int, val order: Int)

/** Reparte fotos: las tarjetas más grandes eligen primero; retrato con retrato. */
private fun buildCards(layout: HeroLayout, photos: List<PartyPhoto>): List<CardView> {
    val spots = Layouts.getValue(layout).cards
    if (photos.isEmpty()) return emptyList()
    val used = mutableSetOf<Int>()
    val srcByIndex = arrayOfNulls<String>(spots.size)

    spots.withIndex().sortedByDescending { it.value.d }.forEach { (i, spot) ->
        var pick = photos.indices.firstOrNull { it !in used && photos[it].portrait == spot.portrait } ?: -1
        if (pick < 0) pick = photos.indices.firstOrNull { it !in used } ?: -1
        if (pick < 0) pick = 0
        used += pick
        srcByIndex[i] = photos[pick].url
    }

    return spots.withIndex()
        .sortedBy { (_, sp) -> hypot(sp.x - 50f, (sp.y - 50f) * 1.3f) }
        .mapIndexed { order, (i, sp) -> CardView(sp, srcByIndex[i]!!, i, order) }
}

// ---------------------------------------------------------------------------
// Movimiento compartido: un solo reloj para la deriva de todas las fotos + parallax
// ---------------------------------------------------------------------------

@Stable
private class HeroMotion {
    var clock by mutableFloatStateOf(0f)
    var mx by mutableFloatStateOf(0f)
    var my by mutableFloatStateOf(0f)
    var tx by mutableFloatStateOf(0f)
    var ty by mutableFloatStateOf(0f)
}

private fun easeInOut(t: Float) = 0.5f - 0.5f * cos(PI.toFloat() * t)

// ---------------------------------------------------------------------------
// PartyLabsHero
// ---------------------------------------------------------------------------

/**
 * Hero a pantalla completa: campo 3D de fotos con parallax y deriva, nav de cristal,
 * titular animado y CTAs. Se adapta al TAMAÑO DEL CONTENEDOR (compatible con paneles Nav3):
 *  - layout de fotos: mobile (< 640), tablet (< 1024 o muy alto) o desktop;
 *  - nav compacto con hoja desplegable por debajo de 768 dp.
 *
 * El "vidrio esmerilado" es un blanco translúcido; para desenfocar lo de atrás de verdad
 * puedes añadir una librería como Haze.
 *
 * @param reducedMotion true = sin entradas, deriva ni parallax (estado final estático).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PartyLabsHero(
    texts: PartyLabsHeroTexts,
    modifier: Modifier = Modifier,
    photos: List<PartyPhoto> = DefaultPartyPhotos,
    actions: PartyLabsHeroActions = PartyLabsHeroActions(),
    reducedMotion: Boolean = false,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val w = maxWidth.value
        val h = maxHeight.value
        val layout = pickLayout(w, h)
        val spec = Layouts.getValue(layout)
        val unit = min(w * spec.u, spec.max) * (h / 860f).coerceIn(0.72f, 1.1f)

        val compactNav = w < 768f
        val showKbd = w >= 1024f
        val searchWidth = if (w >= 1024f) (w * 0.30f).coerceIn(240f, 420f) else (w * 0.30f).coerceIn(200f, 300f)
        val navHeight = (h * 0.07f).coerceIn(56f, 68f).dp
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val gutter = (w * 0.03f).coerceIn(16f, 32f).dp

        val motion = remember { HeroMotion() }
        var idea by remember { mutableIntStateOf(0) }
        var sheet by remember { mutableStateOf(false) }
        var searchValue by remember { mutableStateOf("") }
        var desktopFocused by remember { mutableStateOf(false) }
        var sheetFocused by remember { mutableStateOf(false) }
        var focusSheetNext by remember { mutableStateOf(false) }
        val desktopSearchFocus = remember { FocusRequester() }
        val sheetSearchFocus = remember { FocusRequester() }

        var heroCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
        var sheetRect by remember { mutableStateOf<Rect?>(null) }
        var menuRect by remember { mutableStateOf<Rect?>(null) }
        val sheetOpen by rememberUpdatedState(sheet)

        // Reloj y parallax (lerp 0.06 por cuadro, independiente de la tasa de refresco)
        LaunchedEffect(reducedMotion) {
            if (reducedMotion) return@LaunchedEffect
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                last = now
                motion.clock += dt
                val k = 1f - (1f - 0.06f).pow(dt * 60f)
                motion.mx += (motion.tx - motion.mx) * k
                motion.my += (motion.ty - motion.my) * k
            }
        }

        // Ideas rotativas de la búsqueda (cada 2,8 s)
        LaunchedEffect(reducedMotion, texts.ideas.size) {
            if (reducedMotion || texts.ideas.isEmpty()) return@LaunchedEffect
            while (true) {
                delay(2800)
                idea = (idea + 1) % texts.ideas.size
            }
        }

        // Enfocar el campo de la hoja justo después de abrirla con "/"
        LaunchedEffect(sheet, focusSheetNext) {
            if (sheet && focusSheetNext) {
                withFrameNanos { }
                sheetSearchFocus.requestFocus()
                focusSheetNext = false
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { heroCoords = it }
                // Atajos: "/" enfoca la búsqueda (o abre la hoja en pantallas estrechas); Esc cierra la hoja
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.Slash -> {
                            if (desktopFocused || sheetFocused) {
                                false
                            } else {
                                if (!compactNav) {
                                    desktopSearchFocus.requestFocus()
                                } else {
                                    sheet = true
                                    focusSheetNext = true
                                }
                                true
                            }
                        }
                        Key.Escape -> { sheet = false; false }
                        else -> false
                    }
                }
                // Parallax con ratón + cierre de la hoja al pulsar fuera (sin consumir eventos)
                .pointerInput(reducedMotion) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull() ?: continue
                            if (change.type == PointerType.Mouse && !reducedMotion) {
                                when (event.type) {
                                    PointerEventType.Move, PointerEventType.Enter -> {
                                        motion.tx = change.position.x / size.width - 0.5f
                                        motion.ty = change.position.y / size.height - 0.5f
                                    }
                                    PointerEventType.Exit -> { motion.tx = 0f; motion.ty = 0f }
                                }
                            }
                            if (event.type == PointerEventType.Press && sheetOpen) {
                                val p = change.position
                                val inside = sheetRect?.contains(p) == true || menuRect?.contains(p) == true
                                if (!inside) sheet = false
                            }
                        }
                    }
                }
                .background(P.Paper)
                .drawBehind { drawHeroGlow() },
        ) {
            // 1) Campo de fotos
            PhotoField(
                layout = layout,
                photos = photos,
                unitDp = unit,
                motion = motion,
                reducedMotion = reducedMotion,
            )

            // 2) Velos superior e inferior que suavizan los bordes
            Spacer(
                Modifier.fillMaxSize().drawBehind {
                    drawRect(
                        Brush.verticalGradient(
                            0f to P.Paper.copy(alpha = 0.55f), 1f to P.Paper.copy(alpha = 0f),
                            endY = size.height * 0.14f,
                        ),
                        size = Size(size.width, size.height * 0.14f),
                    )
                    drawRect(
                        Brush.verticalGradient(
                            0f to P.Paper.copy(alpha = 0f), 1f to P.Paper.copy(alpha = 0.5f),
                            startY = size.height * 0.88f, endY = size.height,
                        ),
                        topLeft = Offset(0f, size.height * 0.88f),
                        size = Size(size.width, size.height * 0.12f),
                    )
                },
            )

            // 3) Contenido central: badge, titular y CTAs
            HeroContent(
                texts = texts,
                actions = actions,
                heightDp = h,
                widthDp = w,
                reducedMotion = reducedMotion,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = navHeight + statusTop,
                        bottom = navBottom,
                        start = gutter,
                        end = gutter,
                    ),
            )

            // 4) Hoja del menú (< 768 dp)
            AnimatedVisibility(
                visible = sheet && compactNav,
                modifier = Modifier
                    .padding(top = navHeight + statusTop, start = gutter, end = gutter)
                    .onGloballyPositioned { c ->
                        sheetRect = heroCoords?.takeIf { it.isAttached }?.localBoundingBoxOf(c, false)
                    },
                enter = fadeIn(tween(300, easing = HeroEase)) +
                        slideInVertically(tween(300, easing = HeroEase)) { -it / 8 } +
                        scaleIn(tween(300, easing = HeroEase), initialScale = 0.98f),
                exit = ExitTransition.None,
            ) {
                MenuSheet(
                    texts = texts,
                    actions = actions,
                    value = searchValue,
                    onValueChange = { searchValue = it },
                    idea = idea,
                    focusRequester = sheetSearchFocus,
                    onFocusChange = { sheetFocused = it },
                )
            }

            // 5) Barra de navegación (encima de todo)
            HeroNav(
                texts = texts,
                actions = actions,
                compact = compactNav,
                showKbd = showKbd,
                searchWidth = searchWidth.dp,
                navHeight = navHeight,
                statusTop = statusTop,
                gutter = gutter,
                searchValue = searchValue,
                onSearchChange = { searchValue = it },
                idea = idea,
                sheetOpen = sheet,
                onToggleSheet = { sheet = !sheet },
                desktopFocus = desktopSearchFocus,
                onDesktopFocusChange = { desktopFocused = it },
                onMenuPositioned = { c ->
                    menuRect = heroCoords?.takeIf { it.isAttached }?.localBoundingBoxOf(c, false)
                },
                reducedMotion = reducedMotion,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

/** radial-gradient(60% 50% at 50% 52%, #fbfaf8 0%, transparent 70%) */
private fun DrawScope.drawHeroGlow() {
    val cx = size.width * 0.5f
    val cy = size.height * 0.52f
    val rx = size.width * 0.6f
    val ry = size.height * 0.5f
    withTransform({ scale(1f, ry / rx, pivot = Offset(cx, cy)) }) {
        drawRect(
            Brush.radialGradient(
                0f to P.PaperGlow, 0.7f to P.PaperGlow.copy(alpha = 0f),
                center = Offset(cx, cy), radius = rx,
            ),
            topLeft = Offset(0f, cy - rx * 2),
            size = Size(size.width, rx * 4),
        )
    }
}

// ---------------------------------------------------------------------------
// Campo de fotos
// ---------------------------------------------------------------------------

@Composable
private fun PhotoField(
    layout: HeroLayout,
    photos: List<PartyPhoto>,
    unitDp: Float,
    motion: HeroMotion,
    reducedMotion: Boolean,
) {
    val cards = remember(layout, photos) { buildCards(layout, photos) }
    var buildCount by remember { mutableIntStateOf(0) }
    val firstBuild = remember(layout) { buildCount == 0 }
    LaunchedEffect(layout) { buildCount++ }

    BoxWithConstraints(Modifier.fillMaxSize().clearAndSetSemantics { }) {
        val density = LocalDensity.current
        val fieldW = with(density) { maxWidth.toPx() }
        val fieldH = with(density) { maxHeight.toPx() }

        cards.forEach { card ->
            androidx.compose.runtime.key(layout, card.index) {
                PhotoCard(
                    card = card,
                    unitDp = unitDp,
                    fieldW = fieldW,
                    fieldH = fieldH,
                    firstBuild = firstBuild,
                    motion = motion,
                    reducedMotion = reducedMotion,
                )
            }
        }
    }
}

@Composable
private fun PhotoCard(
    card: CardView,
    unitDp: Float,
    fieldW: Float,
    fieldH: Float,
    firstBuild: Boolean,
    motion: HeroMotion,
    reducedMotion: Boolean,
) {
    val sp = card.spot
    val d = sp.d
    val widthDp = unitDp * (0.55f + d * 0.65f) * (if (sp.portrait) 0.82f else 1f)
    val heightDp = if (sp.portrait) widthDp * 4f / 3f else widthDp * 3f / 4f
    val near = d > 0.65f

    // Variables CSS del original
    val baseOpacity = 0.28f + d * 0.72f
    val baseBlur = if (d < 0.6f) (0.6f - d) * 6f else 0f
    val saturation = 0.55f + d * 0.5f
    val driftSeconds = 7f + (card.index % 5) * 1.3f
    val driftOffset = card.index * 0.7f // animation-delay negativo
    val amp = 4f + d * 7f

    val corner = (widthDp * 0.09f).coerceIn(7f, 14f).dp
    val shape = RoundedCornerShape(corner)
    val satFilter = remember(saturation) {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(saturation) })
    }

    // Entrada: viene desde el centro, pequeña y desenfocada
    val entry = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            entry.snapTo(1f)
        } else {
            entry.animateTo(
                1f,
                tween(
                    durationMillis = if (firstBuild) 1400 else 800,
                    delayMillis = (if (firstBuild) 350 else 0) + card.order * 35,
                    easing = HeroEase,
                ),
            )
        }
    }

    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    val hoverScale by animateFloatAsState(
        targetValue = if (near && hovered) 1.08f else 1f,
        animationSpec = tween(500, easing = HeroEase),
        label = "photoHover",
    )

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (sp.x / 100f * fieldW - widthDp.dp.toPx() / 2f).roundToInt(),
                    (sp.y / 100f * fieldH - heightDp.dp.toPx() / 2f).roundToInt(),
                )
            }
            .size(widthDp.dp, heightDp.dp)
            .hoverable(hover)
            .graphicsLayer {
                val p = entry.value
                val fromTx = (50f - sp.x) * 0.6f * fieldW / 100f * 0.35f
                val fromTy = (50f - sp.y) * 0.6f * fieldH / 100f * 0.35f

                // Deriva: alternate infinite ease-in-out entre dos poses
                var driftX = 0f
                var driftY = 0f
                var driftRot = 0f
                if (!reducedMotion) {
                    val phase = ((motion.clock + driftOffset) / driftSeconds) % 2f
                    val e = easeInOut(if (phase <= 1f) phase else 2f - phase)
                    val ampPx = amp * density
                    driftX = lerp(0f, ampPx * 0.4f, e)
                    driftY = lerp(-ampPx, ampPx, e)
                    driftRot = lerp(-1.2f, 1.2f, e)
                }

                translationX = lerp(fromTx, 0f, p) + motion.mx * d * 42f * density + driftX
                translationY = lerp(fromTy, 0f, p) + motion.my * d * 30f * density + driftY
                rotationZ = sp.r + driftRot
                val scale = lerp(0.55f, 1f, p) * hoverScale
                scaleX = scale
                scaleY = scale
                alpha = baseOpacity * p

                val blurPx = (baseBlur + lerp(10f, 0f, p)) * density
                if (blurPx > 0.5f) renderEffect = BlurEffect(blurPx, blurPx, TileMode.Decal)
                colorFilter = satFilter
            }
            .then(
                if (near) {
                    Modifier.shadow(
                        elevation = (d * 22f).dp,
                        shape = shape,
                        ambientColor = Color(0xFF1C120A).copy(alpha = 0.18f + d * 0.3f),
                        spotColor = Color(0xFF1C120A).copy(alpha = 0.18f + d * 0.3f),
                    )
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .background(Color(0xFF2A211B)),
    ) {
        AsyncImage(
            model = card.src,
            contentDescription = null, // decorativa
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    drawContent()
                    // Brillo: linear-gradient(155deg, blanco 22% → transparente 38%) + borde interior
                    val (start, end) = cssGradientLine(155f, size)
                    drawRect(
                        Brush.linearGradient(
                            0f to Color.White.copy(alpha = 0.22f), 0.38f to Color.White.copy(alpha = 0f),
                            start = start, end = end,
                        ),
                    )
                    drawRect(Color.White.copy(alpha = 0.12f), style = Stroke(1.dp.toPx()))
                },
        )
    }
}

/** Extremos de la línea de degradado CSS para un ángulo dado (0° = hacia arriba). */
private fun cssGradientLine(angleDeg: Float, size: Size): Pair<Offset, Offset> {
    val rad = angleDeg * PI.toFloat() / 180f
    val dx = kotlin.math.sin(rad)
    val dy = -cos(rad)
    val length = kotlin.math.abs(size.width * dx) + kotlin.math.abs(size.height * dy)
    val c = Offset(size.width / 2f, size.height / 2f)
    return (c - Offset(dx, dy) * (length / 2f)) to (c + Offset(dx, dy) * (length / 2f))
}

// ---------------------------------------------------------------------------
// Entradas (animation-delay / both): helpers
// ---------------------------------------------------------------------------

@Composable
private fun rememberReveal(delayMs: Int, durationMs: Int, reducedMotion: Boolean): Animatable<Float, *> {
    val anim = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) anim.snapTo(1f) else anim.animateTo(1f, tween(durationMs, delayMs, HeroEase))
    }
    return anim
}

/** plh-rise: opacidad, translateY(12px) y escala .96 → 1 */
private fun Modifier.riseIn(progress: () -> Float): Modifier = graphicsLayer {
    val p = progress()
    alpha = p
    translationY = (1f - p) * 12.dp.toPx()
    val sc = lerp(0.96f, 1f, p)
    scaleX = sc
    scaleY = sc
}

/** plh-nav-in: opacidad y translateY(-10px) → 0 */
private fun Modifier.navIn(progress: () -> Float): Modifier = graphicsLayer {
    val p = progress()
    alpha = p
    translationY = -(1f - p) * 10.dp.toPx()
}

// ---------------------------------------------------------------------------
// Iconos (Lucide-like, viewBox 24x24)
// ---------------------------------------------------------------------------

private enum class HeroIconKind { Search, Cart, Menu, Chevron, Arrow }

@Composable
private fun HeroIcon(kind: HeroIconKind, size: Dp, color: Color, modifier: Modifier = Modifier) {
    val paths = remember(kind) {
        fun parse(vararg d: String) = d.map { PathParser().parsePathString(it).toPath() }
        when (kind) {
            HeroIconKind.Search -> parse("m20 20-3.5-3.5")
            HeroIconKind.Cart -> parse("M3 4h2l2.4 11.2a1.5 1.5 0 0 0 1.5 1.2h8.4a1.5 1.5 0 0 0 1.5-1.1L21 8H6.2")
            HeroIconKind.Menu -> parse("M4 8h16", "M4 16h16")
            HeroIconKind.Chevron -> parse("m9 6 6 6-6 6")
            HeroIconKind.Arrow -> parse("M5 12h14M13 6l6 6-6 6")
        }
    }
    val strokeWidth = when (kind) {
        HeroIconKind.Search -> 2f
        HeroIconKind.Cart, HeroIconKind.Menu -> 1.8f
        else -> 2.2f
    }
    Canvas(modifier.size(size)) {
        val sc = this.size.width / 24f
        val stroke = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        withTransform({ scale(sc, sc, pivot = Offset.Zero) }) {
            paths.forEach { drawPath(it, color, style = stroke) }
            when (kind) {
                HeroIconKind.Search -> drawCircle(color, 7f, Offset(11f, 11f), style = stroke)
                HeroIconKind.Cart -> {
                    drawCircle(color, 1.2f, Offset(9.5f, 20f), style = stroke)
                    drawCircle(color, 1.2f, Offset(17f, 20f), style = stroke)
                }
                else -> Unit
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Navegación
// ---------------------------------------------------------------------------

@Composable
private fun HeroNav(
    texts: PartyLabsHeroTexts,
    actions: PartyLabsHeroActions,
    compact: Boolean,
    showKbd: Boolean,
    searchWidth: Dp,
    navHeight: Dp,
    statusTop: Dp,
    gutter: Dp,
    searchValue: String,
    onSearchChange: (String) -> Unit,
    idea: Int,
    sheetOpen: Boolean,
    onToggleSheet: () -> Unit,
    desktopFocus: FocusRequester,
    onDesktopFocusChange: (Boolean) -> Unit,
    onMenuPositioned: (LayoutCoordinates) -> Unit,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    // Retardos de plh-nav-in: 0.45 / 0.5 / 0.55 / 0.6 / 0.65 / 0.7 s
    val brandIn = rememberReveal(450, 800, reducedMotion)
    val searchIn = rememberReveal(500, 800, reducedMotion)
    val homeIn = rememberReveal(550, 800, reducedMotion)
    val partnerIn = rememberReveal(600, 800, reducedMotion)
    val cartIn = rememberReveal(650, 800, reducedMotion)
    val logoutIn = rememberReveal(700, 800, reducedMotion)
    val menuIn = rememberReveal(500, 800, reducedMotion)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(navHeight + statusTop)
            .padding(top = statusTop, start = gutter, end = gutter),
    ) {
        // Marca
        Row(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .navIn { brandIn.value }
                .clip(RoundedCornerShape(8.dp))
                .clickable(role = Role.Button, onClick = actions.onBrand)
                .semantics { contentDescription = texts.brandDescription }
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            BrandMark()
            Text(
                text = texts.brand,
                style = heroText(15.sp, FontWeight.SemiBold, letterSpacing = (-0.02).em),
                color = P.Ink,
            )
        }

        // Búsqueda centrada (≥ 768 dp)
        if (!compact) {
            GlassSearch(
                value = searchValue,
                onValueChange = onSearchChange,
                texts = texts,
                idea = idea,
                height = 40.dp,
                showKbd = showKbd,
                onSearch = actions.onSearch,
                focusRequester = desktopFocus,
                onFocusChange = onDesktopFocusChange,
                modifier = Modifier.align(Alignment.Center).width(searchWidth).navIn { searchIn.value },
            )
        }

        // Zona derecha
        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (!compact) {
                NavLink(texts.navHome, current = true, onClick = actions.onHome, modifier = Modifier.navIn { homeIn.value })
                NavLink(texts.navPartner, current = false, onClick = actions.onPartner, modifier = Modifier.navIn { partnerIn.value })
                IconCircle(
                    icon = HeroIconKind.Cart,
                    description = texts.cart,
                    onClick = actions.onCart,
                    modifier = Modifier.padding(start = 6.dp).navIn { cartIn.value },
                )
                HeroButton(
                    text = texts.logout,
                    dark = true,
                    onClick = actions.onLogout,
                    height = 36.dp,
                    horizontalPadding = 18.dp,
                    textSize = 13.sp,
                    modifier = Modifier.padding(start = 4.dp).navIn { logoutIn.value },
                )
            } else {
                IconCircle(
                    icon = HeroIconKind.Menu,
                    description = if (sheetOpen) texts.closeMenu else texts.openMenu,
                    onClick = onToggleSheet,
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .navIn { menuIn.value }
                        .onGloballyPositioned(onMenuPositioned),
                )
            }
        }
    }
}

@Composable
private fun BrandMark() {
    Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
        repeat(2) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(2.5.dp)) {
                repeat(2) { col ->
                    val round = row == 0 && col == 1 // el 2.º cuadrado es un círculo
                    Box(
                        Modifier
                            .size(5.dp)
                            .clip(if (round) CircleShape else RoundedCornerShape(1.5.dp))
                            .background(P.Ink),
                    )
                }
            }
        }
    }
}

@Composable
private fun NavLink(text: String, current: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Text(
        text = text,
        style = heroText(13.sp, FontWeight.Medium),
        color = if (current || hovered) P.Ink else P.Muted,
        modifier = modifier
            .clip(CircleShape)
            .background(if (hovered) P.Ink.copy(alpha = 0.04f) else Color.Transparent)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

@Composable
private fun IconCircle(icon: HeroIconKind, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, tween(200), label = "iconPress")

    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .size(36.dp)
            .shadow(1.dp, CircleShape)
            .clip(CircleShape)
            .background(if (hovered) Color.White else Color.White.copy(alpha = 0.7f))
            .border(1.dp, P.Line, CircleShape)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        HeroIcon(icon, 16.dp, P.Ink)
    }
}

// ---------------------------------------------------------------------------
// Búsqueda de cristal con ideas rotativas
// ---------------------------------------------------------------------------

@Composable
private fun GlassSearch(
    value: String,
    onValueChange: (String) -> Unit,
    texts: PartyLabsHeroTexts,
    idea: Int,
    height: Dp,
    showKbd: Boolean,
    onSearch: (String) -> Unit,
    focusRequester: FocusRequester,
    onFocusChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = CircleShape
    val fieldStyle = heroText(13.5.sp, FontWeight.Normal).copy(color = P.Ink)

    Row(
        modifier = modifier
            .height(height)
            .shadow(if (focused) 10.dp else 6.dp, shape, ambientColor = Color(0xFF140E08), spotColor = Color(0xFF140E08))
            .clip(shape)
            .background(if (focused) Color.White.copy(alpha = 0.9f) else P.Glass)
            .border(
                1.dp,
                if (focused) P.Ring.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.8f),
                shape,
            )
            .padding(start = 14.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HeroIcon(HeroIconKind.Search, 15.dp, P.Muted)

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = fieldStyle,
            cursorBrush = SolidColor(P.Ink),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch(value) }),
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester)
                .onFocusChanged { focused = it.isFocused; onFocusChange(it.isFocused) }
                .semantics { contentDescription = texts.searchLabel },
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) SearchHint(texts, idea)
                    inner()
                }
            },
        )

        if (showKbd) {
            Box(
                modifier = Modifier
                    .heightIn(min = 22.dp)
                    .widthIn(min = 22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(P.Ink.copy(alpha = 0.05f))
                    .border(1.dp, P.Line, RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("/", style = heroText(11.sp, FontWeight.Normal), color = P.Muted)
            }
        }
    }
}

@Composable
private fun SearchHint(texts: PartyLabsHeroTexts, idea: Int) {
    Row(
        modifier = Modifier.clearAndSetSemantics { }.clipToBoundsCompat(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(texts.searchTry, style = heroText(13.5.sp, FontWeight.Normal), color = P.Ink2, maxLines = 1)
        AnimatedContent(
            targetState = idea,
            transitionSpec = {
                (fadeIn(tween(350, easing = HeroEase)) +
                        slideInVertically(tween(350, easing = HeroEase)) { it / 2 }) togetherWith ExitTransition.None
            },
            label = "searchIdea",
        ) { i ->
            Text(
                text = texts.ideas.getOrElse(i) { "" },
                style = heroText(13.5.sp, FontWeight.Normal),
                color = P.Muted,
                maxLines = 1,
            )
        }
    }
}

private fun Modifier.clipToBoundsCompat(): Modifier = this.clip(androidx.compose.ui.graphics.RectangleShape)

// ---------------------------------------------------------------------------
// Hoja del menú (nav compacto)
// ---------------------------------------------------------------------------

@Composable
private fun MenuSheet(
    texts: PartyLabsHeroTexts,
    actions: PartyLabsHeroActions,
    value: String,
    onValueChange: (String) -> Unit,
    idea: Int,
    focusRequester: FocusRequester,
    onFocusChange: (Boolean) -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(16.dp, shape, ambientColor = Color(0xFF140E08), spotColor = Color(0xFF140E08))
            .clip(shape)
            .background(Color.White.copy(alpha = 0.86f))
            .border(1.dp, P.Line, shape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        GlassSearch(
            value = value,
            onValueChange = onValueChange,
            texts = texts,
            idea = idea,
            height = 44.dp,
            showKbd = false,
            onSearch = actions.onSearch,
            focusRequester = focusRequester,
            onFocusChange = onFocusChange,
            modifier = Modifier.fillMaxWidth(),
        )
        SheetLink(texts.navHome, actions.onHome)
        SheetLink(texts.navPartner, actions.onPartner)
        HeroButton(
            text = texts.logout,
            dark = true,
            onClick = actions.onLogout,
            height = 44.dp,
            horizontalPadding = 22.dp,
            textSize = 14.sp,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        )
    }
}

@Composable
private fun SheetLink(text: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Text(
        text = text,
        style = heroText(15.sp, FontWeight.Normal),
        color = P.Ink,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (hovered) P.Ink.copy(alpha = 0.04f) else Color.Transparent)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    )
}

// ---------------------------------------------------------------------------
// Contenido central
// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroContent(
    texts: PartyLabsHeroTexts,
    actions: PartyLabsHeroActions,
    widthDp: Float,
    heightDp: Float,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val gap = (heightDp * 0.026f).coerceIn(14f, 24f).dp
    // min(clamp(2.6rem, 6.6vw, 6.4rem), 11.5vh)
    val titleSize = min((widthDp * 0.066f).coerceIn(41.6f, 102.4f), heightDp * 0.115f)
    val buttonHeight = (heightDp * 0.054f).coerceIn(42f, 46f).dp
    val buttonPadding = if (widthDp <= 380f) 18.dp else 22.dp
    val landscapeShort = heightDp <= 560f && widthDp > heightDp

    val badgeIn = rememberReveal(100, 800, reducedMotion)
    val ctaIn1 = rememberReveal(600, 850, reducedMotion)
    val ctaIn2 = rememberReveal(680, 850, reducedMotion)
    val words = remember(texts.title) { texts.title.split(' ').filter { it.isNotEmpty() } }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Badge(
            text = texts.badge,
            height = if (landscapeShort) 28.dp else 32.dp,
            onClick = actions.onBadge,
            modifier = Modifier.riseIn { badgeIn.value },
        )

        // Titular palabra por palabra (translateY .45em + desenfoque → nítido)
        FlowRow(
            modifier = Modifier
                .widthIn(max = (titleSize * 6.4f).dp) // max-width: 11.5ch
                .semantics(mergeDescendants = true) {
                    heading()
                    contentDescription = texts.title
                },
            horizontalArrangement = Arrangement.spacedBy((titleSize * 0.22f).dp, Alignment.CenterHorizontally),
        ) {
            words.forEachIndexed { i, word ->
                val reveal = rememberReveal(200 + i * 80, 1100, reducedMotion)
                Text(
                    text = word,
                    style = heroText(
                        titleSize.sp, FontWeight.Medium,
                        lineHeight = (titleSize * 1.02f).sp, letterSpacing = (-0.048).em,
                    ).copy(textAlign = TextAlign.Center),
                    color = P.Ink,
                    modifier = Modifier.graphicsLayer {
                        val p = reveal.value
                        alpha = p
                        translationY = (1f - p) * 0.45f * titleSize.sp.toPx()
                        val blurPx = lerp(12f, 0f, p) * density
                        if (blurPx > 0.5f) renderEffect = BlurEffect(blurPx, blurPx, TileMode.Decal)
                    },
                )
            }
        }

        Row(
            modifier = Modifier.padding(top = (heightDp * 0.008f).coerceIn(2f, 8f).dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HeroButton(
                text = texts.browse,
                dark = true,
                arrow = true,
                onClick = actions.onBrowse,
                height = buttonHeight,
                horizontalPadding = buttonPadding,
                textSize = 14.sp,
                modifier = Modifier.riseIn { ctaIn1.value },
            )
            HeroButton(
                text = texts.contact,
                dark = false,
                onClick = actions.onContact,
                height = buttonHeight,
                horizontalPadding = buttonPadding,
                textSize = 14.sp,
                modifier = Modifier.riseIn { ctaIn2.value },
            )
        }
    }
}

@Composable
private fun Badge(text: String, height: Dp, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val chevronShift by animateFloatAsState(if (hovered) 2f else 0f, tween(250), label = "badgeChevron")

    Row(
        modifier = modifier
            .height(height)
            .shadow(3.dp, CircleShape, ambientColor = Color(0xFF140E08), spotColor = Color(0xFF140E08))
            .clip(CircleShape)
            .background(if (hovered) Color.White else Color.White.copy(alpha = 0.75f))
            .border(1.dp, P.Line, CircleShape)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(start = 5.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier.size(22.dp).clip(RoundedCornerShape(7.dp)).background(P.Ink),
            contentAlignment = Alignment.Center,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        repeat(2) { Box(Modifier.size(4.dp).clip(RoundedCornerShape(1.dp)).background(Color.White)) }
                    }
                }
            }
        }
        Text(text, style = heroText(12.5.sp, FontWeight.Medium), color = P.Ink2, maxLines = 1)
        HeroIcon(
            HeroIconKind.Chevron, 12.dp, P.Muted,
            modifier = Modifier.graphicsLayer { translationX = chevronShift * density },
        )
    }
}

// ---------------------------------------------------------------------------
// Botón del hero (oscuro / claro) con hover, pulsación y flecha opcional
// ---------------------------------------------------------------------------

@Composable
private fun HeroButton(
    text: String,
    dark: Boolean,
    onClick: () -> Unit,
    height: Dp,
    horizontalPadding: Dp,
    textSize: androidx.compose.ui.unit.TextUnit,
    modifier: Modifier = Modifier,
    arrow: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, tween(200), label = "btnPress")
    val arrowShift by animateFloatAsState(if (hovered) 3f else 0f, tween(250), label = "btnArrow")

    val background = when {
        dark && hovered -> Color(0xFF2A2926)
        dark -> P.Ink
        hovered -> Color.White
        else -> Color(0xFFEFECE6).copy(alpha = 0.85f)
    }

    Row(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .height(height)
            .then(
                if (dark) {
                    Modifier.shadow(6.dp, CircleShape, ambientColor = P.Ink, spotColor = P.Ink)
                } else {
                    Modifier
                },
            )
            .clip(CircleShape)
            .background(background)
            .then(if (!dark) Modifier.border(1.dp, P.Ink.copy(alpha = 0.09f), CircleShape) else Modifier)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = horizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        Text(
            text = text,
            style = heroText(textSize, FontWeight.Medium, letterSpacing = (-0.01).em),
            color = if (dark) Color.White else P.Ink,
            maxLines = 1,
        )
        if (arrow) {
            HeroIcon(
                HeroIconKind.Arrow, 14.dp, Color.White,
                modifier = Modifier.graphicsLayer { translationX = arrowShift * density },
            )
        }
    }
}

/** Tipografía del hero: Inter (la `body` del tema Abellis), sin depender del color del tema. */
@Composable
private fun heroText(
    size: androidx.compose.ui.unit.TextUnit,
    weight: FontWeight,
    lineHeight: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified,
    letterSpacing: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified,
): TextStyle = MaterialTheme.typography.bodyMedium.copy(
    fontSize = size,
    fontWeight = weight,
    lineHeight = if (lineHeight == androidx.compose.ui.unit.TextUnit.Unspecified) size * 1.25f else lineHeight,
    letterSpacing = letterSpacing,
)


// ---------------------------------------------------------------------------
// Mock: textos del bloque original
// ---------------------------------------------------------------------------

private val PartyHeroTextsMock = PartyLabsHeroTexts(
    brand = "iPartyLabs",
    brandDescription = "iPartyLabs home",
    searchLabel = "Search venues and experiences",
    searchTry = "Try",
    ideas = listOf(
        "rooftop bars in Bandra",
        "birthday venues for 30",
        "live music tonight",
        "private dining rooms",
        "sundowners by the sea",
    ),
    navHome = "Home",
    navPartner = "Partner",
    cart = "Cart",
    logout = "Logout",
    openMenu = "Open menu",
    closeMenu = "Close menu",
    badge = "Announcing our Launch",
    title = "Connecting you to experiences",
    browse = "Browse Venues",
    contact = "Contact Us",
)

/**
 * El preview del IDE no descarga imágenes de red: las fotos se pintan como bloques de
 * color cálido. Con AbellisTheme solo se aplica la tipografía (Inter): el hero tiene
 * su propia paleta clara "papel".
 */
@OptIn(ExperimentalCoilApi::class)
@Composable
private fun PartyHeroPreviewHost(reducedMotion: Boolean) {
    val imageHandler = remember {
        AsyncImagePreviewHandler { ColorImage(Color(0xFF8B6F5A).toArgb()) }
    }
    CompositionLocalProvider(LocalAsyncImagePreviewHandler provides imageHandler) {
        AbellisTheme(darkTheme = false) {
            PartyLabsHero(
                texts = PartyHeroTextsMock,
                reducedMotion = reducedMotion,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Previews estáticas (estado final, sin animación): un tamaño por layout
// ---------------------------------------------------------------------------

@Preview(name = "Desktop · 1280×800", widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
private fun PartyHeroDesktopPreview() = PartyHeroPreviewHost(reducedMotion = true)

@Preview(name = "Tablet vertical · 820×1100", widthDp = 820, heightDp = 1100, showBackground = true)
@Composable
private fun PartyHeroTabletPortraitPreview() = PartyHeroPreviewHost(reducedMotion = true)

@Preview(name = "Tablet horizontal · 900×640", widthDp = 900, heightDp = 640, showBackground = true)
@Composable
private fun PartyHeroTabletLandscapePreview() = PartyHeroPreviewHost(reducedMotion = true)

@Preview(name = "Mobile · 390×844", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun PartyHeroMobilePreview() = PartyHeroPreviewHost(reducedMotion = true)

// ---------------------------------------------------------------------------
// Interactivas: entrada de fotos, deriva, parallax con el ratón, ideas rotativas,
// atajo "/" y hoja del menú (en mobile). Usa el modo interactivo o un dispositivo.
// ---------------------------------------------------------------------------

@Preview(name = "Interactivo · desktop animado", widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
private fun PartyHeroDesktopAnimatedPreview() = PartyHeroPreviewHost(reducedMotion = false)

@Preview(name = "Interactivo · mobile animado + menú", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun PartyHeroMobileAnimatedPreview() = PartyHeroPreviewHost(reducedMotion = false)