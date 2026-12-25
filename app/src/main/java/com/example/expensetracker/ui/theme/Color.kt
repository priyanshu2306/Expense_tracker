package com.example.expensetracker.ui.theme

import androidx.compose.ui.graphics.Color

// --- LIGHT MODE COLORS (Modern & Clean) ---
val BeigeBg = Color(0xFFF8FAFC)          // Slightly cooler, modern gray-white
val CardWhite = Color(0xFFFFFFFF)
val TextDark = Color(0xFF1E293B)          // Deeper, more modern dark
val TextMedium = Color(0xFF64748B)        // Refined medium gray
val TextLight = Color(0xFF94A3B8)          // Softer light gray

// Premium Accent Colors - Vibrant Teal/Emerald
val AccentGreen = Color(0xFF10B981)        // Emerald green - modern & fresh
val AccentGreenLight = Color(0xFFD1FAE5)   // Light emerald
val AccentRed = Color(0xFFF43F5E)          // Rose red - modern
val AccentRedLight = Color(0xFFFEE2E2)     // Light rose
val AccentAmber = Color(0xFFF59E0B)        // Amber - budget warning
val AccentAmberLight = Color(0xFFFEF3C7)
val AccentBlue = Color(0xFF3B82F6)         // Blue - transfers
val AccentBlueLight = Color(0xFFDBEAFE)

// --- DARK MODE COLORS (Pure Charcoal - Premium) ---
val DarkBg = Color(0xFF121212)             // Pure dark charcoal - OLED friendly
val DarkSurface = Color(0xFF1C1C1C)        // Slightly elevated surface
val DarkCard = Color(0xFF252525)           // Card with subtle lift
val DarkTextPrimary = Color(0xFFF5F5F5)    // Crisp white text
val DarkTextSecondary = Color(0xFFB3B3B3)  // Warm gray secondary
val DarkTextTertiary = Color(0xFF808080)   // Medium gray tertiary

// Dark Mode Accents (Vibrant for dark backgrounds)
val DarkAccentGreen = Color(0xFF34D399)    // Bright emerald
val DarkAccentGreenLight = Color(0xFF1A3A2A) // Deep emerald on dark
val DarkAccentRed = Color(0xFFFF6B6B)      // Coral red - visible on dark
val DarkAccentRedLight = Color(0xFF3D2020) // Deep coral on dark
val DarkAccentAmber = Color(0xFFFBBF24)
val DarkAccentAmberLight = Color(0xFF3B2E12)
val DarkAccentBlue = Color(0xFF60A5FA)
val DarkAccentBlueLight = Color(0xFF172B47)

// --- AMOLED MODE COLORS (True #000000 Pitch Black) ---
val AmoledBg = Color(0xFF000000)
val AmoledSurface = Color(0xFF000000)
val AmoledCard = Color(0xFF0E0E0E)
val AmoledCardElevated = Color(0xFF171717)
val AmoledDivider = Color(0xFF222222)
val AmoledTextPrimary = Color(0xFFFFFFFF)
val AmoledTextSecondary = Color(0xFFB8B8B8)
val AmoledTextTertiary = Color(0xFF7A7A7A)
val AmoledAccentGreenLight = Color(0xFF0D261C)
val AmoledAccentRedLight = Color(0xFF2B1212)
val AmoledAccentAmberLight = Color(0xFF2A2008)
val AmoledAccentBlueLight = Color(0xFF0D1E36)

// --- CATEGORY COLORS (Distinct & Vibrant) ---
val CategoryFood = Color(0xFFFF6B6B)       // Coral red
val CategoryTravel = Color(0xFF4ECDC4)     // Teal
val CategoryShopping = Color(0xFFA855F7)   // Purple
val CategoryBills = Color(0xFF64748B)      // Slate
val CategoryEntertainment = Color(0xFFEC4899) // Pink
val CategoryHealth = Color(0xFF10B981)     // Emerald
val CategoryTransport = Color(0xFFF59E0B)  // Amber
val CategoryOther = Color(0xFF8B5CF6)      // Violet

// Chart Colors - Well Differentiated Palette
val ChartColors = listOf(
    Color(0xFF10B981),  // Emerald Green
    Color(0xFF3B82F6),  // Bright Blue
    Color(0xFFEF4444),  // Clear Red (was coral, now more distinct)
    Color(0xFFA855F7),  // Purple
    Color(0xFFEAB308),  // Yellow Gold (changed from amber for better distinction)
    Color(0xFF06B6D4),  // Cyan (changed from slate for better visibility)
    Color(0xFFE11D48),  // Deep Rose (distinct from coral)
    Color(0xFF6366F1)   // Indigo (changed from violet for variety)
)

// Gradient Colors for premium feel
val GradientPrimary = Color(0xFF10B981)    // Emerald - matches accent
val GradientSecondary = Color(0xFF059669)  // Darker emerald
val GradientTertiary = Color(0xFF047857)   // Deep emerald

// Glassmorphism support
val GlassWhite = Color(0x1AFFFFFF)          // 10% white
val GlassDark = Color(0x1A000000)           // 10% black

// For backwards compatibility
val GradientStart = GradientPrimary
val GradientEnd = GradientSecondary

// Helper function to parse hex color string
fun parseColor(hex: String): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (e: Exception) {
        CategoryOther
    }
}