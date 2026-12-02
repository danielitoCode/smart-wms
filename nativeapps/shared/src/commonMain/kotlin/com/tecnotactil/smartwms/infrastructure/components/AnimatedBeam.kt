package com.tecnotactil.smartwms.infrastructure.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tecnotactil.smartwms.infrastructure.theme.AbellisTheme
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

// ---------------------------------------------------------------------------
// Anclas: reemplazan a containerEl / fromEl / toEl (refs del DOM en Svelte).
// Cada nodo se registra con una clave y guarda su centro en coordenadas de raíz.
// ---------------------------------------------------------------------------

@Stable
class BeamAnchors internal constructor() {
    internal val centers = mutableStateMapOf<Any, Offset>()

    internal fun update(key: Any, center: Offset) {
        if (centers[key] != center) centers[key] = center
    }
}

@Composable
fun rememberBeamAnchors(): BeamAnchors = remember { BeamAnchors() }

/** Marca un composable como nodo del haz. `key` es cualquier valor estable (String, enum…). */
fun Modifier.beamAnchor(anchors: BeamAnchors, key: Any): Modifier =
    onGloballyPositioned { coords ->
        val center = coords.positionInRoot() +
                Offset(coords.size.width / 2f, coords.size.height / 2f)
        anchors.update(key, center)
    }

// ---------------------------------------------------------------------------
// Haz animado
// ---------------------------------------------------------------------------

private val BeamEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f) // keySplines del SMIL

/**
 * Haz curvo entre dos nodos (estilo Magic UI), dibujado en un Canvas.
 *
 * Colócalo DENTRO del mismo contenedor que los nodos, encima de ellos y con el
 * tamaño del contenedor (`Modifier.fillMaxSize()` en un `Box`). Como las posiciones
 * se leen en tiempo de dibujo, el haz se recalcula solo al redimensionar, rotar,
 * plegar o cambiar de panel en una escena adaptativa.
 *
 * Valores por defecto tomados del tema Abellis: trazo `onSurfaceVariant` (--slate),
 * gradiente de oro (`tertiary`) a azul de marca (`primary`).
 */
@Composable
fun AnimatedBeam(
    anchors: BeamAnchors,
    from: Any,
    to: Any,
    modifier: Modifier = Modifier.fillMaxSize(),
    curvature: Dp = 0.dp,
    reverse: Boolean = false,
    pathColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    pathWidth: Dp = 2.dp,
    pathOpacity: Float = 0.2f,
    gradientStartColor: Color = MaterialTheme.colorScheme.tertiary,
    gradientStopColor: Color = MaterialTheme.colorScheme.primary,
    delayMillis: Int = 0,
    durationMillis: Int = 5_000,
    startOffset: DpOffset = DpOffset.Zero,
    endOffset: DpOffset = DpOffset.Zero,
    /** false = solo el trazo base (reduced motion). Decídelo desde la plataforma. */
    animate: Boolean = true,
) {
    val progress by rememberBeamProgress(animate, durationMillis, delayMillis)
    var origin by remember { mutableStateOf(Offset.Zero) }

    Canvas(
        modifier = modifier
            .clearAndSetSemantics { } // decorativo (aria-hidden)
            .onGloballyPositioned { origin = it.positionInRoot() },
    ) {
        val a = anchors.centers[from] ?: return@Canvas
        val b = anchors.centers[to] ?: return@Canvas

        val start = a - origin + Offset(startOffset.x.toPx(), startOffset.y.toPx())
        val end = b - origin + Offset(endOffset.x.toPx(), endOffset.y.toPx())

        // Curva cuadrática Q: control en (midX, startY - curvature). Se convierte a cúbica
        // equivalente para no depender del nombre de la API cuadrática según versión.
        val control = Offset((start.x + end.x) / 2f, start.y - curvature.toPx())
        val c1 = start + (control - start) * (2f / 3f)
        val c2 = end + (control - end) * (2f / 3f)

        val path = Path().apply {
            moveTo(start.x, start.y)
            cubicTo(c1.x, c1.y, c2.x, c2.y, end.x, end.y)
        }
        val stroke = Stroke(width = pathWidth.toPx(), cap = StrokeCap.Round)

        // Trazo base tenue
        drawPath(path = path, color = pathColor, alpha = pathOpacity, style = stroke)

        if (animate) {
            // Gradiente horizontal en coordenadas del lienzo (userSpaceOnUse), x1/x2 animados
            val t = progress
            val x1 = lerp(if (reverse) 0.9f else 0.1f, if (reverse) -0.1f else 1.1f, t) * size.width
            val x2 = lerp(if (reverse) 1f else 0f, if (reverse) 0f else 1f, t) * size.width

            val brush = Brush.linearGradient(
                0f to gradientStartColor.copy(alpha = 0f),
                0f to gradientStartColor,
                0.325f to gradientStopColor,
                1f to gradientStopColor.copy(alpha = 0f),
                start = Offset(x1, 0f),
                end = Offset(x2, 0f),
            )
            drawPath(path = path, brush = brush, style = stroke)
        }
    }
}

