package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM
}

@Immutable
data class SereneExtendedColors(
    val income: Color,
    val incomeContainer: Color,
    val onIncomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val onExpenseContainer: Color,
    val primaryFixed: Color,
    val onPrimaryFixed: Color,
    val tertiaryFixed: Color,
    val onTertiaryFixed: Color,
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val isDark: Boolean
)

private fun PocketColors.toExtendedColors(): SereneExtendedColors = SereneExtendedColors(
    income = positive,
    incomeContainer = positiveSoft,
    onIncomeContainer = positive,
    expense = negative,
    expenseContainer = negativeSoft,
    onExpenseContainer = negative,
    primaryFixed = primarySoft,
    onPrimaryFixed = primary,
    tertiaryFixed = negativeSoft,
    onTertiaryFixed = negative,
    surfaceContainerLowest = surface,
    surfaceContainerLow = surface,
    surfaceContainer = surfaceMuted,
    surfaceContainerHigh = surfaceMuted,
    surfaceContainerHighest = divider,
    isDark = isDark
)

val LocalSereneColors = staticCompositionLocalOf { LightPocketColors.toExtendedColors() }

@Composable
fun FinanceTrackerTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val pocketColors = if (useDarkTheme) DarkPocketColors else LightPocketColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !useDarkTheme
            controller.isAppearanceLightNavigationBars = !useDarkTheme
        }
    }

    PocketwiseTheme(darkTheme = useDarkTheme) {
        CompositionLocalProvider(LocalSereneColors provides pocketColors.toExtendedColors()) {
            content()
        }
    }
}

object SereneTheme {
    val colors: SereneExtendedColors
        @Composable get() = LocalSereneColors.current
}
