package com.tecnotactil.smartwms.infrastructure.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.tecnotactil.smartwms.infrastructure.theme.AbellisTheme
import kotlinx.coroutines.isActive

// ---------------------------------------------------------------------------
// Modelos de UI (equivalen a los tipos del bloque Svelte)
// ---------------------------------------------------------------------------

@Immutable
data class AboutImage(val url: String, val alt: String)

@Immutable
data class AboutBreakout(
    val title: String,
    val description: String,
    val buttonText: String? = null,
)

@Immutable
data class AboutAchievement(val label: String, val value: String)

@Immutable
data class AboutContentSection(val title: String, val content: String)

@Immutable
data class About3Ui(
    val title: String,
    val description: String? = null,
    val mainImage: AboutImage,
    val secondaryImage: AboutImage,
    val breakout: AboutBreakout,
    val companiesTitle: String? = null,
    val companies: List<AboutImage> = emptyList(),
    val achievementsTitle: String,
    val achievementsDescription: String? = null,
    val achievements: List<AboutAchievement> = emptyList(),
    val contentSections: List<AboutContentSection> = emptyList(),
)

// ---------------------------------------------------------------------------
// Tamaño según el ANCHO DEL CONTENEDOR (no de la ventana): así funciona igual
// a pantalla completa que dentro de un panel de una escena adaptativa de Nav3.
// Puntos de corte de Material: compact < 600dp, medium < 840dp, expanded >= 840dp.
// ---------------------------------------------------------------------------

private enum class AboutSize { Compact, Medium, Expanded }

private fun aboutSizeFor(width: Dp): AboutSize = when {
    width < 600.dp -> AboutSize.Compact
    width < 840.dp -> AboutSize.Medium
    else -> AboutSize.Expanded
}

private val SectionGap = 20.dp
private val ContainerMaxWidth = 1120.dp

/**
 * About3: bloque "About" (imagen + breakout, marquee de logos, logros y secciones de contenido).
 *
 * No hace scroll por sí mismo: colócalo dentro de un contenedor con scroll vertical
 * (`Column(Modifier.verticalScroll(...))` o un ítem de `LazyColumn`).
 */
