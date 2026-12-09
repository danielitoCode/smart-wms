package com.tecnotactil.smartwms.infrastructure.components


import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.util.lerp
import com.tecnotactil.smartwms.infrastructure.theme.AbellisTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------
// Modelos de UI
// ---------------------------------------------------------------------------

@Immutable
data class FooterLink(val label: String, val url: String? = null)

@Immutable
data class FooterColumn(val title: String, val links: List<FooterLink>)

/** `pathData` es el path SVG (viewBox 24x24, relleno). */
@Immutable
data class FooterSocial(val label: String, val pathData: String, val url: String? = null)

@Immutable
data class SynaisFooterUi(
    val brand: String, // "synais."
    val brandDescription: String, // aria-label del logo
    val about: String,
    val newsletterTitle: String,
    val emailPlaceholder: String,
    val emailLabel: String,
    val subscribeLabel: String,
    val noteIdle: String,
    val noteDone: String,
    val errorInvalid: String,
    val errorFailed: String,
    val columns: List<FooterColumn>,
    val copyright: String,
    val legalLinks: List<FooterLink>,
    val socials: List<FooterSocial> = SynaisSocials,
)

/**
 * ⚠️ El `synais-footer.css` no venía en el material: estos colores son una suposición
 * (casi negro, crema y bordes tenues). Sustitúyelos por los reales.
 */
@Immutable
data class SynaisPalette(
    val background: Color = Color(0xFF0B0B0B), // el trazo del logo usa #0b0b0b
    val cream: Color = Color(0xFFF2EDE0),
    val error: Color = Color(0xFFFF8A7A),
) {
    val creamMuted: Color get() = cream.copy(alpha = 0.62f)
    val creamFaint: Color get() = cream.copy(alpha = 0.16f)
    val creamField: Color get() = cream.copy(alpha = 0.05f)
}

// Iconos sociales (paths exactos del Svelte)
val SynaisSocials: List<FooterSocial> = listOf(
    FooterSocial(
        "GitHub",
        "M12 2C6.48 2 2 6.58 2 12.23c0 4.52 2.87 8.35 6.84 9.7.5.1.68-.22.68-.49 0-.24-.01-.88-.01-1.73-2.78.62-3.37-1.37-3.37-1.37-.45-1.18-1.11-1.5-1.11-1.5-.91-.64.07-.62.07-.62 1 .07 1.53 1.06 1.53 1.06.9 1.56 2.34 1.11 2.91.85.09-.66.35-1.11.63-1.37-2.22-.26-4.56-1.14-4.56-5.07 0-1.12.39-2.04 1.03-2.76-.1-.26-.45-1.3.1-2.71 0 0 .84-.28 2.75 1.05A9.4 9.4 0 0 1 12 6.9c.85 0 1.7.12 2.5.34 1.91-1.33 2.75-1.05 2.75-1.05.55 1.41.2 2.45.1 2.71.64.72 1.03 1.64 1.03 2.76 0 3.94-2.34 4.81-4.57 5.06.36.32.68.94.68 1.9 0 1.37-.01 2.47-.01 2.81 0 .27.18.6.69.49A10.1 10.1 0 0 0 22 12.23C22 6.58 17.52 2 12 2Z",
    ),
    FooterSocial(
        "X",
        "M17.75 3h3.07l-6.7 7.66L22 21h-6.17l-4.83-6.32L5.47 21H2.4l7.17-8.2L2 3h6.33l4.37 5.78L17.75 3Zm-1.08 16.18h1.7L7.4 4.73H5.58l11.1 14.45Z",
    ),
    FooterSocial(
        "LinkedIn",
        "M20.45 20.45h-3.56v-5.57c0-1.33-.02-3.04-1.85-3.04-1.86 0-2.14 1.45-2.14 2.94v5.67H9.35V9h3.41v1.56h.05c.48-.9 1.64-1.85 3.37-1.85 3.6 0 4.27 2.37 4.27 5.46v6.28ZM5.34 7.43a2.06 2.06 0 1 1 0-4.13 2.06 2.06 0 0 1 0 4.13ZM7.12 20.45H3.56V9h3.56v11.45ZM22.22 0H1.77C.79 0 0 .77 0 1.73v20.54C0 23.23.79 24 1.77 24h20.45c.98 0 1.78-.77 1.78-1.73V1.73C24 .77 23.2 0 22.22 0Z",
    ),
    FooterSocial(
        "YouTube",
        "M23.5 6.2a3.02 3.02 0 0 0-2.12-2.14C19.5 3.55 12 3.55 12 3.55s-7.5 0-9.38.51A3.02 3.02 0 0 0 .5 6.2 31.6 31.6 0 0 0 0 12a31.6 31.6 0 0 0 .5 5.8 3.02 3.02 0 0 0 2.12 2.14c1.88.51 9.38.51 9.38.51s7.5 0 9.38-.51a3.02 3.02 0 0 0 2.12-2.14c.34-1.91.5-3.85.5-5.8s-.16-3.89-.5-5.8ZM9.6 15.57V8.43L15.82 12 9.6 15.57Z",
    ),
)

