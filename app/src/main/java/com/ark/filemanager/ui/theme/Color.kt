package com.ark.filemanager.ui.theme

import androidx.compose.ui.graphics.Color

// ─── Brand Core ────────────────────────────────────────────────────────────────
val ArkViolet       = Color(0xFF7C5CFC)   // Primary action
val ArkVioletLight  = Color(0xFFA98BFD)   // Primary light variant
val ArkVioletDark   = Color(0xFF5A3DD4)   // Primary dark variant
val ArkVioletGlow   = Color(0x337C5CFC)   // Glow/shadow for primary

val ArkTeal         = Color(0xFF00F0C8)   // Secondary/accent
val ArkTealLight    = Color(0xFF6FFCE4)   // Accent light
val ArkTealGlow     = Color(0x3300F0C8)   // Glow for accent

val ArkRose         = Color(0xFFFF5FA0)   // Destructive / danger
val ArkAmber        = Color(0xFFFFB547)   // Warning

// ─── Dark Theme Surfaces ───────────────────────────────────────────────────────
val Dark0           = Color(0xFF08080F)   // True background (deepest)
val Dark1           = Color(0xFF0F0F1A)   // App background
val Dark2           = Color(0xFF141425)   // Bottom nav, elevated surface
val Dark3           = Color(0xFF1B1B30)   // Card background
val Dark4           = Color(0xFF22223C)   // Elevated card
val Dark5           = Color(0xFF2C2C4A)   // Chip, input background
val DarkBorder      = Color(0xFF30305A)   // Subtle border
val DarkDivider     = Color(0xFF1E1E36)   // List dividers

// ─── Light Theme Surfaces ──────────────────────────────────────────────────────
val Light0          = Color(0xFFFFFFFF)   // True white
val Light1          = Color(0xFFF6F5FF)   // App background
val Light2          = Color(0xFFEEECFF)   // Card
val Light3          = Color(0xFFE5E2FF)   // Elevated card
val LightBorder     = Color(0xFFD4D0F5)   // Border
val LightDivider    = Color(0xFFEBE9FF)   // Divider

// ─── Text ──────────────────────────────────────────────────────────────────────
val TextWhite       = Color(0xFFFFFFFF)
val TextPrimary     = Color(0xFFF0EEFF)
val TextSecondary   = Color(0xFFABA8CC)
val TextTertiary    = Color(0xFF6B688A)
val TextDisabled    = Color(0xFF3D3B58)

// ─── File Type Signature Colors ────────────────────────────────────────────────
val FileColorImage    = Color(0xFFFF6BB5)   // Hot pink
val FileColorVideo    = Color(0xFFFF8A50)   // Warm orange
val FileColorAudio    = Color(0xFF5B8DFF)   // Electric blue
val FileColorDoc      = Color(0xFF4AE0A0)   // Mint green
val FileColorApk      = Color(0xFFFFD050)   // Gold
val FileColorArchive  = Color(0xFFFF5252)   // Red
val FileColorFolder   = Color(0xFFFFB020)   // Amber
val FileColorOther    = Color(0xFF9B8EC4)   // Muted violet

// ─── Gradient Definitions ──────────────────────────────────────────────────────
val GradientPrimary   = listOf(Color(0xFF7C5CFC), Color(0xFF5B3DD4))
val GradientAurora    = listOf(Color(0xFF7C5CFC), Color(0xFF9B5BFC), Color(0xFFFC5BC3))
val GradientTeal      = listOf(Color(0xFF00F0C8), Color(0xFF00C8F0))
val GradientStorage   = listOf(Color(0xFF7C5CFC), Color(0xFF00F0C8))
val GradientDanger    = listOf(Color(0xFFFF5FA0), Color(0xFFFF5252))
val GradientGold      = listOf(Color(0xFFFFD050), Color(0xFFFF8A50))

// ─── Glassmorphism ─────────────────────────────────────────────────────────────
val GlassWhite10    = Color(0x1AFFFFFF)
val GlassWhite15    = Color(0x26FFFFFF)
val GlassBlack30    = Color(0x4D000000)
val GlassViolet10   = Color(0x1A7C5CFC)
val GlassViolet20   = Color(0x337C5CFC)