@Composable
fun About3(
    state: About3Ui,
    onBreakoutClick: () -> Unit,
    modifier: Modifier = Modifier,
    breakoutLogo: (@Composable () -> Unit)? = null,
    animateMarquee: Boolean = true,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val size = aboutSizeFor(maxWidth)

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = ContainerMaxWidth)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 56.dp),
        ) {
            AboutIntro(state.title, state.description, size)

            Spacer(Modifier.height(44.dp))

            AboutHero(
                state = state,
                size = size,
                onBreakoutClick = onBreakoutClick,
                breakoutLogo = breakoutLogo,
            )

            if (state.companies.isNotEmpty()) {
                Spacer(Modifier.height(48.dp))
                AboutLogos(
                    title = state.companiesTitle,
                    companies = state.companies,
                    animate = animateMarquee,
                    size = size,
                )
                Spacer(Modifier.height(32.dp))
            } else {
                Spacer(Modifier.height(SectionGap))
            }

            AboutStats(
                title = state.achievementsTitle,
                description = state.achievementsDescription,
                items = state.achievements,
                size = size,
            )

            if (state.contentSections.isNotEmpty()) {
                Spacer(Modifier.height(56.dp))
                AboutContent(state.contentSections, size)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Intro
// ---------------------------------------------------------------------------

@Composable
private fun AboutIntro(title: String, description: String?, size: AboutSize) {
    val titleStyle = if (size == AboutSize.Expanded) {
        MaterialTheme.typography.headlineLarge.copy(fontSize = 48.sp, lineHeight = 52.sp)
    } else {
        MaterialTheme.typography.headlineLarge
    }

    Column(
        modifier = Modifier.widthIn(max = 672.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = title,
            style = titleStyle,
            color = MaterialTheme.colorScheme.onPrimaryContainer, // --head-ink
            modifier = Modifier.semantics { heading() },
        )
        if (description != null) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant, // --slate
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Hero: imagen principal + breakout + imagen secundaria
// ---------------------------------------------------------------------------

@Composable
private fun AboutHero(
    state: About3Ui,
    size: AboutSize,
    onBreakoutClick: () -> Unit,
    breakoutLogo: (@Composable () -> Unit)?,
) {
    when (size) {
        // 2fr | 1fr (columna lateral con breakout + imagen secundaria)
        AboutSize.Expanded -> Row(
            modifier = Modifier.fillMaxWidth().height(560.dp),
            horizontalArrangement = Arrangement.spacedBy(SectionGap),
        ) {
            AboutPhoto(state.mainImage, Modifier.weight(2f).fillMaxHeight())
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(SectionGap),
            ) {
                BreakoutCard(state.breakout, onBreakoutClick, breakoutLogo, Modifier.fillMaxWidth())
                AboutPhoto(state.secondaryImage, Modifier.fillMaxWidth().weight(1f))
            }
        }

        // Principal arriba; breakout e imagen secundaria en fila
        AboutSize.Medium -> Column(verticalArrangement = Arrangement.spacedBy(SectionGap)) {
            AboutPhoto(state.mainImage, Modifier.fillMaxWidth().aspectRatio(900f / 620f))
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(SectionGap),
            ) {
                BreakoutCard(
                    state.breakout, onBreakoutClick, breakoutLogo,
                    Modifier.weight(1f).fillMaxHeight(),
                )
                AboutPhoto(
                    state.secondaryImage,
                    Modifier.weight(1f).fillMaxHeight().heightIn(min = 192.dp),
                )
            }
        }

        // Todo apilado
        AboutSize.Compact -> Column(verticalArrangement = Arrangement.spacedBy(SectionGap)) {
            AboutPhoto(state.mainImage, Modifier.fillMaxWidth().aspectRatio(900f / 620f))
            BreakoutCard(state.breakout, onBreakoutClick, breakoutLogo, Modifier.fillMaxWidth())
            AboutPhoto(state.secondaryImage, Modifier.fillMaxWidth().aspectRatio(16f / 10f))
        }
    }
}

@Composable
private fun AboutPhoto(image: AboutImage, modifier: Modifier = Modifier) {
    val shape = MaterialTheme.shapes.large // 16dp = --radius-card
    AsyncImage(
        model = image.url,
        contentDescription = image.alt,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh) // placeholder mientras carga
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f), shape),
    )
}

@Composable
private fun BreakoutCard(
    breakout: AboutBreakout,
    onClick: () -> Unit,
    logo: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.large

    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.surfaceContainerLow)
            .border(1.dp, colors.outline.copy(alpha = 0.8f), shape)
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        logo?.invoke()

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = breakout.title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.onPrimaryContainer,
            )
            Text(
                text = breakout.description,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }

        if (breakout.buttonText != null) {
            OutlinedButton(
                onClick = onClick,
                shape = CircleShape, // pill, como .ab3-btn
                border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f)),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(breakout.buttonText, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Marquee de logos
// ---------------------------------------------------------------------------

@Composable
private fun AboutLogos(
    title: String?,
    companies: List<AboutImage>,
    animate: Boolean,
    size: AboutSize,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (title != null) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall, // incluye el tracking de --tracking-label
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        LogoMarquee(
            logos = companies,
            animate = animate,
            logoHeight = if (size == AboutSize.Compact) 28.dp else 32.dp,
        )
    }
}

/**
 * Marquee infinito: LazyRow con un número "infinito" de ítems que se repiten por módulo,
 * desplazado automáticamente cuadro a cuadro. Compatible con KMP (sin APIs de plataforma).
 */
