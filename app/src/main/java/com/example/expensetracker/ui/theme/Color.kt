package com.example.expensetracker.ui.theme

import androidx.compose.ui.graphics.Color

// --- LIGHT MODE COLORS (Warm & Soothing) ---
val BeigeBg = Color(0xFFFAF8F5)
val CardWhite = Color(0xFFFFFFFF)
val TextDark = Color(0xFF2D2A26)
val TextMedium = Color(0xFF5D5A55)
val TextLight = Color(0xFF9A9590)

// Accent Colors
val AccentGreen = Color(0xFF4CAF50)
val AccentGreenLight = Color(0xFFE8F5E9)
val AccentRed = Color(0xFFE53935)
val AccentRedLight = Color(0xFFFFEBEE)

// --- DARK MODE COLORS (Rich & Modern) ---
val DarkBg = Color(0xFF121212)
val DarkSurface = Color(0xFF1E1E1E)
val DarkCard = Color(0xFF2D2D2D)
val DarkTextPrimary = Color(0xFFF5F5F5)
val DarkTextSecondary = Color(0xFFB0B0B0)
val DarkTextTertiary = Color(0xFF757575)

// Dark Mode Accents (Slightly brighter for contrast)
val DarkAccentGreen = Color(0xFF66BB6A)
val DarkAccentGreenLight = Color(0xFF1B3D1C)
val DarkAccentRed = Color(0xFFEF5350)
val DarkAccentRedLight = Color(0xFF3D1B1B)

// --- CATEGORY COLORS (Used in both modes) ---
val CategoryFood = Color(0xFFFF5722)
val CategoryTravel = Color(0xFF2196F3)
val CategoryShopping = Color(0xFF9C27B0)
val CategoryBills = Color(0xFF607D8B)
val CategoryEntertainment = Color(0xFFE91E63)
val CategoryHealth = Color(0xFF4CAF50)
val CategoryTransport = Color(0xFFFF9800)
val CategoryOther = Color(0xFF795548)

// Chart Colors
val ChartColors = listOf(
    Color(0xFF4CAF50),
    Color(0xFF2196F3),
    Color(0xFFFF5722),
    Color(0xFF9C27B0),
    Color(0xFFFF9800),
    Color(0xFF607D8B),
    Color(0xFFE91E63),
    Color(0xFF795548)
)

// Gradient Colors for premium feel
val GradientStart = Color(0xFF667EEA)
val GradientEnd = Color(0xFF764BA2)

// Helper function to parse hex color string
fun parseColor(hex: String): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (e: Exception) {
        CategoryOther
    }
}