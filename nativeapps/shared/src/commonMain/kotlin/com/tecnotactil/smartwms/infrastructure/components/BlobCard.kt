package com.tecnotactil.smartwms.infrastructure.components


import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.tecnotactil.smartwms.infrastructure.theme.AbellisTheme
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive

// ---------------------------------------------------------------------------
// Tipos públicos (equivalen a BlobCardColors / BlobCardProps del .ts; `class` -> Modifier)
// ---------------------------------------------------------------------------

@Immutable
data class BlobCardColors(
    /** Color principal del blob */
    val primary: Color = Color(0xFF6100FF),
    /** Color secundario del blob */
    val secondary: Color = Color(0xFFD91AE0),
    /** Acento (también tiñe la cuadrícula y el eyebrow) */
    val accent: Color = Color(0xFFFF5C00),
    /** Color de resalte del blob */
    val highlight: Color = Color(0xFFFFAA00),
)

enum class BlobIcon { BarChart, Grid, TrendingUp, ArrowUpRight }

@Immutable
data class BlobCardTag(val label: String, val icon: BlobIcon)

@Immutable
data class BlobCardUi(
    val eyebrow: String,
    val title: String,
    val tags: List<BlobCardTag>,
    val description: String,
    val ctaText: String,
    val brand: String, // se muestra tal cual (pásalo en mayúsculas)
)

// ---------------------------------------------------------------------------
// Estado de movimiento del blob (lerp hacia el objetivo, en píxeles)
// ---------------------------------------------------------------------------

@Stable
private class BlobMotion {
    var targetX by mutableFloatStateOf(0f)
    var targetY by mutableFloatStateOf(0f)
    var targetRot by mutableFloatStateOf(0f)
    var curX by mutableFloatStateOf(0f)
    var curY by mutableFloatStateOf(0f)
    var curRot by mutableFloatStateOf(0f)
    var size by mutableStateOf(IntSize.Zero)
    var lastX = 0f
    var pointerActive by mutableStateOf(false)

    fun centerTargets(half: Float) {
        targetX = size.width / 2f - half
        targetY = size.height / 2f - half
        targetRot = 0f
    }

    fun follow(x: Float, y: Float, half: Float, density: Float) {
        targetX = x - half
        targetY = y - half
        targetRot = (x - lastX) / density * 0.1f // velocidad horizontal en dp -> grados
        lastX = x
    }

    fun settled(): Boolean =
        abs(targetX - curX) < 0.05f && abs(targetY - curY) < 0.05f && abs(targetRot - curRot) < 0.01f
}

private const val LERP = 0.12f
private const val ROT_LERP = 0.08f
private val BlobSize = 600.dp

// ---------------------------------------------------------------------------
// BlobCard
// ---------------------------------------------------------------------------

