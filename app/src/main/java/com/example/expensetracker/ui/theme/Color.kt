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

// --- DARK MODE COLORS (Rich & Premium) ---
val DarkBg = Color(0xFF0F172A)             // Rich navy-black
val DarkSurface = Color(0xFF1E293B)        // Elevated surface
val DarkCard = Color(0xFF334155)           // Card with depth
val DarkTextPrimary = Color(0xFFF8FAFC)    // Crisp white text
val DarkTextSecondary = Color(0xFFCBD5E1)  // Soft secondary
val DarkTextTertiary = Color(0xFF94A3B8)   // Subtle tertiary

// Dark Mode Accents (Vibrant for dark backgrounds)
val DarkAccentGreen = Color(0xFF34D399)    // Bright emerald
val DarkAccentGreenLight = Color(0xFF064E3B) // Deep emerald
val DarkAccentRed = Color(0xFFFB7185)      // Bright rose
val DarkAccentRedLight = Color(0xFF4C1D2E) // Deep rose

// --- CATEGORY COLORS (Vibrant & Modern) ---
val CategoryFood = Color(0xFFFF6B6B)       // Coral red
val CategoryTravel = Color(0xFF4ECDC4)     // Teal
val CategoryShopping = Color(0xFFA855F7)   // Purple
val CategoryBills = Color(0xFF64748B)      // Slate
val CategoryEntertainment = Color(0xFFEC4899) // Pink
val CategoryHealth = Color(0xFF10B981)     // Emerald
val CategoryTransport = Color(0xFFF59E0B)  // Amber
val CategoryOther = Color(0xFF8B5CF6)      // Violet

// Chart Colors - Modern Palette
val ChartColors = listOf(
    Color(0xFF10B981),  // Emerald
    Color(0xFF3B82F6),  // Blue
    Color(0xFFFF6B6B),  // Coral
    Color(0xFFA855F7),  // Purple
    Color(0xFFF59E0B),  // Amber
    Color(0xFF64748B),  // Slate
    Color(0xFFEC4899),  // Pink
    Color(0xFF8B5CF6)   // Violet
)

// Gradient Colors for premium feel
val GradientPrimary = Color(0xFF6366F1)    // Indigo
val GradientSecondary = Color(0xFF8B5CF6)  // Violet
val GradientTertiary = Color(0xFFEC4899)   // Pink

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