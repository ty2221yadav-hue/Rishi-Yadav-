package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.dp
import com.example.data.AppStrings
import com.example.data.EnglishStrings
import com.example.data.HindiStrings
import com.example.data.UiLanguage

private val RishiColorScheme = darkColorScheme(
    primary = FireOrange,
    onPrimary = OnOrange,
    primaryContainer = OrangeTint,
    onPrimaryContainer = AmberGlow,
    secondary = AmberGlow,
    onSecondary = OnOrange,
    secondaryContainer = CharcoalElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = FireOrangeBright,
    onTertiary = OnOrange,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = CharcoalSurface,
    onSurface = TextPrimary,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = CharcoalElevated,
    surfaceContainerHigh = CharcoalHighest,
    surfaceContainerHighest = CharcoalBorder,
    outline = CharcoalBorder,
    outlineVariant = CharcoalElevated,
    error = DangerRed,
    onError = OnOrange
)

private val RishiShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val LocalAppStrings = compositionLocalOf<AppStrings> { EnglishStrings }

@Composable
fun RishiYaduvanshiTheme(
    language: UiLanguage = UiLanguage.EN,
    content: @Composable () -> Unit
) {
    val strings = if (language == UiLanguage.HI) HindiStrings else EnglishStrings
    val typography = buildTypography(isHindi = language == UiLanguage.HI)

    CompositionLocalProvider(LocalAppStrings provides strings) {
        MaterialTheme(
            colorScheme = RishiColorScheme,
            typography = typography,
            shapes = RishiShapes,
            content = content
        )
    }
}