/**
 * Tarjeta con un blob orgánico de fondo que sigue al puntero (mouse) o al dedo.
 *
 * Alto 550 dp (750 dp si el contenedor mide >= 640 dp) y ancho máximo 500 dp.
 * `children` es una capa opcional que aparece al pasar el puntero (sin interacción).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BlobCard(
    ui: BlobCardUi,
    modifier: Modifier = Modifier,
    colors: BlobCardColors = BlobCardColors(),
    onCtaClick: () -> Unit = {},
    onTagClick: (Int) -> Unit = {},
    /** true = el blob queda centrado y no sigue al puntero. Decídelo desde la plataforma. */
    reducedMotion: Boolean = false,
    children: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current.density
    val half = with(LocalDensity.current) { (BlobSize / 2).toPx() }
    val motion = remember { BlobMotion() }

    // Bucle lerp con tiempo real (independiente de la tasa de cuadros); duerme cuando se asienta
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (isActive) {
            if (motion.settled()) {
                snapshotFlow { !motion.settled() }.first { it }
                last = withFrameNanos { it }
            }
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
            last = now
            val k = 1f - (1f - LERP).pow(dt * 60f)
            val kr = 1f - (1f - ROT_LERP).pow(dt * 60f)
            motion.curX += (motion.targetX - motion.curX) * k
            motion.curY += (motion.targetY - motion.curY) * k
            motion.curRot += (motion.targetRot - motion.curRot) * kr
        }
    }

    val blobAlpha by animateFloatAsState(
        targetValue = if (motion.pointerActive) 1f else 0.8f,
        animationSpec = tween(700),
        label = "blobAlpha",
    )
    val overlayAlpha by animateFloatAsState(
        targetValue = if (motion.pointerActive) 1f else 0f,
        animationSpec = tween(700),
        label = "overlayAlpha",
    )
    val maskBrush = remember {
        Brush.verticalGradient(
            0f to Color.Transparent,
            0.35f to Color.Transparent,
            0.5f to Color.Black,
            1f to Color.Black,
        )
    }

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val large = maxWidth >= 640.dp
        val shape = RoundedCornerShape(32.dp)
        val contentPadding = if (large) 40.dp else 24.dp
        val titleSize = (maxWidth.value * 0.04f).coerceIn(28f, 48f).sp
        val descSize = (maxWidth.value * 0.02f).coerceIn(15.2f, 18f).sp

        Box(
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxWidth()
                .height(if (large) 750.dp else 550.dp)
                .shadow(16.dp, shape)
                .clip(shape)
                .background(scheme.surfaceContainerLow)
                .border(1.5.dp, scheme.outline, shape)
                .pointerHoverIcon(PointerIcon.Crosshair)
                .onSizeChanged { newSize ->
                    val first = motion.size == IntSize.Zero
                    motion.size = newSize
                    if (first) {
                        motion.centerTargets(half)
                        motion.curX = motion.targetX
                        motion.curY = motion.targetY
                    } else if (!motion.pointerActive) {
                        motion.centerTargets(half)
                    }
                }
                .pointerInput(reducedMotion) {
                    if (reducedMotion) return@pointerInput
                    awaitPointerEventScope {
                        while (true) {
                            // Fase Initial y sin consumir: no interfiere con botones ni con el scroll
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull() ?: continue
                            val isMouse = change.type == PointerType.Mouse
                            when (event.type) {
                                PointerEventType.Move,
                                PointerEventType.Enter,
                                PointerEventType.Press -> {
                                    motion.pointerActive = true
                                    motion.follow(change.position.x, change.position.y, half, this.density)
                                }
                                PointerEventType.Exit -> {
                                    motion.pointerActive = false
                                    motion.centerTargets(half)
                                }
                                PointerEventType.Release -> if (!isMouse) {
                                    motion.pointerActive = false
                                    motion.centerTargets(half)
                                }
                                else -> Unit
                            }
                        }
                    }
                },
        ) {
            // 1) Cuadrícula (48 dp, líneas de 1 dp en el acento, centrada)
            Spacer(
                Modifier.fillMaxSize().drawBehind {
                    val tile = 48.dp.toPx()
                    val line = 1.dp.toPx()
                    val color = colors.accent.copy(alpha = 0.07f)
                    var x = ((size.width - tile) / 2f) % tile
                    if (x < 0f) x += tile
                    while (x < size.width) {
                        drawRect(color, Offset(x, 0f), Size(line, size.height)); x += tile
                    }
                    var y = ((size.height - tile) / 2f) % tile
                    if (y < 0f) y += tile
                    while (y < size.height) {
                        drawRect(color, Offset(0f, y), Size(size.width, line)); y += tile
                    }
                },
            )

            // 2) Blob: orbes difusos + máscara vertical (invisible en el 35% superior)
            Spacer(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                        alpha = blobAlpha
                    }
                    .drawBehind {
                        val h = (BlobSize / 2).toPx()
                        val pivot = Offset(h, h)
                        translate(motion.curX, motion.curY) {
                            rotate(motion.curRot, pivot) {
                                scale(0.9f, 0.9f, pivot) { drawBlobOrbs(colors, scheme.onSurface) }
                            }
                        }
                        drawRect(brush = maskBrush, blendMode = BlendMode.DstIn)
                    },
            )

            // 3) Desvanecido superior (45% de la altura)
            Spacer(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(0.45f)
                    .background(
                        Brush.verticalGradient(
                            0f to scheme.surfaceContainerLow,
                            0.55f to scheme.surfaceContainerLow.copy(alpha = 0.9f),
                            1f to scheme.surfaceContainerLow.copy(alpha = 0f),
                        ),
                    ),
            )

            // 4) Capa opcional que aparece con el puntero
            if (children != null) {
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = overlayAlpha }) { children() }
            }

            // 5) Contenido
            Column(
                modifier = Modifier.fillMaxSize().padding(contentPadding),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(if (large) 21.dp else 16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BlobIconView(BlobIcon.BarChart, 16.dp, colors.accent)
                        Text(
                            text = ui.eyebrow,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.04.em,
                            ),
                            color = colors.accent,
                        )
                    }

                    Text(
                        text = ui.title,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = titleSize,
                            lineHeight = titleSize * 1.1f,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.03).em,
                        ),
                        color = scheme.onPrimaryContainer, // --head-ink
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ui.tags.forEachIndexed { index, tag -> BlobTag(tag) { onTagClick(index) } }
                    }

                    Text(
                        text = ui.description,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = descSize,
                            lineHeight = descSize * 1.55f,
                            fontWeight = FontWeight.Light,
                        ),
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(0.85f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    BlobCta(ui.ctaText, onCtaClick)
                    Text(
                        text = ui.brand,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.2.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.2.em,
                        ),
                        color = scheme.onSurface.copy(alpha = 0.22f),
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Orbes difusos. Sin Modifier.blur (no existe en Android < 12): cada orbe es un
// degradado radial con halo, que da el mismo aspecto desenfocado en todas las plataformas.
// Coordenadas (dp) relativas al lienzo de 600 x 600 del CSS.
// ---------------------------------------------------------------------------

private fun DrawScope.drawBlobOrbs(colors: BlobCardColors, ink: Color) {
    fun orb(
        left: Float, top: Float, w: Float, h: Float,
        color: Color, alpha: Float, blur: Float, rotation: Float = 0f,
    ) {
        val cx = (left + w / 2f).dp.toPx()
        val cy = (top + h / 2f).dp.toPx()
        val rx = (w / 2f).dp.toPx()
        val ry = (h / 2f).dp.toPx()
        val r = max(rx, ry)
        val halo = blur.dp.toPx()
        val outer = r + halo
        val inner = ((r - halo) / outer).coerceIn(0.05f, 0.9f)
        val mid = (r / outer).coerceIn(inner + 0.01f, 0.99f)

        withTransform({
            translate(cx, cy)
            rotate(rotation, Offset.Zero)
            scale(rx / r, ry / r, Offset.Zero) // círculo -> elipse
        }) {
            drawCircle(
                brush = Brush.radialGradient(
                    0f to color.copy(alpha = alpha),
                    inner to color.copy(alpha = alpha * 0.85f),
                    mid to color.copy(alpha = alpha * 0.45f),
                    1f to color.copy(alpha = 0f),
                    center = Offset.Zero,
                    radius = outer,
                ),
                radius = outer,
                center = Offset.Zero,
            )
        }
    }

    orb(120f, 240f, 350f, 350f, colors.primary, 0.7f, blur = 60f)
    orb(270f, 120f, 250f, 250f, colors.secondary, 0.7f, blur = 50f)
    orb(90f, 180f, 200f, 200f, colors.accent, 0.7f, blur = 45f)
    orb(270f, 270f, 250f, 300f, colors.highlight, 0.7f, blur = 50f, rotation = -12f)
    orb(180f, 210f, 250f, 200f, lerp(Color.White, ink, 0.18f), 0.5f, blur = 40f, rotation = 12f)
    orb(210f, 228f, 150f, 150f, lerp(Color.White, ink, 0.12f), 0.55f, blur = 40f)
}

// ---------------------------------------------------------------------------
// Tag y CTA
// ---------------------------------------------------------------------------

@Composable
private fun BlobTag(tag: BlobCardTag, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()

    Row(
        modifier = Modifier
            .clip(shape)
            .background(scheme.surface.copy(alpha = if (hovered) 1f else 0.85f))
            .border(1.dp, scheme.outline, shape)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = tag.label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = scheme.onSurface,
        )
        BlobIconView(tag.icon, 14.dp, scheme.onSurface.copy(alpha = 0.8f))
    }
}

