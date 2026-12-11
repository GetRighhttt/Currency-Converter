package com.stefanbayne.currencyconverter

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Supplies the calculator palette, type and dimensions to both the screen and the picker.
 * Text sizes use sp so they follow the Android font scale.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
@Composable
internal fun ConverterTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) darkPalette else lightPalette,
        typography = converterTypography,
        content = content
    )
}

internal object ConverterLayout {
    val maxContentWidth = 520.dp
    val pageInset = 24.dp
    val sectionGap = 22.dp
    val cardInset = 20.dp
    val cardCorner = 28.dp
    val fieldCorner = 12.dp
    val controlCorner = 20.dp
    val labelGap = 3.dp
    val controlGap = 10.dp
    val resultCaptionGap = 12.dp
    val resultActionGap = 16.dp
    val actionHeight = 48.dp
    val quickAmountWidth = 52.dp
    val selectorWidth = 84.dp
    val selectorHeight = 44.dp
    val coinStage = 178.dp
    val coinHalo = 148.dp
    val coinTapArea = 126.dp
}

internal object ConverterColors {
    val accent = Color(0xFFF4C76B)
    val onAccent = Color(0xFF2B2012)
    val resultSelection = Color(0xFF48382A)
}

private val lightPalette = lightColorScheme(
    primary = Color(0xFF774916),
    onPrimary = Color.White,
    background = Color(0xFFF8F4EC),
    onBackground = Color(0xFF2B211B),
    surface = Color(0xFFFFFCF6),
    onSurface = Color(0xFF2B211B),
    onSurfaceVariant = Color(0xFF5E4E42),
    outline = Color(0xFF897A6B),
    error = Color(0xFF813D63),
    errorContainer = Color(0xFFF0DCE6),
    onErrorContainer = Color(0xFF813D63),
    secondaryContainer = Color(0xFFF1E2CA),
    onSecondaryContainer = Color(0xFF523212),
    inverseSurface = Color(0xFF302521),
    inverseOnSurface = Color(0xFFFFF5E7),
    inversePrimary = Color(0xFFF4C76B)
)

private val darkPalette = darkColorScheme(
    primary = Color(0xFFF4C76B),
    onPrimary = Color(0xFF2B2012),
    background = Color(0xFF191716),
    onBackground = Color(0xFFF4ECE4),
    surface = Color(0xFF25211F),
    onSurface = Color(0xFFF4ECE4),
    onSurfaceVariant = Color(0xFFD0BFB0),
    outline = Color(0xFF9E8975),
    error = Color(0xFFFFC2E0),
    errorContainer = Color(0xFF402637),
    onErrorContainer = Color(0xFFFFC2E0),
    secondaryContainer = Color(0xFF48382A),
    onSecondaryContainer = Color(0xFFF8E3C9),
    inverseSurface = Color(0xFF302521),
    inverseOnSurface = Color(0xFFFFF5E7),
    inversePrimary = Color(0xFFF4C76B)
)

private val converterTypography = Typography().let { defaults ->
    defaults.copy(
        headlineSmall = defaults.headlineSmall.copy(fontSize = 24.sp, lineHeight = 30.sp),
        headlineMedium = defaults.headlineMedium.copy(fontSize = 26.sp, lineHeight = 33.sp, fontFeatureSettings = "tnum"),
        bodyLarge = defaults.bodyLarge.copy(fontSize = 14.sp, lineHeight = 20.sp),
        bodyMedium = defaults.bodyMedium.copy(fontSize = 13.sp, lineHeight = 19.sp)
    )
}