private val EmailRegex = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
private val FooterEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private enum class SubscribeStatus { Idle, Sending, Done }

// ---------------------------------------------------------------------------
// Entradas: sy__fade (opacidad + subida) con retardo, y letras del wordmark
// ---------------------------------------------------------------------------

@Composable
private fun rememberEntrance(delaySeconds: Float, durationMillis: Int, reducedMotion: Boolean): Animatable<Float, *> {
    val anim = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            anim.snapTo(1f)
        } else {
            anim.animateTo(1f, tween(durationMillis, (delaySeconds * 1000).toInt(), FooterEase))
        }
    }
    return anim
}

/** Aparece con opacidad y sube 16 dp (valores asumidos: no venía el CSS). */
private fun Modifier.fadeUp(progress: () -> Float): Modifier = graphicsLayer {
    val p = progress()
    alpha = p
    translationY = (1f - p) * 16.dp.toPx()
}

@Composable
private fun FadeUp(delaySeconds: Float, reducedMotion: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val entrance = rememberEntrance(delaySeconds, 700, reducedMotion)
    Box(modifier.fadeUp { entrance.value }) { content() }
}

// ---------------------------------------------------------------------------
// SynaisFooter
// ---------------------------------------------------------------------------

/**
 * Footer casi negro con wordmark gigante en crema. Layout según el ANCHO DEL CONTENEDOR:
 *  - < 600 dp: todo en una columna, enlaces en rejilla de 2 columnas
 *  - 600..899 dp: igual con más margen
 *  - ≥ 900 dp: marca y newsletter en fila; las 4 columnas de enlaces en una fila
 *
 * @param onSubscribe equivale a `onSubscribe` del Svelte; si lanza, se muestra `errorFailed`.
 *        Por defecto simula 900 ms de espera.
 * @param onLinkClick enlaces sin `url` (en el Svelte eran `#`); los que tienen `url`
 *        (mailto:, tel:, https:) se abren con el UriHandler de la plataforma.
 */