@Composable
private fun BlobCta(text: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.96f
            hovered -> 1.04f
            else -> 1f
        },
        animationSpec = tween(200),
        label = "ctaScale",
    )

    Row(
        modifier = Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(6.dp, shape)
            .clip(shape)
            .background(scheme.onSurface)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BlobIconView(BlobIcon.ArrowUpRight, 16.dp, scheme.surface)
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
            color = scheme.surface,
        )
    }
}

// ---------------------------------------------------------------------------
// Iconos (Lucide, viewBox 24x24, trazo 2)
// ---------------------------------------------------------------------------

@Composable
private fun BlobIconView(icon: BlobIcon, iconSize: Dp, color: Color) {
    Canvas(Modifier.size(iconSize)) {
        val s = this.size.width / 24f
        val stroke = Stroke(width = 2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)

        fun poly(vararg pts: Float) = drawPath(
            Path().apply {
                moveTo(pts[0] * s, pts[1] * s)
                for (i in 2 until pts.size step 2) lineTo(pts[i] * s, pts[i + 1] * s)
            },
            color = color, style = stroke,
        )

        when (icon) {
            BlobIcon.BarChart -> {
                poly(18f, 20f, 18f, 10f); poly(12f, 20f, 12f, 4f); poly(6f, 20f, 6f, 14f)
            }
            BlobIcon.Grid -> {
                for ((x, y) in listOf(3f to 3f, 14f to 3f, 14f to 14f, 3f to 14f)) {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x * s, y * s),
                        size = Size(7f * s, 7f * s),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(1f * s),
                        style = stroke,
                    )
                }
            }
            BlobIcon.TrendingUp -> {
                poly(22f, 7f, 13.5f, 15.5f, 8.5f, 10.5f, 2f, 17f)
                poly(16f, 7f, 22f, 7f, 22f, 13f)
            }
            BlobIcon.ArrowUpRight -> {
                poly(7f, 17f, 17f, 7f)
                poly(7f, 7f, 17f, 7f, 17f, 17f)
            }
        }
    }
}


