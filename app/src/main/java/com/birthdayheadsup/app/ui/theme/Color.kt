package com.birthdayheadsup.app.ui.theme

import androidx.compose.ui.graphics.Color
import com.birthdayheadsup.app.data.model.AccentColor

data class AccentPalette(
    val lightPrimary: Color,
    val lightContainer: Color,
    val lightOnContainer: Color,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkContainer: Color,
    val darkOnContainer: Color,
    val lightSecondary: Color,
    val lightSecondaryContainer: Color,
    val lightOnSecondaryContainer: Color,
    val darkSecondary: Color,
    val darkOnSecondary: Color,
    val darkSecondaryContainer: Color,
    val darkOnSecondaryContainer: Color,
    val swatch: Color = lightPrimary
)

val AccentPalettes: Map<AccentColor, AccentPalette> = mapOf(
    AccentColor.OCEAN to AccentPalette(
        lightPrimary = Color(0xFF2563EB),
        lightContainer = Color(0xFFDBEAFE),
        lightOnContainer = Color(0xFF1E3A8A),
        darkPrimary = Color(0xFF60A5FA),
        darkOnPrimary = Color(0xFF0B2545),
        darkContainer = Color(0xFF172554),
        darkOnContainer = Color(0xFFDBEAFE),
        lightSecondary = Color(0xFF7C3AED),
        lightSecondaryContainer = Color(0xFFEDE9FE),
        lightOnSecondaryContainer = Color(0xFF4C1D95),
        darkSecondary = Color(0xFFA78BFA),
        darkOnSecondary = Color(0xFF2E1065),
        darkSecondaryContainer = Color(0xFF2E1065),
        darkOnSecondaryContainer = Color(0xFFEDE9FE)
    ),
    AccentColor.INDIGO to AccentPalette(
        lightPrimary = Color(0xFF4F46E5),
        lightContainer = Color(0xFFE0E7FF),
        lightOnContainer = Color(0xFF312E81),
        darkPrimary = Color(0xFF818CF8),
        darkOnPrimary = Color(0xFF1E1B4B),
        darkContainer = Color(0xFF1E1B4B),
        darkOnContainer = Color(0xFFE0E7FF),
        lightSecondary = Color(0xFF0D9488),
        lightSecondaryContainer = Color(0xFFCCFBF1),
        lightOnSecondaryContainer = Color(0xFF134E4A),
        darkSecondary = Color(0xFF2DD4BF),
        darkOnSecondary = Color(0xFF042F2E),
        darkSecondaryContainer = Color(0xFF134E4A),
        darkOnSecondaryContainer = Color(0xFFCCFBF1)
    ),
    AccentColor.VIOLET to AccentPalette(
        lightPrimary = Color(0xFF7C3AED),
        lightContainer = Color(0xFFEDE9FE),
        lightOnContainer = Color(0xFF4C1D95),
        darkPrimary = Color(0xFFA78BFA),
        darkOnPrimary = Color(0xFF2E1065),
        darkContainer = Color(0xFF2E1065),
        darkOnContainer = Color(0xFFEDE9FE),
        lightSecondary = Color(0xFF2563EB),
        lightSecondaryContainer = Color(0xFFDBEAFE),
        lightOnSecondaryContainer = Color(0xFF1E3A8A),
        darkSecondary = Color(0xFF60A5FA),
        darkOnSecondary = Color(0xFF172554),
        darkSecondaryContainer = Color(0xFF172554),
        darkOnSecondaryContainer = Color(0xFFDBEAFE)
    ),
    AccentColor.TEAL to AccentPalette(
        lightPrimary = Color(0xFF0D9488),
        lightContainer = Color(0xFFCCFBF1),
        lightOnContainer = Color(0xFF134E4A),
        darkPrimary = Color(0xFF2DD4BF),
        darkOnPrimary = Color(0xFF042F2E),
        darkContainer = Color(0xFF134E4A),
        darkOnContainer = Color(0xFFCCFBF1),
        lightSecondary = Color(0xFF4F46E5),
        lightSecondaryContainer = Color(0xFFE0E7FF),
        lightOnSecondaryContainer = Color(0xFF312E81),
        darkSecondary = Color(0xFF818CF8),
        darkOnSecondary = Color(0xFF1E1B4B),
        darkSecondaryContainer = Color(0xFF1E1B4B),
        darkOnSecondaryContainer = Color(0xFFE0E7FF)
    ),
    AccentColor.EMERALD to AccentPalette(
        lightPrimary = Color(0xFF059669),
        lightContainer = Color(0xFFD1FAE5),
        lightOnContainer = Color(0xFF064E3B),
        darkPrimary = Color(0xFF34D399),
        darkOnPrimary = Color(0xFF022C22),
        darkContainer = Color(0xFF064E3B),
        darkOnContainer = Color(0xFFD1FAE5),
        lightSecondary = Color(0xFF2563EB),
        lightSecondaryContainer = Color(0xFFDBEAFE),
        lightOnSecondaryContainer = Color(0xFF1E3A8A),
        darkSecondary = Color(0xFF60A5FA),
        darkOnSecondary = Color(0xFF172554),
        darkSecondaryContainer = Color(0xFF172554),
        darkOnSecondaryContainer = Color(0xFFDBEAFE)
    ),
    AccentColor.AMBER to AccentPalette(
        lightPrimary = Color(0xFFD97706),
        lightContainer = Color(0xFFFEF3C7),
        lightOnContainer = Color(0xFF78350F),
        darkPrimary = Color(0xFFFBBF24),
        darkOnPrimary = Color(0xFF451A03),
        darkContainer = Color(0xFF451A03),
        darkOnContainer = Color(0xFFFEF3C7),
        lightSecondary = Color(0xFF0D9488),
        lightSecondaryContainer = Color(0xFFCCFBF1),
        lightOnSecondaryContainer = Color(0xFF134E4A),
        darkSecondary = Color(0xFF2DD4BF),
        darkOnSecondary = Color(0xFF042F2E),
        darkSecondaryContainer = Color(0xFF134E4A),
        darkOnSecondaryContainer = Color(0xFFCCFBF1)
    ),
    AccentColor.CORAL to AccentPalette(
        lightPrimary = Color(0xFFEA580C),
        lightContainer = Color(0xFFFFEDD5),
        lightOnContainer = Color(0xFF7C2D12),
        darkPrimary = Color(0xFFFB923C),
        darkOnPrimary = Color(0xFF431407),
        darkContainer = Color(0xFF431407),
        darkOnContainer = Color(0xFFFFEDD5),
        lightSecondary = Color(0xFF4F46E5),
        lightSecondaryContainer = Color(0xFFE0E7FF),
        lightOnSecondaryContainer = Color(0xFF312E81),
        darkSecondary = Color(0xFF818CF8),
        darkOnSecondary = Color(0xFF1E1B4B),
        darkSecondaryContainer = Color(0xFF1E1B4B),
        darkOnSecondaryContainer = Color(0xFFE0E7FF)
    ),
    AccentColor.ROSE to AccentPalette(
        lightPrimary = Color(0xFFE11D48),
        lightContainer = Color(0xFFFFE4E6),
        lightOnContainer = Color(0xFF881337),
        darkPrimary = Color(0xFFFB7185),
        darkOnPrimary = Color(0xFF4C0519),
        darkContainer = Color(0xFF4C0519),
        darkOnContainer = Color(0xFFFFE4E6),
        lightSecondary = Color(0xFF7C3AED),
        lightSecondaryContainer = Color(0xFFEDE9FE),
        lightOnSecondaryContainer = Color(0xFF4C1D95),
        darkSecondary = Color(0xFFA78BFA),
        darkOnSecondary = Color(0xFF2E1065),
        darkSecondaryContainer = Color(0xFF2E1065),
        darkOnSecondaryContainer = Color(0xFFEDE9FE)
    )
)