@Composable
fun SynaisFooter(
    ui: SynaisFooterUi,
    modifier: Modifier = Modifier,
    palette: SynaisPalette = SynaisPalette(),
    onSubscribe: suspend (String) -> Unit = { delay(900) },
    onLinkClick: (FooterLink) -> Unit = {},
    onBrandClick: () -> Unit = {},
    reducedMotion: Boolean = false,
) {
    val uriHandler = LocalUriHandler.current
    val openLink: (FooterLink) -> Unit = { link ->
        if (link.url != null) uriHandler.openUri(link.url) else onLinkClick(link)
    }
    val scope = rememberCoroutineScope()

    var email by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(SubscribeStatus.Idle) }

    // Tras "Done", vuelve a Idle a los 3,2 s
    LaunchedEffect(status) {
        if (status == SubscribeStatus.Done) {
            delay(3200)
            status = SubscribeStatus.Idle
        }
    }

    fun subscribe() {
        if (status == SubscribeStatus.Sending) return
        if (!EmailRegex.matches(email.trim())) {
            error = ui.errorInvalid
            return
        }
        error = ""
        status = SubscribeStatus.Sending
        scope.launch {
            try {
                onSubscribe(email.trim())
                status = SubscribeStatus.Done
                email = ""
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (failure: Throwable) {
                status = SubscribeStatus.Idle
                error = ui.errorFailed
            }
        }
    }

    BoxWithConstraints(modifier.fillMaxWidth().background(palette.background)) {
        val wide = maxWidth >= 900.dp
        val hPad = when {
            wide -> 56.dp
            maxWidth >= 600.dp -> 40.dp
            else -> 24.dp
        }

        Column(
            modifier = Modifier.padding(horizontal = hPad, vertical = if (wide) 64.dp else 40.dp),
            verticalArrangement = Arrangement.spacedBy(if (wide) 56.dp else 40.dp),
        ) {
            // --- Parte superior: marca + newsletter ---
            val brandBlock: @Composable (Modifier) -> Unit = { m ->
                FadeUp(0.05f, reducedMotion, m) {
                    BrandBlock(ui, palette, onBrandClick, openLink)
                }
            }
            val newsBlock: @Composable (Modifier) -> Unit = { m ->
                FadeUp(0.12f, reducedMotion, m) {
                    NewsletterBlock(
                        ui = ui,
                        palette = palette,
                        email = email,
                        onEmailChange = {
                            email = it
                            if (error.isNotEmpty()) error = ""
                        },
                        error = error,
                        status = status,
                        onSubmit = ::subscribe,
                    )
                }
            }
            if (wide) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    brandBlock(Modifier.widthIn(max = 360.dp))
                    newsBlock(Modifier.widthIn(max = 460.dp).fillMaxWidth(0.5f))
                }
            } else {
                brandBlock(Modifier)
                newsBlock(Modifier)
            }

            // --- Columnas de enlaces (4 en fila; 2 × 2 en pantallas estrechas) ---
            val columnBlock: @Composable (Int, FooterColumn, Modifier) -> Unit = { index, column, m ->
                LinkColumn(column, index, palette, reducedMotion, openLink, m)
            }
            if (wide) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                    ui.columns.forEachIndexed { i, c -> columnBlock(i, c, Modifier.weight(1f)) }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(32.dp)) {
                    ui.columns.withIndex().chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                            pair.forEach { (i, c) -> columnBlock(i, c, Modifier.weight(1f)) }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // --- Letra pequeña ---
            FadeUp(0.8f, reducedMotion) {
                if (wide) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FineText(ui.copyright, palette)
                        LegalLinks(ui.legalLinks, palette, openLink)
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        FineText(ui.copyright, palette)
                        LegalLinks(ui.legalLinks, palette, openLink)
                    }
                }
            }

            // --- Wordmark gigante ---
            Wordmark(text = ui.brand, palette = palette, reducedMotion = reducedMotion)
        }
    }
}

// ---------------------------------------------------------------------------
// Estilos
// ---------------------------------------------------------------------------

@Composable
private fun bodyText(size: Float, weight: FontWeight = FontWeight.Normal): TextStyle =
    MaterialTheme.typography.bodyMedium.copy(
        fontSize = size.sp,
        lineHeight = (size * 1.5f).sp,
        fontWeight = weight,
    )

@Composable
private fun FineText(text: String, palette: SynaisPalette) {
    Text(text, style = bodyText(12.5f), color = palette.creamMuted)
}

// ---------------------------------------------------------------------------
// Marca, redes y descripción
// ---------------------------------------------------------------------------

