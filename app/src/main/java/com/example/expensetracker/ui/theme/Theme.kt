package com.example.expensetracker.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Custom color definitions for the app
data class ExpenseTrackerColors(
    val background: Color,
    val surface: Color,
    val card: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentLight: Color,
    val income: Color,
    val incomeLight: Color,
    val expense: Color,
    val expenseLight: Color,
    val divider: Color,
    val isDark: Boolean
)

val LightExpenseColors = ExpenseTrackerColors(
    background = BeigeBg,
    surface = CardWhite,
    card = CardWhite,
    textPrimary = TextDark,
    textSecondary = TextMedium,
    textTertiary = TextLight,
    accent = AccentGreen,
    accentLight = AccentGreenLight,
    income = AccentGreen,
    incomeLight = AccentGreenLight,
    expense = AccentRed,
    expenseLight = AccentRedLight,
    divider = Color(0xFFE8E5E0),
    isDark = false
)

val DarkExpenseColors = ExpenseTrackerColors(
    background = DarkBg,
    surface = DarkSurface,
    card = DarkCard,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    textTertiary = DarkTextTertiary,
    accent = DarkAccentGreen,
    accentLight = DarkAccentGreenLight,
    income = DarkAccentGreen,
    incomeLight = DarkAccentGreenLight,
    expense = DarkAccentRed,
    expenseLight = DarkAccentRedLight,
    divider = Color(0xFF3D3D3D),
    isDark = true
)

val LocalExpenseColors = staticCompositionLocalOf { LightExpenseColors }

private val DarkColorScheme = darkColorScheme(
    primary = DarkAccentGreen,
    secondary = DarkAccentGreen,
    tertiary = DarkAccentGreen,
    background = DarkBg,
    surface = DarkSurface,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = DarkTextPrimary,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkCard,
    onSurfaceVariant = DarkTextSecondary
)

private val LightColorScheme = lightColorScheme(
    primary = AccentGreen,
    secondary = AccentGreen,
    tertiary = AccentGreen,
    background = BeigeBg,
    surface = CardWhite,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = TextDark,
    onSurface = TextDark,
    surfaceVariant = Color(0xFFF5F2ED),
    onSurfaceVariant = TextMedium
)

@Composable
fun ExpenseTrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val expenseColors = if (darkTheme) DarkExpenseColors else LightExpenseColors

    // Animate color transitions for smooth theme switching
    val animatedColors = ExpenseTrackerColors(
        background = animateColorAsState(expenseColors.background, tween(300), label = "bg").value,
        surface = animateColorAsState(expenseColors.surface, tween(300), label = "surface").value,
        card = animateColorAsState(expenseColors.card, tween(300), label = "card").value,
        textPrimary = animateColorAsState(expenseColors.textPrimary, tween(300), label = "textPrimary").value,
        textSecondary = animateColorAsState(expenseColors.textSecondary, tween(300), label = "textSecondary").value,
        textTertiary = animateColorAsState(expenseColors.textTertiary, tween(300), label = "textTertiary").value,
        accent = animateColorAsState(expenseColors.accent, tween(300), label = "accent").value,
        accentLight = animateColorAsState(expenseColors.accentLight, tween(300), label = "accentLight").value,
        income = animateColorAsState(expenseColors.income, tween(300), label = "income").value,
        incomeLight = animateColorAsState(expenseColors.incomeLight, tween(300), label = "incomeLight").value,
        expense = animateColorAsState(expenseColors.expense, tween(300), label = "expense").value,
        expenseLight = animateColorAsState(expenseColors.expenseLight, tween(300), label = "expenseLight").value,
        divider = animateColorAsState(expenseColors.divider, tween(300), label = "divider").value,
        isDark = darkTheme
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = if (darkTheme) DarkBg.toArgb() else BeigeBg.toArgb()
            window.navigationBarColor = if (darkTheme) DarkSurface.toArgb() else CardWhite.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalExpenseColors provides animatedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

// Extension to easily access custom colors
object ExpenseTheme {
    val colors: ExpenseTrackerColors
        @Composable
        get() = LocalExpenseColors.current
}