// Warm Gold tertiary (Favourites & Today highlights)
val GoldTertiary = Color(0xFFD97706)
val GoldTertiaryDark = Color(0xFFFBBF24)
val GoldContainerLight = Color(0xFFFEF3C7)
val GoldContainerDark = Color(0xFF451A03)

// Clean White Light Surfaces
val LightBackground = Color(0xFFFFFFFF)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFF4F5F9)
val LightSurfaceContainer = Color(0xFFF8F9FC)
val LightOutline = Color(0xFFE5E7EB)
val LightOnSurface = Color(0xFF111827)
val LightOnSurfaceVariant = Color(0xFF6B7280)

// Rich Dark Surfaces
val DarkBackground = Color(0xFF0E0F14)
val DarkSurface = Color(0xFF151720)
val DarkSurfaceVariant = Color(0xFF1E212E)
val DarkSurfaceContainer = Color(0xFF191C26)
val DarkOutline = Color(0xFF2D3142)
val DarkOnSurface = Color(0xFFF3F4F6)
val DarkOnSurfaceVariant = Color(0xFF9CA3AF)

// Deterministic avatar palette
val AvatarPalette = listOf(
    Color(0xFF2563EB),
    Color(0xFF7C3AED),
    Color(0xFF0D9488),
    Color(0xFF059669),
    Color(0xFFD97706),
    Color(0xFFEA580C),
    Color(0xFF4F46E5),
    Color(0xFFE11D48)
)