// ---------------------------------------------------------------------------
// Datos mock (traducción de los textos del bloque Svelte)
// ---------------------------------------------------------------------------

internal val BlobCardMock = BlobCardUi(
    eyebrow = "Visualización de datos",
    title = "Insights de inventario",
    tags = listOf(
        BlobCardTag("Mapas de calor", BlobIcon.Grid),
        BlobCardTag("Analítica", BlobIcon.TrendingUp),
    ),
    description = "Visualiza conjuntos de datos complejos con degradados vibrantes e " +
            "intencionales para mostrar cambios notables.",
    ctaText = "Explorar datos",
    brand = "SMART WMS",
)

/** Paleta de marca Abellis aplicada al blob (en lugar del violeta/naranja por defecto). */
private val AbellisBlobColors = BlobCardColors(
    primary = Color(0xFF004C8B), // --navy
    secondary = Color(0xFF8FB4DA), // --lightblue
    accent = Color(0xFFE9A50B), // --gold
    highlight = Color(0xFFF6E4B8), // --gold-soft
)

@Composable
private fun BlobCardPreviewHost(
    darkTheme: Boolean,
    colors: BlobCardColors,
) {
    AbellisTheme(darkTheme = darkTheme) {
        Box(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            BlobCard(
                ui = BlobCardMock,
                colors = colors,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Previews. El blob aparece centrado: sigue al puntero solo en el modo interactivo
// del IDE o en un dispositivo/escritorio.
// ---------------------------------------------------------------------------

@Preview(name = "Compact · colores por defecto", widthDp = 380, heightDp = 620, showBackground = true)
@Composable
private fun BlobCardCompactDefaultPreview() =
    BlobCardPreviewHost(darkTheme = false, colors = BlobCardColors())

@Preview(name = "Compact · paleta Abellis", widthDp = 380, heightDp = 620, showBackground = true)
@Composable
private fun BlobCardCompactAbellisPreview() =
    BlobCardPreviewHost(darkTheme = false, colors = AbellisBlobColors)

@Preview(name = "Compact · oscuro · Abellis", widthDp = 380, heightDp = 620, showBackground = true)
@Composable
private fun BlobCardCompactDarkPreview() =
    BlobCardPreviewHost(darkTheme = true, colors = AbellisBlobColors)

@Preview(name = "Large (≥ 640 dp) · alto 750", widthDp = 720, heightDp = 820, showBackground = true)
@Composable
private fun BlobCardLargePreview() =
    BlobCardPreviewHost(darkTheme = false, colors = AbellisBlobColors)