@Composable
private fun BrandBlock(
    ui: SynaisFooterUi,
    palette: SynaisPalette,
    onBrandClick: () -> Unit,
    openLink: (FooterLink) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(role = Role.Button, onClick = onBrandClick)
                .semantics { contentDescription = ui.brandDescription },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LogoMark(palette)
            Text(
                text = ui.brand,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
                color = palette.cream,
            )
        }
        Text(
            text = ui.about,
            style = bodyText(14f),
            color = palette.creamMuted,
            modifier = Modifier.widthIn(max = 340.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ui.socials.forEach { social ->
                SocialButton(social, palette) { openLink(FooterLink(social.label, social.url)) }
            }
        }
    }
}

@Composable
private fun LogoMark(palette: SynaisPalette) {
    val strokePath = remember {
        PathParser()
            .parsePathString("M15.6 8.6c-.7-1-1.9-1.6-3.4-1.6-2 0-3.4 1-3.4 2.5 0 3.2 7.2 1.7 7.2 5 0 1.6-1.6 2.6-3.7 2.6-1.6 0-2.9-.6-3.7-1.8")
            .toPath()
    }
    Canvas(Modifier.size(28.dp)) {
        val s = size.width / 24f
        withTransform({ scale(s, s, pivot = Offset.Zero) }) {
            drawRoundRect(palette.cream, size = androidx.compose.ui.geometry.Size(24f, 24f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f))
            drawPath(strokePath, palette.background, style = Stroke(2.1f, cap = StrokeCap.Round))
        }
    }
}

@Composable
private fun SocialButton(social: FooterSocial, palette: SynaisPalette, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val path = remember(social.pathData) { PathParser().parsePathString(social.pathData).toPath() }

    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (hovered) palette.cream.copy(alpha = 0.12f) else Color.Transparent)
            .border(1.dp, palette.creamFaint, CircleShape)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = social.label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(16.dp)) {
            val s = size.width / 24f
            withTransform({ scale(s, s, pivot = Offset.Zero) }) {
                drawPath(path, if (hovered) palette.cream else palette.creamMuted)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Newsletter: validación, estados idle / sending / done
// ---------------------------------------------------------------------------

@Composable
private fun NewsletterBlock(
    ui: SynaisFooterUi,
    palette: SynaisPalette,
    email: String,
    onEmailChange: (String) -> Unit,
    error: String,
    status: SubscribeStatus,
    onSubmit: () -> Unit,
) {
    val invalid = error.isNotEmpty()
    val fieldShape = RoundedCornerShape(999.dp)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = ui.newsletterTitle,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Medium),
            color = palette.cream,
            modifier = Modifier.semantics { heading() },
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(fieldShape)
                .background(palette.creamField)
                .border(1.dp, if (invalid) palette.error else palette.creamFaint, fieldShape)
                .padding(start = 20.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicTextField(
                value = email,
                onValueChange = onEmailChange,
                singleLine = true,
                textStyle = bodyText(15f).copy(color = palette.cream),
                cursorBrush = SolidColor(palette.cream),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSubmit() }),
                modifier = Modifier
                    .weight(1f)
                    .semantics {
                        contentDescription = ui.emailLabel
                        if (invalid) this.error(error)
                    },
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (email.isEmpty()) {
                            Text(ui.emailPlaceholder, style = bodyText(15f), color = palette.cream.copy(alpha = 0.45f))
                        }
                        inner()
                    }
                },
            )
            SubmitButton(status, palette, ui.subscribeLabel, onSubmit)
        }

        // role="status" aria-live="polite": el mensaje cambia entre nota, éxito y error
        Text(
            text = when {
                invalid -> error
                status == SubscribeStatus.Done -> ui.noteDone
                else -> ui.noteIdle
            },
            style = bodyText(13f),
            color = if (invalid) palette.error else palette.creamMuted,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun SubmitButton(status: SubscribeStatus, palette: SynaisPalette, label: String, onClick: () -> Unit) {
    val enabled = status != SubscribeStatus.Sending

    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(palette.cream)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        // Equivale a {#key status}: el icono se reemplaza con una pequeña transición
        AnimatedContent(
            targetState = status,
            transitionSpec = {
                (fadeIn(tween(200)) + scaleIn(tween(200), initialScale = 0.6f)) togetherWith fadeOut(tween(120))
            },
            label = "subscribeIcon",
        ) { current ->
            SubmitIcon(current, palette.background)
        }
    }
}

