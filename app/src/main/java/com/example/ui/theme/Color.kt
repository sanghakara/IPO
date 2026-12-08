package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Clean Broker-Inspired Light Palette (Royal Trading Blue + Crisp White + Emerald/Crimson)
val LightPrimary = Color(0xFF3F5BD9)          // Signature Broker Royal Blue
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFE8EEFF) // Soft Ice Blue Tint
val LightOnPrimaryContainer = Color(0xFF1E3296)

val LightSecondary = Color(0xFFF57C00)        // Warm Signal Amber-Orange
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFFFF3E0) // Soft Warm Cream
val LightOnSecondaryContainer = Color(0xFF8C3B00)

val LightTertiary = Color(0xFF5E4AE3)         // Accent Indigo for Technical Overlays
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFEEEBFF)
val LightOnTertiaryContainer = Color(0xFF312291)

val LightBackground = Color(0xFFF4F6FA)       // Crisp Cool Broker Off-White Canvas
val LightOnBackground = Color(0xFF1F2229)     // Deep Ink Charcoal
val LightSurface = Color(0xFFFFFFFF)          // Pure White Cards & Bars
val LightOnSurface = Color(0xFF1F2229)
val LightSurfaceVariant = Color(0xFFF2F5FA)   // Subtle Metric Strip Tint
val LightOnSurfaceVariant = Color(0xFF6A7582) // Clean Steel Subtext
val LightOutline = Color(0xFFD0D7E2)
val LightOutlineVariant = Color(0xFFE6EAF2)

val LightError = Color(0xFFE53935)            // Crisp Broker Loss Red
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFDECEC)
val LightOnErrorContainer = Color(0xFF9F1D1A)

// Clean Broker-Inspired Dark Palette (Deep Trading Charcoal Slate)
val DarkPrimary = Color(0xFF6C8CFF)
val DarkOnPrimary = Color(0xFF0E1D59)
val DarkPrimaryContainer = Color(0xFF21316E)
val DarkOnPrimaryContainer = Color(0xFFDBE4FF)

val DarkSecondary = Color(0xFFFFA726)
val DarkOnSecondary = Color(0xFF422100)
val DarkSecondaryContainer = Color(0xFF5C3200)
val DarkOnSecondaryContainer = Color(0xFFFFE4BF)

val DarkTertiary = Color(0xFF9E8CFF)
val DarkOnTertiary = Color(0xFF241669)
val DarkTertiaryContainer = Color(0xFF36278A)
val DarkOnTertiaryContainer = Color(0xFFE9E4FF)

val DarkBackground = Color(0xFF131722)        // Deep Trading Slate
val DarkOnBackground = Color(0xFFF1F4F9)
val DarkSurface = Color(0xFF1B202D)           // Elevated Broker Card
val DarkOnSurface = Color(0xFFF1F4F9)
val DarkSurfaceVariant = Color(0xFF242B3B)
val DarkOnSurfaceVariant = Color(0xFF9AA5B5)
val DarkOutline = Color(0xFF364054)
val DarkOutlineVariant = Color(0xFF283142)

val DarkError = Color(0xFFFF6B6B)
val DarkOnError = Color(0xFF540D0D)
val DarkErrorContainer = Color(0xFF631C1C)
val DarkOnErrorContainer = Color(0xFFFFD6D6)

@Immutable
data class FinanceColors(
    val gain: Color,
    val gainContainer: Color,
    val onGainContainer: Color,
    val loss: Color,
    val lossContainer: Color,
    val onLossContainer: Color,
    val neutral: Color,
    val neutralContainer: Color,
    val amber: Color,
    val amberContainer: Color,
    val onAmberContainer: Color,
    val livePulse: Color,
    val heroText: Color,
    val heroSubtext: Color,
    val marketHeroStart: Color,
    val marketHeroMid: Color,
    val marketHeroEnd: Color,
    val strategyHeroStart: Color,
    val strategyHeroMid: Color,
    val strategyHeroEnd: Color,
    val calcProfitHeroStart: Color,
    val calcProfitHeroEnd: Color,
    val calcLossHeroStart: Color,
    val calcLossHeroEnd: Color,
    val intradayHeroStart: Color,
    val intradayHeroMid: Color,
    val intradayHeroEnd: Color,
    val cardBorder: Color
)

val LightFinanceColors = FinanceColors(
    gain = Color(0xFF008F75),                 // Signature Broker Profit Emerald
    gainContainer = Color(0xFFE6F7F4),        // Crisp Soft Mint
    onGainContainer = Color(0xFF00614F),
    loss = Color(0xFFE53935),                 // Signature Broker Loss Red
    lossContainer = Color(0xFFFDECEC),        // Crisp Soft Blush
    onLossContainer = Color(0xFFA61C19),
    neutral = Color(0xFF5A6675),
    neutralContainer = Color(0xFFF1F4F9),
    amber = Color(0xFFE67E00),
    amberContainer = Color(0xFFFFF4E5),
    onAmberContainer = Color(0xFF8F4700),
    livePulse = Color(0xFF00B894),
    heroText = Color(0xFFFFFFFF),
    heroSubtext = Color(0xFFE2E9FF),
    marketHeroStart = Color(0xFF2E47B8),
    marketHeroMid = Color(0xFF3F5BD9),
    marketHeroEnd = Color(0xFF5370F0),
    strategyHeroStart = Color(0xFF3347B0),
    strategyHeroMid = Color(0xFF475CE0),
    strategyHeroEnd = Color(0xFF5D72F2),
    calcProfitHeroStart = Color(0xFF008F75),
    calcProfitHeroEnd = Color(0xFF00A88A),
    calcLossHeroStart = Color(0xFFD93025),
    calcLossHeroEnd = Color(0xFFEA580C),
    intradayHeroStart = Color(0xFF283E9E),
    intradayHeroMid = Color(0xFF3F5BD9),
    intradayHeroEnd = Color(0xFF4C6BF2),
    cardBorder = Color(0xFFE6EAF2)
)

val DarkFinanceColors = FinanceColors(
    gain = Color(0xFF22C59B),
    gainContainer = Color(0xFF0E3A30),
    onGainContainer = Color(0xFF9DF2DA),
    loss = Color(0xFFFF6B6B),
    lossContainer = Color(0xFF4A1B1E),
    onLossContainer = Color(0xFFFFC9C9),
    neutral = Color(0xFF9AA5B5),
    neutralContainer = Color(0xFF232A38),
    amber = Color(0xFFFFB74D),
    amberContainer = Color(0xFF4A2E08),
    onAmberContainer = Color(0xFFFFE2B8),
    livePulse = Color(0xFF22C59B),
    heroText = Color(0xFFFFFFFF),
    heroSubtext = Color(0xFFDCE5FF),
    marketHeroStart = Color(0xFF1E2F7A),
    marketHeroMid = Color(0xFF2D43A6),
    marketHeroEnd = Color(0xFF3A55CC),
    strategyHeroStart = Color(0xFF26337A),
    strategyHeroMid = Color(0xFF3748A8),
    strategyHeroEnd = Color(0xFF475BD1),
    calcProfitHeroStart = Color(0xFF006F5B),
    calcProfitHeroEnd = Color(0xFF008A71),
    calcLossHeroStart = Color(0xFFB71C1C),
    calcLossHeroEnd = Color(0xFFC64700),
    intradayHeroStart = Color(0xFF1C2B6E),
    intradayHeroMid = Color(0xFF2C42A3),
    intradayHeroEnd = Color(0xFF3B56CC),
    cardBorder = Color(0xFF283142)
)

val LocalFinanceColors = staticCompositionLocalOf { LightFinanceColors }
