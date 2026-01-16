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
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Theme state manager - singleton for toggle functionality
object ThemeManager {
    private val _isDarkMode: MutableState<Boolean?> = mutableStateOf(null)
    
    val isDarkMode: Boolean?
        get() = _isDarkMode.value
    
    // Toggle based on current actual theme state passed from composable
    fun toggleTheme(currentIsDark: Boolean) {
        _isDarkMode.value = !currentIsDark
    }
    
    fun setDarkMode(isDark: Boolean) {
        _isDarkMode.value = isDark
    }
    
    fun useSystemDefault() {
        _isDarkMode.value = null
    }
}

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
    val isDark: Boolean,
    // New colors for modern UI
    val gradient1: Color,
    val gradient2: Color,
    val cardElevated: Color,
    val shimmer: Color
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
    divider = Color(0xFFE2E8F0),
    isDark = false,
    gradient1 = GradientPrimary,
    gradient2 = GradientSecondary,
    cardElevated = Color(0xFFFFFFFF),
    shimmer = Color(0xFFF1F5F9)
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
    divider = Color(0xFF3A3A3A),        // Pure gray divider
    isDark = true,
    gradient1 = GradientPrimary,
    gradient2 = GradientSecondary,
    cardElevated = Color(0xFF2F2F2F),   // Slightly elevated card
    shimmer = Color(0xFF1C1C1C)          // Matches dark surface
)

val LocalExpenseColors = staticCompositionLocalOf { LightExpenseColors }

private val DarkColorScheme = darkColorScheme(
    primary = DarkAccentGreen,
    secondary = DarkAccentGreen,
    tertiary = GradientPrimary,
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
    tertiary = GradientPrimary,
    background = BeigeBg,
    surface = CardWhite,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = TextDark,
    onSurface = TextDark,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = TextMedium
)

@Composable
fun ExpenseTrackerTheme(
    darkTheme: Boolean = ThemeManager.isDarkMode ?: isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val expenseColors = if (darkTheme) DarkExpenseColors else LightExpenseColors

    // Fast color transitions - only noticeable during theme toggle
    val animSpec = tween<Color>(durationMillis = 150)

    val animatedColors = ExpenseTrackerColors(
        background = animateColorAsState(expenseColors.background, animSpec, label = "bg").value,
        surface = animateColorAsState(expenseColors.surface, animSpec, label = "surface").value,
        card = animateColorAsState(expenseColors.card, animSpec, label = "card").value,
        textPrimary = animateColorAsState(expenseColors.textPrimary, animSpec, label = "textPrimary").value,
        textSecondary = animateColorAsState(expenseColors.textSecondary, animSpec, label = "textSecondary").value,
        textTertiary = animateColorAsState(expenseColors.textTertiary, animSpec, label = "textTertiary").value,
        accent = animateColorAsState(expenseColors.accent, animSpec, label = "accent").value,
        accentLight = animateColorAsState(expenseColors.accentLight, animSpec, label = "accentLight").value,
        income = animateColorAsState(expenseColors.income, animSpec, label = "income").value,
        incomeLight = animateColorAsState(expenseColors.incomeLight, animSpec, label = "incomeLight").value,
        expense = animateColorAsState(expenseColors.expense, animSpec, label = "expense").value,
        expenseLight = animateColorAsState(expenseColors.expenseLight, animSpec, label = "expenseLight").value,
        divider = animateColorAsState(expenseColors.divider, animSpec, label = "divider").value,
        isDark = darkTheme,
        gradient1 = animateColorAsState(expenseColors.gradient1, animSpec, label = "gradient1").value,
        gradient2 = animateColorAsState(expenseColors.gradient2, animSpec, label = "gradient2").value,
        cardElevated = animateColorAsState(expenseColors.cardElevated, animSpec, label = "cardElevated").value,
        shimmer = animateColorAsState(expenseColors.shimmer, animSpec, label = "shimmer").value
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