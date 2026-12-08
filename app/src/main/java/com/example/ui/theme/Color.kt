package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light ("Colorful Standard Minimalistic") Material 3 Palette
val LightPrimary = Color(0xFF2563EB)          // Vibrant Cobalt Blue
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFDBEAFE) // Soft Sky Blue
val LightOnPrimaryContainer = Color(0xFF1E3A8A)

val LightSecondary = Color(0xFFEA580C)        // Lively Coral Orange
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFFFEDD5) // Soft Peach
val LightOnSecondaryContainer = Color(0xFF7C2D12)

val LightTertiary = Color(0xFF7C3AED)         // Crisp Royal Violet
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFEDE9FE) // Soft Lavender
val LightOnTertiaryContainer = Color(0xFF4C1D95)

val LightBackground = Color(0xFFF8FAFC)       // Clean Minimalist Porcelain
val LightOnBackground = Color(0xFF0F172A)
val LightSurface = Color(0xFFFFFFFF)          // Pure Crisp White Cards
val LightOnSurface = Color(0xFF0F172A)
val LightSurfaceVariant = Color(0xFFF1F5F9)   // Airy Cool Tint
val LightOnSurfaceVariant = Color(0xFF475569)
val LightOutline = Color(0xFFCBD5E1)
val LightOutlineVariant = Color(0xFFE2E8F0)

val LightError = Color(0xFFE11D48)            // Crisp Rose Red
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFE4E6)
val LightOnErrorContainer = Color(0xFF881337)

// Dark ("Colorful Minimalist Dark") Material 3 Palette
val DarkPrimary = Color(0xFF60A5FA)
val DarkOnPrimary = Color(0xFF0B2559)
val DarkPrimaryContainer = Color(0xFF1E3A8A)
val DarkOnPrimaryContainer = Color(0xFFDBEAFE)

val DarkSecondary = Color(0xFFFB923C)
val DarkOnSecondary = Color(0xFF431407)
val DarkSecondaryContainer = Color(0xFF7C2D12)
val DarkOnSecondaryContainer = Color(0xFFFFEDD5)

val DarkTertiary = Color(0xFFA78BFA)
val DarkOnTertiary = Color(0xFF2E1065)
val DarkTertiaryContainer = Color(0xFF4C1D95)
val DarkOnTertiaryContainer = Color(0xFFEDE9FE)

val DarkBackground = Color(0xFF0F172A)        // Clean Slate Midnight
val DarkOnBackground = Color(0xFFF1F5F9)
val DarkSurface = Color(0xFF182235)           // Elevated Minimalist Slate
val DarkOnSurface = Color(0xFFF1F5F9)
val DarkSurfaceVariant = Color(0xFF223047)
val DarkOnSurfaceVariant = Color(0xFF94A3B8)
val DarkOutline = Color(0xFF334155)
val DarkOutlineVariant = Color(0xFF263449)

val DarkError = Color(0xFFFB7185)
val DarkOnError = Color(0xFF4C0519)
val DarkErrorContainer = Color(0xFF881337)
val DarkOnErrorContainer = Color(0xFFFFE4E6)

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
    gain = Color(0xFF059669),
    gainContainer = Color(0xFFD1FAE5),
    onGainContainer = Color(0xFF065F46),
    loss = Color(0xFFE11D48),
    lossContainer = Color(0xFFFFE4E6),
    onLossContainer = Color(0xFF9F1239),
    neutral = Color(0xFF475569),
    neutralContainer = Color(0xFFF1F5F9),
    amber = Color(0xFFD97706),
    amberContainer = Color(0xFFFEF3C7),
    onAmberContainer = Color(0xFF92400E),
    livePulse = Color(0xFF34D399),
    heroText = Color(0xFFFFFFFF),
    heroSubtext = Color(0xFFE0ECFF),
    marketHeroStart = Color(0xFF2563EB),
    marketHeroMid = Color(0xFF4F46E5),
    marketHeroEnd = Color(0xFF0EA5E9),
    strategyHeroStart = Color(0xFF7C3AED),
    strategyHeroMid = Color(0xFF6366F1),
    strategyHeroEnd = Color(0xFF2563EB),
    calcProfitHeroStart = Color(0xFF059669),
    calcProfitHeroEnd = Color(0xFF0284C7),
    calcLossHeroStart = Color(0xFFE11D48),
    calcLossHeroEnd = Color(0xFFEA580C),
    intradayHeroStart = Color(0xFF0F766E),
    intradayHeroMid = Color(0xFF0284C7),
    intradayHeroEnd = Color(0xFF4F46E5),
    cardBorder = Color(0xFFE6ECF5)
)

val DarkFinanceColors = FinanceColors(
    gain = Color(0xFF34D399),
    gainContainer = Color(0xFF064E3B),
    onGainContainer = Color(0xFFA7F3D0),
    loss = Color(0xFFFB7185),
    lossContainer = Color(0xFF7F1D1D),
    onLossContainer = Color(0xFFFECDD3),
    neutral = Color(0xFF94A3B8),
    neutralContainer = Color(0xFF1E293B),
    amber = Color(0xFFFBBF24),
    amberContainer = Color(0xFF78350F),
    onAmberContainer = Color(0xFFFEF3C7),
    livePulse = Color(0xFF34D399),
    heroText = Color(0xFFFFFFFF),
    heroSubtext = Color(0xFFDBEAFE),
    marketHeroStart = Color(0xFF1D4ED8),
    marketHeroMid = Color(0xFF4338CA),
    marketHeroEnd = Color(0xFF0369A1),
    strategyHeroStart = Color(0xFF6D28D9),
    strategyHeroMid = Color(0xFF4F46E5),
    strategyHeroEnd = Color(0xFF1D4ED8),
    calcProfitHeroStart = Color(0xFF047857),
    calcProfitHeroEnd = Color(0xFF0369A1),
    calcLossHeroStart = Color(0xFFBE123C),
    calcLossHeroEnd = Color(0xFFC2410C),
    intradayHeroStart = Color(0xFF0D9488),
    intradayHeroMid = Color(0xFF0369A1),
    intradayHeroEnd = Color(0xFF4338CA),
    cardBorder = Color(0xFF28354C)
)

val LocalFinanceColors = staticCompositionLocalOf { LightFinanceColors }
