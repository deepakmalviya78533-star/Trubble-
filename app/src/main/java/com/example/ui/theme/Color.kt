package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Ultra-Modern Obsidian & Electric Indigo Palette (AMOLED-First, High-Contrast, Lightweight)
val ObsidianBg = Color(0xFF09090B)              // True Obsidian Black primary canvas
val CharcoalSlate = Color(0xFF121216)           // Elevated cards, sheets, mini-player, panels
val SoftGraphite = Color(0xFF1A1A22)            // Recessed inputs, pills, genre bento tiles
val ObsidianBorder = Color(0xFF262630)          // Fine hairline border
val ObsidianDivider = Color(0xFF1E1E24)         // Subtle row divider
val ObsidianNavBarBg = Color(0xF50E0E14)        // Sleek Obsidian navigation bar surface
val ObsidianGlassSheetBg = Color(0xFF121216)    // Modal sheets & dialogs

// Glowing Electric Indigo & Vivid Violet Accents
val ElectricIndigo = Color(0xFF6366F1)          // Primary buttons, active seekbar, badges
val VividViolet = Color(0xFF818CF8)             // Highlights, active tabs, icons, gradients
val IndigoDeep = Color(0xFF4F46E5)              // Rich gradient end / pressed accent
val IndigoGlowTint = Color(0xFF1E1B4B)          // Subtle indigo badge container
val IndigoSoftWash = Color(0xFF151428)          // Subtle highlighted card/row wash
val IndigoBorder = Color(0xFF3730A3)            // Active indigo hairline outline

// Crisp High-Contrast Typography Colors
val PureSnow = Color(0xFFFAFAFA)                // Headings, titles, primary foreground on indigo
val CoolZinc = Color(0xFF94A3B8)                // Subtitles, artist names, inactive nav icons
val ZincMuted = Color(0xFF64748B)               // Hints, subtle captions, disabled states
val ZincLight = Color(0xFFE2E8F0)               // Secondary body text

// Semantic Compatibility Aliases (keeps all existing screens seamlessly unified on Obsidian & Indigo)
val CloudWhiteBg = ObsidianBg
val PureWhiteSurface = CharcoalSlate
val CloudSurfaceSoft = SoftGraphite
val CloudSurfaceCool = ObsidianBorder
val CloudHairline = ObsidianDivider
val CloudNavBarBg = ObsidianNavBarBg
val CloudGlassSheetBg = ObsidianGlassSheetBg
val CloudShadowInk = Color(0xFF000000)

val CloudBlue = ElectricIndigo
val CloudBlueDeep = VividViolet
val CloudBlueBright = VividViolet
val CloudBlueTint = IndigoGlowTint
val CloudBlueSoftWash = IndigoSoftWash
val CloudBlueBorder = IndigoBorder

val SlateInk = PureSnow
val SlateCharcoal = ZincLight
val SlateCoolGrey = CoolZinc
val SlateMuted = ZincMuted

// Semantic Status Accents
val HeartCoral = Color(0xFFF43F5E)              // Heart / alert accent
val HeartCoralTint = Color(0xFF33151E)          // Dark coral badge fill
val EditorialSuccess = Color(0xFF10B981)        // Emerald download/saved indicator
val EditorialSuccessTint = Color(0xFF0D2E25)
val EditorialWarning = Color(0xFFF59E0B)        // Warm amber accents
val EditorialWarningTint = Color(0xFF2E220D)
val EditorialError = Color(0xFFEF4444)
val EditorialErrorTint = Color(0xFF311417)
val SoftCyanAccent = Color(0xFF38BDF8)
val SoftTealTint = Color(0xFF112936)