@Composable
private fun LogoMarquee(
    logos: List<AboutImage>,
    animate: Boolean,
    logoHeight: Dp,
    modifier: Modifier = Modifier,
    speed: Dp = 36.dp, // dp por segundo
) {
    val listState = rememberLazyListState()
    val speedPx = with(LocalDensity.current) { speed.toPx() }
    val grayscale = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }

    LaunchedEffect(animate, logos.size, speedPx) {
        if (!animate || logos.isEmpty()) return@LaunchedEffect
        var last = androidx.compose.runtime.withFrameNanos { it }
        while (isActive) {
            val now = androidx.compose.runtime.withFrameNanos { it }
            val dt = (now - last) / 1_000_000_000f
            last = now
            listState.scrollBy(speedPx * dt)
        }
    }

    LazyRow(
        state = listState,
        userScrollEnabled = false,
        modifier = modifier.fillMaxWidth(),
    ) {
        items(count = Int.MAX_VALUE) { index ->
            val logo = logos[index % logos.size]
            AsyncImage(
                model = logo.url,
                contentDescription = logo.alt,
                contentScale = ContentScale.Fit,
                colorFilter = grayscale,
                modifier = Modifier
                    .padding(horizontal = 32.dp)
                    .size(width = 100.dp, height = logoHeight)
                    .alpha(0.7f),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Logros
// ---------------------------------------------------------------------------

@Composable
private fun AboutStats(
    title: String,
    description: String?,
    items: List<AboutAchievement>,
    size: AboutSize,
) {
    val colors = MaterialTheme.colorScheme
    val compact = size == AboutSize.Compact
    val shape = MaterialTheme.shapes.large
    val align = if (compact) Alignment.CenterHorizontally else Alignment.Start

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainerLow)
            .border(1.dp, colors.outline.copy(alpha = 0.8f), shape)
            .padding(if (compact) 24.dp else 44.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = align,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = if (compact) {
                    MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp, lineHeight = 30.sp)
                } else {
                    MaterialTheme.typography.headlineMedium
                },
                color = colors.onPrimaryContainer,
                textAlign = if (compact) TextAlign.Center else TextAlign.Start,
                modifier = Modifier.semantics { heading() },
            )
            if (description != null) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    textAlign = if (compact) TextAlign.Center else TextAlign.Start,
                    modifier = Modifier.widthIn(max = 512.dp),
                )
            }
        }

        Spacer(Modifier.height(32.dp))

        if (compact) {
            // 2 columnas
            Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                items.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        pair.forEach { item ->
                            StatItem(item, Alignment.CenterHorizontally, Modifier.weight(1f))
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                items.forEach { item -> StatItem(item, Alignment.Start) }
            }
        }
    }
}

