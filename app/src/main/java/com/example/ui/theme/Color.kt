/*
 * Apple iOS 26 / BitChord monochrome + OLED palette adapted from BitChord (GPL-3.0):
 * https://github.com/kushagrasinghx/BitChord
 */
package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Light Mode Core Palette (Apple iOS 26 / BitChord Clean White)
val LightPrimary = Color(0xFF000000)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFF2F2F7)
val LightOnPrimaryContainer = Color(0xFF000000)

val LightSecondary = Color(0xFF34C759)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFE7F8ED)
val LightOnSecondaryContainer = Color(0xFF0E5A27)

val LightTertiary = Color(0xFF007AFF)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFE5F1FF)
val LightOnTertiaryContainer = Color(0xFF003D80)

val LightBackground = Color(0xFFFFFFFF)
val LightOnBackground = Color(0xFF000000)
val LightSurface = Color(0xFFF7F7F9)
val LightOnSurface = Color(0xFF000000)
val LightSurfaceVariant = Color(0xFFF2F2F7)
val LightOnSurfaceVariant = Color(0xFF6E6E73)
val LightOutline = Color(0xFFE5E5EA)
val LightOutlineVariant = Color(0xFFEBEBF0)
val LightError = Color(0xFFFF3B30)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFEBEA)
val LightOnErrorContainer = Color(0xFF8C1D18)

// Dark Mode Core Palette (Apple iOS 26 / BitChord OLED Black)
val DarkPrimary = Color(0xFFFFFFFF)
val DarkOnPrimary = Color(0xFF000000)
val DarkPrimaryContainer = Color(0xFF1C1C1E)
val DarkOnPrimaryContainer = Color(0xFFFFFFFF)

val DarkSecondary = Color(0xFF30D158)
val DarkOnSecondary = Color(0xFF000000)
val DarkSecondaryContainer = Color(0xFF112E1A)
val DarkOnSecondaryContainer = Color(0xFF8BF0A3)

val DarkTertiary = Color(0xFF0A84FF)
val DarkOnTertiary = Color(0xFFFFFFFF)
val DarkTertiaryContainer = Color(0xFF0D2540)
val DarkOnTertiaryContainer = Color(0xFF8EC5FF)

val DarkBackground = Color(0xFF000000)
val DarkOnBackground = Color(0xFFFFFFFF)
val DarkSurface = Color(0xFF0D0D0F)
val DarkOnSurface = Color(0xFFFFFFFF)
val DarkSurfaceVariant = Color(0xFF1C1C1E)
val DarkOnSurfaceVariant = Color(0xFF8E8E93)
val DarkOutline = Color(0xFF2C2C2E)
val DarkOutlineVariant = Color(0xFF1F1F22)
val DarkError = Color(0xFFFF453A)
val DarkOnError = Color(0xFFFFFFFF)
val DarkErrorContainer = Color(0xFF3A1614)
val DarkOnErrorContainer = Color(0xFFFFB4AE)

@Immutable
data class DebtSemanticColors(
    val institution: Color,
    val institutionContainer: Color,
    val onInstitutionContainer: Color,
    val person: Color,
    val personContainer: Color,
    val onPersonContainer: Color,
    val settled: Color,
    val settledContainer: Color,
    val onSettledContainer: Color,
    val overdue: Color,
    val overdueContainer: Color,
    val onOverdueContainer: Color,
    val upcoming: Color,
    val upcomingContainer: Color,
    val onUpcomingContainer: Color,
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    val heroTextPrimary: Color,
    val heroTextSecondary: Color,
    val heroSurfaceOverlay: Color,
    val cardBorder: Color,
)

val LightDebtSemanticColors = DebtSemanticColors(
    institution = Color(0xFF007AFF),
    institutionContainer = Color(0xFFEAF3FF),
    onInstitutionContainer = Color(0xFF004099),
    person = Color(0xFF1C1C1E),
    personContainer = Color(0xFFEBEBF0),
    onPersonContainer = Color(0xFF1C1C1E),
    settled = Color(0xFF248A3D),
    settledContainer = Color(0xFFE7F8ED),
    onSettledContainer = Color(0xFF125424),
    overdue = Color(0xFFFF3B30),
    overdueContainer = Color(0xFFFFEBEA),
    onOverdueContainer = Color(0xFF8C1D18),
    upcoming = Color(0xFFFF9500),
    upcomingContainer = Color(0xFFFFF4E5),
    onUpcomingContainer = Color(0xFF7D4900),
    // Apple Wallet / Card Obsidian Hero
    heroStart = Color(0xFF111113),
    heroMid = Color(0xFF1C1C1F),
    heroEnd = Color(0xFF26262B),
    heroTextPrimary = Color(0xFFFFFFFF),
    heroTextSecondary = Color(0xFFA1A1A6),
    heroSurfaceOverlay = Color(0x26FFFFFF),
    cardBorder = Color(0xFFE5E5EA),
)

val DarkDebtSemanticColors = DebtSemanticColors(
    institution = Color(0xFF0A84FF),
    institutionContainer = Color(0xFF0E2440),
    onInstitutionContainer = Color(0xFF8EC5FF),
    person = Color(0xFFFFFFFF),
    personContainer = Color(0xFF2C2C2E),
    onPersonContainer = Color(0xFFFFFFFF),
    settled = Color(0xFF30D158),
    settledContainer = Color(0xFF112E1A),
    onSettledContainer = Color(0xFF8BF0A3),
    overdue = Color(0xFFFF453A),
    overdueContainer = Color(0xFF3A1614),
    onOverdueContainer = Color(0xFFFFB4AE),
    upcoming = Color(0xFFFF9F0A),
    upcomingContainer = Color(0xFF3A2608),
    onUpcomingContainer = Color(0xFFFFD699),
    // BitChord / Apple Wallet Vibrant Elevated Dark Hero (pops cleanly off #000000 OLED)
    heroStart = Color(0xFF1C1C22),
    heroMid = Color(0xFF23222B),
    heroEnd = Color(0xFF2B2433),
    heroTextPrimary = Color(0xFFFFFFFF),
    heroTextSecondary = Color(0xFF8E8E93),
    heroSurfaceOverlay = Color(0x22FFFFFF),
    cardBorder = Color(0xFF2C2C2E),
)
