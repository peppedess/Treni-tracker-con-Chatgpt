package com.treni.tracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import com.treni.tracker.util.ThemeManager

private val LightColors = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    error = LightError,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant
)

private val DarkColors = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    error = DarkError,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant
)

/**
 * Tema principale dell'app, basato su Material 3 Expressive.
 *
 * La palette e' statica e deliberatamente sobria ("blu ferroviario
 * slate", definita in Color.kt): il dynamic color di Android 12+ e'
 * disattivato per garantire un aspetto professionale coerente,
 * indipendente dal wallpaper dell'utente.
 *
 * MaterialExpressiveTheme applica di default lo schema di movimento
 * espressivo: le animazioni di tutti i componenti Material 3 restano
 * "molleggiate" e vive — l'espressivita' vive nel movimento e nelle
 * forme, non nella saturazione dei colori.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TreniTrackerTheme(
    darkTheme: Boolean = temaSceltoEScuro(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val extraColors = if (darkTheme) DarkExtraColors else LightExtraColors

    CompositionLocalProvider(LocalTreniExtraColors provides extraColors) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            typography = TreniTypography,
            shapes = TreniShapes,
            content = content
        )
    }
}

/**
 * Determina se il tema attivo e' scuro, in base alla scelta salvata
 * dall'utente (Sistema/Chiaro/Scuro) in ThemeManager — non solo dal
 * tema di sistema, cosi' la preferenza esplicita viene sempre rispettata.
 */
@Composable
private fun temaSceltoEScuro(): Boolean {
    val context = LocalContext.current
    val tema = ThemeManager.leggiTema(context)
    return when (tema) {
        ThemeManager.TEMA_CHIARO -> false
        ThemeManager.TEMA_SCURO -> true
        else -> isSystemInDarkTheme()
    }
}
