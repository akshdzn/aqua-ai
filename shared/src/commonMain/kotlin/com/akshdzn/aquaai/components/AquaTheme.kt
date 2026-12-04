package com.akshdzn.aquaai.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import aquaai.shared.generated.resources.AlloVariable
import aquaai.shared.generated.resources.Res
import org.jetbrains.compose.resources.Font

/**
 * iOS 26 Liquid Glass inspired semantic color palette for AquaAI.
 */
@Immutable
data class AquaColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val pillFill: Color,
    val fillTertiary: Color,
    val separator: Color,
    val label: Color,
    val secondaryLabel: Color,
    val tertiaryLabel: Color,
    val accent: Color,
    val systemGreen: Color,
    val userBubble: Color,
    val userBubbleText: Color,
    val segmentedThumb: Color,
    val glassTop: Color,
    val glassBottom: Color,
    val glassSheen: Color,
)

val LightAquaColors = AquaColors(
    isDark = false,
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFF5F5F7),
    pillFill = Color(0xFFE9E9E9),
    fillTertiary = Color(0x14767680),
    separator = Color(0x183C3C43),
    label = Color(0xFF000000),
    secondaryLabel = Color(0x8A000000),
    tertiaryLabel = Color(0x52000000),
    accent = Color(0xFF007AFF),
    systemGreen = Color(0xFF34C759),
    userBubble = Color(0xFFE9E9E9),
    userBubbleText = Color(0xFF000000),
    segmentedThumb = Color(0xFFFFFFFF),
    glassTop = Color(0xFFFFFFFF),
    glassBottom = Color(0xFFE9E9EC),
    glassSheen = Color(0x99AEAEAE),
)

val DarkAquaColors = AquaColors(
    isDark = true,
    background = Color(0xFF000000),
    surface = Color(0xFF161618),
    pillFill = Color(0xFF232326),
    fillTertiary = Color(0x2E767680),
    separator = Color(0x33545458),
    label = Color(0xFFFFFFFF),
    secondaryLabel = Color(0x99EBEBF5),
    tertiaryLabel = Color(0x52EBEBF5),
    accent = Color(0xFF0A84FF),
    systemGreen = Color(0xFF30D158),
    userBubble = Color(0xFF262629),
    userBubbleText = Color(0xFFFFFFFF),
    segmentedThumb = Color(0xFF3A3A3C),
    glassTop = Color(0xFF2C2C30),
    glassBottom = Color(0xFF1B1B1E),
    glassSheen = Color(0x4DFFFFFF),
)

val LocalAquaColors = staticCompositionLocalOf { LightAquaColors }
val LocalAquaFontFamily = staticCompositionLocalOf<FontFamily> { FontFamily.Default }

object AquaTheme {
    val colors: AquaColors
        @Composable
        get() = LocalAquaColors.current

    val fontFamily: FontFamily
        @Composable
        get() = LocalAquaFontFamily.current
}

@OptIn(ExperimentalTextApi::class)
@Composable
private fun rememberAlloFontFamily(): FontFamily {
    val regular = Font(
        resource = Res.font.AlloVariable,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    )
    val medium = Font(
        resource = Res.font.AlloVariable,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    )
    val semiBold = Font(
        resource = Res.font.AlloVariable,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    )
    val bold = Font(
        resource = Res.font.AlloVariable,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    )
    return remember(regular, medium, semiBold, bold) {
        FontFamily(regular, medium, semiBold, bold)
    }
}

@Composable
fun AquaTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkAquaColors else LightAquaColors
    val fontFamily = rememberAlloFontFamily()
    val baseTextStyle = LocalTextStyle.current.copy(fontFamily = fontFamily)

    CompositionLocalProvider(
        LocalAquaColors provides colors,
        LocalAquaFontFamily provides fontFamily,
        LocalTextStyle provides baseTextStyle,
        content = content,
    )
}

/**
 * Subtle hairline separator for grouped rows.
 */
@Composable
fun AquaDivider(
    modifier: Modifier = Modifier,
    startIndent: Dp = 0.dp,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = startIndent)
            .height(0.5.dp)
            .background(AquaTheme.colors.separator)
    )
}

/**
 * Borderless iOS-style grouped container with soft surface fill.
 */
@Composable
fun AquaGroupedSection(
    modifier: Modifier = Modifier,
    header: String? = null,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = AquaTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        if (header != null) {
            Text(
                text = header,
                color = colors.secondaryLabel,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(colors.surface),
            content = content,
        )
        if (footer != null) {
            Text(
                text = footer,
                color = colors.tertiaryLabel,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            )
        }
    }
}
