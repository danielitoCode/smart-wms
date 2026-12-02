package com.tecnotactil.smartwms.infrastructure.theme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import org.jetbrains.compose.resources.Font
import smartwms.shared.generated.resources.Res
import smartwms.shared.generated.resources.allFontResources
import smartwms.shared.generated.resources.inter_medium
import smartwms.shared.generated.resources.inter_regular
import smartwms.shared.generated.resources.inter_semibold
import smartwms.shared.generated.resources.space_grotesk_bold
import smartwms.shared.generated.resources.space_grotesk_medium

@Composable
fun abellisTypography(): Typography {
    val disp = FontFamily(
        Font(Res.font.space_grotesk_medium, FontWeight.Medium),
        Font(Res.font.space_grotesk_bold, FontWeight.Bold),
    )
    val body = FontFamily(
        Font(Res.font.inter_regular, FontWeight.Normal),
        Font(Res.font.inter_medium, FontWeight.Medium),
        Font(Res.font.inter_semibold, FontWeight.SemiBold),
    )

    val base = Typography()
    return base.copy(
        headlineLarge = base.headlineLarge.copy(fontFamily = disp, letterSpacing = (-0.025).em),
        headlineMedium = base.headlineMedium.copy(fontFamily = disp, letterSpacing = (-0.025).em),
        titleLarge = base.titleLarge.copy(fontFamily = disp),
        titleMedium = base.titleMedium.copy(fontFamily = disp),
        bodyLarge = base.bodyLarge.copy(fontFamily = body),
        bodyMedium = base.bodyMedium.copy(fontFamily = body),
        bodySmall = base.bodySmall.copy(fontFamily = body),
        labelLarge = base.labelLarge.copy(fontFamily = body),
        labelMedium = base.labelMedium.copy(fontFamily = body),
        labelSmall = base.labelSmall.copy(fontFamily = body, letterSpacing = 0.12.em),
    )
}