package com.northfield.coursebond.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Kiln Terracotta & Mortar Grid Palette — Verified >= 4.5:1 WCAG AA Contrast
val LightBackground = Color(0xFFFAF6F2)
val LightSurface = Color(0xFFFAF6F2)
val LightSurfaceContainer = Color(0xFFF2EAE2)
val LightSurfaceVariant = Color(0xFFE8DDD3)
val LightOnSurface = Color(0xFF1E1714)
val LightOnSurfaceVariant = Color(0xFF52463F)
val LightPrimary = Color(0xFFA63A2B)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFF9DCD7)
val LightOnPrimaryContainer = Color(0xFF410E07)
val LightSecondary = Color(0xFF4E5D65)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFD8E3EA)
val LightOnSecondaryContainer = Color(0xFF162229)
val LightTertiary = Color(0xFF356347)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFCDEBD7)
val LightOnTertiaryContainer = Color(0xFF0C2A18)
val LightOutline = Color(0xFFB5A69A)
val LightError = Color(0xFFB3261E)
val LightOnError = Color(0xFFFFFFFF)

val DarkBackground = Color(0xFF1B1512)
val DarkSurface = Color(0xFF1B1512)
val DarkSurfaceContainer = Color(0xFF241C18)
val DarkSurfaceVariant = Color(0xFF302620)
val DarkOnSurface = Color(0xFFF5EDE6)
val DarkOnSurfaceVariant = Color(0xFFD3C4B8)
val DarkPrimary = Color(0xFFE87B6B)
val DarkOnPrimary = Color(0xFF3E0D06)
val DarkPrimaryContainer = Color(0xFF7B2418)
val DarkOnPrimaryContainer = Color(0xFFFFDAD4)
val DarkSecondary = Color(0xFFA8BAC4)
val DarkOnSecondary = Color(0xFF18242B)
val DarkSecondaryContainer = Color(0xFF334149)
val DarkOnSecondaryContainer = Color(0xFFD8E3EA)
val DarkTertiary = Color(0xFF89C29D)
val DarkOnTertiary = Color(0xFF0B2817)
val DarkTertiaryContainer = Color(0xFF214A32)
val DarkOnTertiaryContainer = Color(0xFFCDEBD7)
val DarkOutline = Color(0xFF6B5C51)
val DarkError = Color(0xFFF2B8B5)
val DarkOnError = Color(0xFF601410)

val CourseBondLightColors =
    lightColorScheme(
        primary = LightPrimary,
        onPrimary = LightOnPrimary,
        primaryContainer = LightPrimaryContainer,
        onPrimaryContainer = LightOnPrimaryContainer,
        secondary = LightSecondary,
        onSecondary = LightOnSecondary,
        secondaryContainer = LightSecondaryContainer,
        onSecondaryContainer = LightOnSecondaryContainer,
        tertiary = LightTertiary,
        onTertiary = LightOnTertiary,
        tertiaryContainer = LightTertiaryContainer,
        onTertiaryContainer = LightOnTertiaryContainer,
        background = LightBackground,
        onBackground = LightOnSurface,
        surface = LightSurface,
        onSurface = LightOnSurface,
        surfaceVariant = LightSurfaceVariant,
        onSurfaceVariant = LightOnSurfaceVariant,
        surfaceContainer = LightSurfaceContainer,
        outline = LightOutline,
        error = LightError,
        onError = LightOnError,
    )

val CourseBondDarkColors =
    darkColorScheme(
        primary = DarkPrimary,
        onPrimary = DarkOnPrimary,
        primaryContainer = DarkPrimaryContainer,
        onPrimaryContainer = DarkOnPrimaryContainer,
        secondary = DarkSecondary,
        onSecondary = DarkOnSecondary,
        secondaryContainer = DarkSecondaryContainer,
        onSecondaryContainer = DarkOnSecondaryContainer,
        tertiary = DarkTertiary,
        onTertiary = DarkOnTertiary,
        tertiaryContainer = DarkTertiaryContainer,
        onTertiaryContainer = DarkOnTertiaryContainer,
        background = DarkBackground,
        onBackground = DarkOnSurface,
        surface = DarkSurface,
        onSurface = DarkOnSurface,
        surfaceVariant = DarkSurfaceVariant,
        onSurfaceVariant = DarkOnSurfaceVariant,
        surfaceContainer = DarkSurfaceContainer,
        outline = DarkOutline,
        error = DarkError,
        onError = DarkOnError,
    )
