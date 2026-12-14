package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Suvarna Flat Editorial Minimalist Palette — Pure White + Matte Gold + Hairline Lavender
val MainBackground = Color(0xFFFFFFFF)         // Pure flat white everywhere
val SecondaryBackground = Color(0xFFFFFFFF)    // Pure flat white (no gray surfaces)
val PureSurface = Color(0xFFFFFFFF)            // Pure flat white

// Lavender Accent — ONLY for 1px outlined 12dp icon boxes, minimalist line icons & hairline dividers
val LavenderAccent = Color(0xFFA699D8)         // #A699D8 lavender outline & line icon stroke
val SoftLilac = Color(0xFFA699D8)              // Alias for 1dp lavender outlines
val LavenderInk = Color(0xFFA699D8)            // Lavender line icon & secondary label tint
val LavenderBorder = Color(0xFFECEAF6)         // #ECEAF6 subtle 1px hairline divider
val LavenderSurface = Color(0xFFFFFFFF)        // Flat white surface (no heavy lavender fill boxes)
val LavenderAction = Color(0xFFFFFFFF)         // Flat white secondary pill fill

// Matte Gold Accent — ONLY for hero numbers, primary solid pill CTAs, active tab indicator & tiny category labels
val ChampagneGold = Color(0xFFC8A028)          // Matte gold primary solid pill CTA & active nav/tab indicator
val ChampagneGoldBright = Color(0xFFD4AF37)    // #D4AF37 gold accent
val ChampagneGoldText = Color(0xFFC8A028)      // Matte gold for key hero numbers & tiny uppercase labels
val WarmIvory = Color(0xFFFFFFFF)              // Pure white surface (avoid tinted background blocks)
val WarmIvoryBorder = Color(0xFFECEAF6)        // Subtle 1px hairline border

// Crisp Editorial Typography & Hairline Dividers (zero drop shadows)
val TextPrimary = Color(0xFF1E1E24)            // #1E1E24 deep charcoal headings & primary numbers
val TextSecondary = Color(0xFF7A7A85)          // #7A7A85 muted cool gray helper text & subtitles
val TextMuted = Color(0xFF9A9AA6)              // Quiet caption gray
val HairlineBorder = Color(0xFFECEAF6)         // #ECEAF6 subtle 1px lavender-tinted hairline divider
val SoftShadowColor = Color.Transparent        // Zero drop shadows strictly enforced
val EditorialScrim = Color(0x471E1E24)

// Understated Functional Status Tones (text-only / ultra-clean flat editorial)
val StatusPositive = Color(0xFF2B7A56)
val StatusPositiveContainer = Color(0xFFFFFFFF)
val StatusWarning = Color(0xFFC8A028)
val StatusWarningContainer = Color(0xFFFFFFFF)
val StatusNegative = Color(0xFFB84755)
val StatusNegativeContainer = Color(0xFFFFFFFF)
