package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Light Mode Core Palette (Calm Editorial Fintech)
val LightPrimary = Color(0xFF2842A8)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFDFE6FF)
val LightOnPrimaryContainer = Color(0xFF0E1D5B)

val LightSecondary = Color(0xFF0F766E)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFCFF5F0)
val LightOnSecondaryContainer = Color(0xFF063733)

val LightTertiary = Color(0xFF6D4C9E)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFEDE2FF)
val LightOnTertiaryContainer = Color(0xFF271347)

val LightBackground = Color(0xFFF6F7FB)
val LightOnBackground = Color(0xFF121826)
val LightSurface = Color(0xFFFFFFFF)
val LightOnSurface = Color(0xFF121826)
val LightSurfaceVariant = Color(0xFFECEFF6)
val LightOnSurfaceVariant = Color(0xFF525D73)
val LightOutline = Color(0xFFCBD2E1)
val LightOutlineVariant = Color(0xFFE3E7F0)
val LightError = Color(0xFFC83E4D)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFE5E8)
val LightOnErrorContainer = Color(0xFF6B1420)

// Dark Mode Core Palette (Deep Midnight Slate)
val DarkPrimary = Color(0xFF9FB6FF)
val DarkOnPrimary = Color(0xFF0B1C57)
val DarkPrimaryContainer = Color(0xFF1E327C)
val DarkOnPrimaryContainer = Color(0xFFDFE6FF)

val DarkSecondary = Color(0xFF5EEAD4)
val DarkOnSecondary = Color(0xFF04322E)
val DarkSecondaryContainer = Color(0xFF134541)
val DarkOnSecondaryContainer = Color(0xFFCFF5F0)

val DarkTertiary = Color(0xFFD2BCFF)
val DarkOnTertiary = Color(0xFF331B5B)
val DarkTertiaryContainer = Color(0xFF4B3278)
val DarkOnTertiaryContainer = Color(0xFFEDE2FF)

val DarkBackground = Color(0xFF0E121B)
val DarkOnBackground = Color(0xFFEAEFF8)
val DarkSurface = Color(0xFF161C29)
val DarkOnSurface = Color(0xFFEAEFF8)
val DarkSurfaceVariant = Color(0xFF20283A)
val DarkOnSurfaceVariant = Color(0xFFA2AEC6)
val DarkOutline = Color(0xFF37435B)
val DarkOutlineVariant = Color(0xFF263044)
val DarkError = Color(0xFFFF949E)
val DarkOnError = Color(0xFF560E18)
val DarkErrorContainer = Color(0xFF4D1A23)
val DarkOnErrorContainer = Color(0xFFFFD8DC)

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
    // Soft Indigo / Violet for Institutions
    institution = Color(0xFF4F46E5),
    institutionContainer = Color(0xFFEEF0FF),
    onInstitutionContainer = Color(0xFF2E288A),
    // Soft Teal for People (tratos informales)
    person = Color(0xFF0D9488),
    personContainer = Color(0xFFE6F8F5),
    onPersonContainer = Color(0xFF0B4F4A),
    // Soft Emerald Green for Settled (Liquidadas)
    settled = Color(0xFF15803D),
    settledContainer = Color(0xFFE7F8ED),
    onSettledContainer = Color(0xFF11522A),
    // Soft Coral Red for Overdue (Vencidas)
    overdue = Color(0xFFCF3C4F),
    overdueContainer = Color(0xFFFFECEF),
    onOverdueContainer = Color(0xFF7D1A28),
    // Warm Amber for Upcoming (Próximos 7-15 días)
    upcoming = Color(0xFFD97706),
    upcomingContainer = Color(0xFFFFF5E0),
    onUpcomingContainer = Color(0xFF783E06),
    // Hero Card Gradient
    heroStart = Color(0xFF1B2A6B),
    heroMid = Color(0xFF253B8E),
    heroEnd = Color(0xFF194B63),
    heroTextPrimary = Color(0xFFFFFFFF),
    heroTextSecondary = Color(0xFFD0DBF5),
    heroSurfaceOverlay = Color(0x26FFFFFF),
    cardBorder = Color(0xFFE4E8F2),
)

val DarkDebtSemanticColors = DebtSemanticColors(
    // Soft Indigo / Violet for Institutions
    institution = Color(0xFFA5B4FC),
    institutionContainer = Color(0xFF232852),
    onInstitutionContainer = Color(0xFFE0E7FF),
    // Soft Teal for People
    person = Color(0xFF5EEAD4),
    personContainer = Color(0xFF123735),
    onPersonContainer = Color(0xFFCCFBF1),
    // Soft Emerald Green for Settled
    settled = Color(0xFF6EE7B7),
    settledContainer = Color(0xFF123626),
    onSettledContainer = Color(0xFFD1FAE5),
    // Soft Coral Red for Overdue
    overdue = Color(0xFFFF9AA6),
    overdueContainer = Color(0xFF471B24),
    onOverdueContainer = Color(0xFFFFDCE0),
    // Warm Amber for Upcoming
    upcoming = Color(0xFFFCD34D),
    upcomingContainer = Color(0xFF3F2E12),
    onUpcomingContainer = Color(0xFFFEF3C7),
    // Hero Card Gradient
    heroStart = Color(0xFF182454),
    heroMid = Color(0xFF223370),
    heroEnd = Color(0xFF153D52),
    heroTextPrimary = Color(0xFFF8FAFF),
    heroTextSecondary = Color(0xFFBBC9EA),
    heroSurfaceOverlay = Color(0x22FFFFFF),
    cardBorder = Color(0xFF253047),
)