@Composable
private fun StatItem(
    item: AboutAchievement,
    align: Alignment.Horizontal,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = align,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = item.value,
            style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = item.label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// ---------------------------------------------------------------------------
// Secciones de contenido
// ---------------------------------------------------------------------------

@Composable
private fun AboutContent(sections: List<AboutContentSection>, size: AboutSize) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        if (size == AboutSize.Compact) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(40.dp),
            ) {
                sections.forEach { ContentColumn(it) }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 896.dp),
                horizontalArrangement = Arrangement.spacedBy(56.dp),
            ) {
                sections.forEach { ContentColumn(it, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ContentColumn(section: AboutContentSection, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = section.title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.semantics { heading() },
        )
        // Los saltos de línea ("\n\n") se respetan tal cual, como white-space: pre-line
        Text(
            text = section.content,
            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// ---------------------------------------------------------------------------
// Datos mock (mismos textos por defecto del bloque Svelte)
// ---------------------------------------------------------------------------

internal val About3Mock = About3Ui(
    title = "Sobre Smart WMS",
    description = "Plataforma WMS moderna para operaciones multi-almacén: recepción, putaway, " +
            "picking, packing y expedición en un solo flujo, con arquitectura limpia y continuidad " +
            "funcional respecto a la experiencia operativa acumulada.",
    mainImage = AboutImage(
        url = "https://images.unsplash.com/photo-1586528116311-ad8dd3c8310d?w=1200&h=900&fit=crop",
        alt = "Nave de almacén",
    ),
    secondaryImage = AboutImage(
        url = "https://images.unsplash.com/photo-1553413077-190dd305871c?w=800&h=1000&fit=crop",
        alt = "Operario con escáner",
    ),
    breakout = AboutBreakout(
        title = "Núcleo operativo multi-almacén",
        description = "Herramientas reales de piso: olas de picking, conteos cíclicos y " +
                "contexto de almacén en cada petición.",
        buttonText = "Ver el producto",
    ),
    companiesTitle = "Confianza operativa",
    companies = listOf("Arc", "Descript", "Mercury", "Ramp", "Retool", "Watershed")
        .mapIndexed { i, name ->
            AboutImage(
                url = "https://deifkwefumgah.cloudfront.net/shadcnblocks/block/logos/company/" +
                        "fictional-company-logo-${i + 1}.svg",
                alt = name,
            )
        },
    achievementsTitle = "Resultados que importan en el piso",
    achievementsDescription = "Métricas orientadas a consistencia de inventario, velocidad de " +
            "ola y control multi-nave.",
    achievements = listOf(
        AboutAchievement(label = "Almacenes activos", value = "3+"),
        AboutAchievement(label = "Flujos operativos", value = "12"),
        AboutAchievement(label = "Precisión inventario", value = "99%"),
        AboutAchievement(label = "Módulos núcleo", value = "24"),
    ),
    contentSections = listOf(
        AboutContentSection(
            title = "Nuestra visión",
            content = "Durante años, el software de almacén ha sido o demasiado rígido o " +
                    "demasiado genérico. Smart WMS arranca de procesos reales — recepción, " +
                    "ubicación, olas, empaque y despacho — y los organiza en una arquitectura que " +
                    "el equipo puede comprender y evolucionar.\n\n" +
                    "No buscamos una traducción visual de pantallas heredadas: buscamos " +
                    "continuidad funcional con una implementación frontend moderna.\n\n" +
                    "El objetivo es que cada módulo se pueda desarrollar, probar y mantener sin " +
                    "arrastrar dependencias innecesarias del pasado.",
        ),
        AboutContentSection(
            title = "Cómo construimos",
            content = "Aprovechamos el conocimiento operativo acumulado en sistemas WMS de " +
                    "referencia y lo reimplementamos con contratos claros, capas separadas y " +
                    "pruebas paralelas al código.\n\n" +
                    "El backend existente permanece como fuente de verdad durante la migración: " +
                    "respetamos endpoints y reglas de negocio, documentamos gaps y evitamos tocar " +
                    "el servidor sin acuerdo.\n\n" +
                    "El resultado es una plataforma comercializable, mantenible por nuestro equipo " +
                    "y alineada a la identidad Abellis.",
        ),
    ),
)

// ---------------------------------------------------------------------------
// Host del preview
// ---------------------------------------------------------------------------

/**
 * Las previews del IDE no cargan imágenes de red, así que sustituimos Coil por un
 * bloque de color sólido. En runtime real no se usa.
 */
@OptIn(ExperimentalCoilApi::class)
@Composable
private fun About3PreviewHost(darkTheme: Boolean) {
    val imageHandler = remember {
        AsyncImagePreviewHandler { ColorImage(Color(0xFF8FB4DA).toArgb()) }
    }

    CompositionLocalProvider(LocalAsyncImagePreviewHandler provides imageHandler) {
        AbellisTheme(darkTheme = darkTheme) {
            Box(Modifier.verticalScroll(rememberScrollState())) {
                About3(
                    state = About3Mock,
                    onBreakoutClick = {},
                    breakoutLogo = {
                        // Stand-in del logo de marca (SVG real vía painterResource)
                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.tertiary),
                        )
                    },
                    animateMarquee = false, // preview estático
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Previews: un ancho por cada tamaño adaptativo + modo oscuro
// ---------------------------------------------------------------------------

@Preview(name = "Compact · claro", widthDp = 400, heightDp = 1800, showBackground = true)
@Composable
private fun About3CompactLightPreview() = About3PreviewHost(darkTheme = false)

@Preview(name = "Medium · claro", widthDp = 720, heightDp = 1600, showBackground = true)
@Composable
private fun About3MediumLightPreview() = About3PreviewHost(darkTheme = false)

@Preview(name = "Expanded · claro", widthDp = 1100, heightDp = 1500, showBackground = true)
@Composable
private fun About3ExpandedLightPreview() = About3PreviewHost(darkTheme = false)

@Preview(name = "Compact · oscuro", widthDp = 400, heightDp = 1800, showBackground = true)
@Composable
private fun About3CompactDarkPreview() = About3PreviewHost(darkTheme = true)

@Preview(name = "Expanded · oscuro", widthDp = 1100, heightDp = 1500, showBackground = true)
@Composable
private fun About3ExpandedDarkPreview() = About3PreviewHost(darkTheme = true)