@Composable
private fun SubmitIcon(status: SubscribeStatus, color: Color) {
    val spin by rememberInfiniteTransition(label = "spin").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "spinAngle",
    )
    val paths = remember {
        mapOf(
            SubscribeStatus.Idle to PathParser().parsePathString("M5 12h13m-5-5 5 5-5 5").toPath(),
            SubscribeStatus.Sending to PathParser().parsePathString("M12 4a8 8 0 1 0 8 8").toPath(),
            SubscribeStatus.Done to PathParser().parsePathString("m5 12.5 4.5 4.5L19 7.5").toPath(),
        )
    }
    Canvas(Modifier.size(18.dp)) {
        val s = size.width / 24f
        withTransform({ scale(s, s, pivot = Offset.Zero) }) {
            val stroke = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            if (status == SubscribeStatus.Sending) {
                rotate(spin, pivot = Offset(12f, 12f)) { drawPath(paths.getValue(status), color, style = stroke) }
            } else {
                drawPath(paths.getValue(status), color, style = stroke)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Columnas de enlaces y letra pequeña
// ---------------------------------------------------------------------------

@Composable
private fun LinkColumn(
    column: FooterColumn,
    columnIndex: Int,
    palette: SynaisPalette,
    reducedMotion: Boolean,
    openLink: (FooterLink) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Retardos: encabezado 0.29 + ci·0.07 s; enlaces 0.36 + ci·0.07 + li·0.035 s
        FadeUp(0.29f + columnIndex * 0.07f, reducedMotion) {
            Text(
                text = column.title,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                color = palette.cream,
                modifier = Modifier.semantics { heading() },
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            column.links.forEachIndexed { linkIndex, link ->
                FadeUp(0.36f + columnIndex * 0.07f + linkIndex * 0.035f, reducedMotion) {
                    FooterLinkText(link, palette, openLink)
                }
            }
        }
    }
}

@Composable
private fun FooterLinkText(link: FooterLink, palette: SynaisPalette, openLink: (FooterLink) -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Text(
        text = link.label,
        style = bodyText(14f),
        color = if (hovered) palette.cream else palette.creamMuted,
        textDecoration = if (hovered) TextDecoration.Underline else TextDecoration.None,
        modifier = Modifier
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button) { openLink(link) }
            .heightIn(min = 24.dp),
    )
}

@Composable
private fun LegalLinks(links: List<FooterLink>, palette: SynaisPalette, openLink: (FooterLink) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        links.forEach { link -> FooterLinkText(link, palette, openLink) }
    }
}

// ---------------------------------------------------------------------------
// Wordmark gigante: ocupa todo el ancho; las letras suben desde abajo, escalonadas
// ---------------------------------------------------------------------------

@Composable
private fun Wordmark(text: String, palette: SynaisPalette, reducedMotion: Boolean) {
    val measurer = rememberTextMeasurer()
    val family = MaterialTheme.typography.headlineLarge.fontFamily

    BoxWithConstraints(Modifier.fillMaxWidth().clearAndSetSemantics { }) {
        val density = LocalDensity.current
        val reference = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 100.sp,
            letterSpacing = (-0.04).em,
        )
        // Se mide a 100 sp y se escala para que la palabra ocupe exactamente el ancho disponible
        val measuredPx = remember(text, family) { measurer.measure(text, reference).size.width.coerceAtLeast(1) }
        val availablePx = with(density) { maxWidth.toPx() }
        val fontSize = (100f * availablePx / measuredPx).coerceAtMost(400f)
        val style = reference.copy(fontSize = fontSize.sp, lineHeight = fontSize.sp)

        Row(Modifier.clipToBounds()) {
            text.forEachIndexed { index, ch ->
                // Valores asumidos: 0.5 s + 0.06 s por letra, 0.9 s de duración
                val entrance = rememberEntrance(0.5f + index * 0.06f, 900, reducedMotion)
                Text(
                    text = ch.toString(),
                    style = style,
                    color = palette.cream,
                    softWrap = false,
                    modifier = Modifier.graphicsLayer {
                        translationY = (1f - entrance.value) * size.height
                    },
                )
            }
        }
    }
}


