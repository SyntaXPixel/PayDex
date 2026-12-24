package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Pure black & deep charcoal surfaces
val PureBlack = Color(0xFF0A0A0A)
val SurfaceDark = Color(0xFF131313)
val SurfaceContainerLowest = Color(0xFF0E0E0E)
val SurfaceContainerLow = Color(0xFF1C1B1B)
val SurfaceContainer = Color(0xFF201F1F)
val SurfaceContainerHigh = Color(0xFF2A2A2A)
val SurfaceContainerHighest = Color(0xFF353534)
val SurfaceBright = Color(0xFF3A3939)

// Vibrant Semantic Accents (Bento Grid)
val PrimaryPurple = Color(0xFF7B5CF5)
val PrimaryPurpleContainer = Color(0xFF957CFF)
val PrimaryPurpleLight = Color(0xFFCABEFF)
val PrimaryPurpleFixed = Color(0xFFE6DEFF)

val AmberOwed = Color(0xFFF5A623)
val AmberOwedContainer = Color(0xFFD27C21)

val SecondaryBlue = Color(0xFF2B9BE8)
val SecondaryBlueContainer = Color(0xFF2497E4)
val SecondaryBlueLight = Color(0xFF96CCFF)

val GreenSettled = Color(0xFF6DD400)
val OrangePayment = Color(0xFFE8521A)

// Text and Content
val OnSurface = Color(0xFFE5E2E1)
val OnSurfaceVariant = Color(0xFFCAC4D7)
val OutlineVariant = Color(0xFF484555)
val OutlineColor = Color(0xFF938EA0)
val SurfaceWhite = Color(0xFFFFFFFF)
val ErrorColor = Color(0xFFFFB4AB)
val ErrorContainer = Color(0xFF93000A)
val OnError = Color(0xFF690005)

// Main Brand Palette (Explicit user specifications)
val BrandPurple = Color(0xFF957CFF)
val BrandBlue = Color(0xFF2B9BE8)
val BrandYellow = Color(0xFFF5A623)
val BrandGreen = Color(0xFF6CD404)
val BrandRed = Color(0xFFE8521A)
val BrandViolet = Color(0xFF1A39E8)
val NavPillWhite = Color(0xFFF4F4F9)

// Sequential Palette for Card Face (All 6 brand colors)
val SequentialJournalColors = listOf(
    BrandPurple, // #957CFF
    BrandBlue,   // #2B9BE8
    BrandYellow, // #F5A623
    BrandGreen,  // #6CD404
    BrandRed,    // #E8521A
    BrandViolet  // #1A39E8
)

fun getJournalCardColor(txId: Long, index: Int = 0): Color {
    val idx = if (txId > 0) {
        val raw = (txId - 1) % SequentialJournalColors.size
        ((raw + SequentialJournalColors.size) % SequentialJournalColors.size).toInt()
    } else {
        index.coerceAtLeast(0) % SequentialJournalColors.size
    }
    return SequentialJournalColors[idx]
}