@Composable
private fun rememberBeamProgress(
    animate: Boolean,
    durationMillis: Int,
    delayMillis: Int,
): State<Float> {
    if (!animate) return remember { mutableStateOf(0f) }

    val transition = rememberInfiniteTransition(label = "beam")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = BeamEasing),
            repeatMode = RepeatMode.Restart,
            initialStartOffset = StartOffset(delayMillis), // equivale a begin="{delay}s"
        ),
        label = "beamProgress",
    )
}

// ---------------------------------------------------------------------------
// Mock: nodos de integración alrededor de un hub central (demo clásica de Magic UI)
// ---------------------------------------------------------------------------

private enum class BeamNodeId(val label: String) {
    Erp("ERP"), Rf("RF"), Api("API"),
    Print("PRT"), Scan("SCN"), Bi("BI"),
    Hub("WMS"),
}

@Composable
private fun BeamNode(
    anchors: BeamAnchors,
    id: BeamNodeId,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.surface)
            .border(1.dp, colors.outline, CircleShape)
            .beamAnchor(anchors, id),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = id.label,
            style = MaterialTheme.typography.labelMedium,
            color = if (id == BeamNodeId.Hub) colors.primary else colors.onSurface,
        )
    }
}

@Composable
private fun AnimatedBeamDemo(modifier: Modifier = Modifier) {
    val anchors = rememberBeamAnchors()
    val left = listOf(BeamNodeId.Erp, BeamNodeId.Rf, BeamNodeId.Api)
    val right = listOf(BeamNodeId.Print, BeamNodeId.Scan, BeamNodeId.Bi)
    // Curvaturas de la demo original: arriba +75, centro 0, abajo -75
    val curvatures = listOf(75.dp, 0.dp, (-75).dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(320.dp)
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                left.forEach { BeamNode(anchors, it) }
            }
            BeamNode(anchors, BeamNodeId.Hub, size = 64.dp)
            Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                right.forEach { BeamNode(anchors, it) }
            }
        }

        // Los haces van encima de los nodos y ocupan todo el contenedor
        left.forEachIndexed { i, id ->
            AnimatedBeam(
                anchors = anchors,
                from = id,
                to = BeamNodeId.Hub,
                curvature = curvatures[i],
                delayMillis = i * 400,
            )
        }
        right.forEachIndexed { i, id ->
            AnimatedBeam(
                anchors = anchors,
                from = id,
                to = BeamNodeId.Hub,
                curvature = curvatures[i],
                reverse = true,
                delayMillis = i * 400,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Previews
// ---------------------------------------------------------------------------

@Preview(name = "Compact · claro", widthDp = 360, heightDp = 320, showBackground = true)
@Composable
private fun AnimatedBeamCompactLightPreview() {
    AbellisTheme(darkTheme = false) { AnimatedBeamDemo() }
}

@Preview(name = "Expanded · claro", widthDp = 720, heightDp = 320, showBackground = true)
@Composable
private fun AnimatedBeamExpandedLightPreview() {
    AbellisTheme(darkTheme = false) { AnimatedBeamDemo() }
}

@Preview(name = "Compact · oscuro", widthDp = 360, heightDp = 320, showBackground = true)
@Composable
private fun AnimatedBeamCompactDarkPreview() {
    AbellisTheme(darkTheme = true) { AnimatedBeamDemo() }
}