// ---------------------------------------------------------------------------
// Datos mock (textos del bloque original)
// ---------------------------------------------------------------------------

private fun links(vararg labels: String) = labels.map { FooterLink(it) }

internal val SynaisFooterMock = SynaisFooterUi(
    brand = "synais.",
    brandDescription = "Synais home",
    about = "Empower finance teams with AI-driven insights, automated reporting, and smarter " +
            "decision-making.",
    newsletterTitle = "Stay Ahead in Finance",
    emailPlaceholder = "Enter your email",
    emailLabel = "Email address",
    subscribeLabel = "Subscribe",
    noteIdle = "Get the latest finance insights, AI trends, and product updates delivered to your inbox.",
    noteDone = "You're in. Look out for the first issue.",
    errorInvalid = "Enter a valid email",
    errorFailed = "Something went wrong, try again",
    columns = listOf(
        FooterColumn(
            "Company",
            links("Platform", "About", "Features", "Pricing", "Careers", "Help"),
        ),
        FooterColumn(
            "Solutions",
            links(
                "Financial Planning", "Budget Management", "Cash Flow Forecasting",
                "Financial Reporting", "Variance Analysis", "Executive Dashboards",
            ),
        ),
        FooterColumn(
            "Resources",
            links(
                "Blog", "AI for Finance Guide", "Case Studies",
                "Knowledge Base", "API Documentation", "Product Updates",
            ),
        ),
        FooterColumn(
            "Contact",
            listOf(
                FooterLink("hello@synais.ai", "mailto:hello@synais.ai"),
                FooterLink("+62 21 5555 8888", "tel:+622155558888"),
                FooterLink("Surabaya, Indonesia"),
            ),
        ),
    ),
    copyright = "© 2026 Synais. All rights reserved.",
    legalLinks = links("Terms & Conditions", "Privacy Policy"),
)

/** El footer es oscuro con su propia paleta; AbellisTheme solo aporta la tipografía. */
@Composable
private fun SynaisFooterPreviewHost(reducedMotion: Boolean) {
    AbellisTheme(darkTheme = true) {
        SynaisFooter(
            ui = SynaisFooterMock,
            reducedMotion = reducedMotion,
        )
    }
}

// ---------------------------------------------------------------------------
// Previews estáticas (estado final): un ancho por layout
// ---------------------------------------------------------------------------

@Preview(name = "Compact · 390", widthDp = 390, heightDp = 1700, showBackground = true)
@Composable
private fun SynaisFooterCompactPreview() = SynaisFooterPreviewHost(reducedMotion = true)

@Preview(name = "Medium · 720", widthDp = 720, heightDp = 1350, showBackground = true)
@Composable
private fun SynaisFooterMediumPreview() = SynaisFooterPreviewHost(reducedMotion = true)

@Preview(name = "Wide · 1280", widthDp = 1280, heightDp = 1000, showBackground = true)
@Composable
private fun SynaisFooterWidePreview() = SynaisFooterPreviewHost(reducedMotion = true)

// ---------------------------------------------------------------------------
// Interactiva: entradas escalonadas, letras del wordmark y newsletter
// (email inválido → error; email válido → enviando → hecho → vuelve a reposo).
// Usa el modo interactivo del IDE o ejecútala en un dispositivo.
// ---------------------------------------------------------------------------

@Preview(name = "Interactivo · wide animado", widthDp = 1280, heightDp = 1000, showBackground = true)
@Composable
private fun SynaisFooterAnimatedPreview() = SynaisFooterPreviewHost(reducedMotion = false)

@Preview(name = "Interactivo · compact animado", widthDp = 390, heightDp = 1700, showBackground = true)
@Composable
private fun SynaisFooterCompactAnimatedPreview() = SynaisFooterPreviewHost(reducedMotion = false)
