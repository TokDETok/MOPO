package com.sentatsentut.mopo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.sentatsentut.mopo.domain.model.FoodCategory
import com.sentatsentut.mopo.domain.model.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = TerakotaPrimaryLight,
    onPrimary = OnPrimaryLight,
    primaryContainer = PrimaryContainerLight,
    onPrimaryContainer = OnPrimaryContainerLight,
    secondary = PandanSecondaryLight,
    onSecondary = OnSecondaryLight,
    secondaryContainer = SecondaryContainerLight,
    onSecondaryContainer = OnSecondaryContainerLight,
    tertiary = KunyitTertiaryLight,
    onTertiary = OnTertiaryLight,
    tertiaryContainer = TertiaryContainerLight,
    onTertiaryContainer = OnTertiaryContainerLight,
    background = BackgroundLight,
    onBackground = OnBackgroundLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = TerakotaPrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerDark,
    onPrimaryContainer = OnPrimaryContainerDark,
    secondary = PandanSecondaryDark,
    onSecondary = OnSecondaryDark,
    secondaryContainer = SecondaryContainerDark,
    onSecondaryContainer = OnSecondaryContainerDark,
    tertiary = KunyitTertiaryDark,
    onTertiary = OnTertiaryDark,
    tertiaryContainer = TertiaryContainerDark,
    onTertiaryContainer = OnTertiaryContainerDark,
    background = BackgroundDark,
    onBackground = OnBackgroundDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark
)

data class MopoExtendedColors(
    val isDark: Boolean,
    val budgetSafeBg: Color,
    val budgetSafeFg: Color,
    val budgetWarnBg: Color,
    val budgetWarnFg: Color,
    val budgetOverBg: Color,
    val budgetOverFg: Color,
    val tiktokBg: Color,
    val tiktokFg: Color
) {
    fun categoryColors(category: FoodCategory): Pair<Color, Color> {
        return if (isDark) {
            when (category) {
                FoodCategory.SOUPY -> CatSoupyBgDark to CatSoupyFgDark
                FoodCategory.FRIED -> CatFriedBgDark to CatFriedFgDark
                FoodCategory.BOILED -> CatBoiledBgDark to CatBoiledFgDark
                FoodCategory.GRILLED -> CatGrilledBgDark to CatGrilledFgDark
                FoodCategory.OTHER -> CatOtherBgDark to CatOtherFgDark
            }
        } else {
            when (category) {
                FoodCategory.SOUPY -> CatSoupyBgLight to CatSoupyFgLight
                FoodCategory.FRIED -> CatFriedBgLight to CatFriedFgLight
                FoodCategory.BOILED -> CatBoiledBgLight to CatBoiledFgLight
                FoodCategory.GRILLED -> CatGrilledBgLight to CatGrilledFgLight
                FoodCategory.OTHER -> CatOtherBgLight to CatOtherFgLight
            }
        }
    }
}

private val LightExtendedColors = MopoExtendedColors(
    isDark = false,
    budgetSafeBg = BudgetSafeBgLight,
    budgetSafeFg = BudgetSafeFgLight,
    budgetWarnBg = BudgetWarnBgLight,
    budgetWarnFg = BudgetWarnFgLight,
    budgetOverBg = BudgetOverBgLight,
    budgetOverFg = BudgetOverFgLight,
    tiktokBg = TikTokBgLight,
    tiktokFg = TikTokFgLight
)

private val DarkExtendedColors = MopoExtendedColors(
    isDark = true,
    budgetSafeBg = BudgetSafeBgDark,
    budgetSafeFg = BudgetSafeFgDark,
    budgetWarnBg = BudgetWarnBgDark,
    budgetWarnFg = BudgetWarnFgDark,
    budgetOverBg = BudgetOverBgDark,
    budgetOverFg = BudgetOverFgDark,
    tiktokBg = TikTokBgDark,
    tiktokFg = TikTokFgDark
)

val LocalMopoColors = staticCompositionLocalOf { LightExtendedColors }

@Composable
fun MopoTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
    val extendedColors = if (useDark) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalMopoColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MopoTypography,
            shapes = MopoShapes,
            content = content
        )
    }
}
