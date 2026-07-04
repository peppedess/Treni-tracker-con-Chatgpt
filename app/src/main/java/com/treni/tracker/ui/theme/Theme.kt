package com.treni.tracker.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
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
 * Su Android 12+ i colori seguono il wallpaper (Material You), e non
 * solo per lo schema M3 standard: anche il gradiente hero, gli sfondi
 * per schermata e lo stato "in attesa" vengono derivati dal tema
 * dinamico, cosi' il cambio di sfondo si vede davvero in tutta l'app.
 *
 * Gli stati semantici (ritardo/anticipo/in orario) restano invece
 * statici e sobri: un treno in ritardo deve essere color mattone
 * qualunque sia il wallpaper.
 *
 * Sotto Android 12 si usa la palette statica "blu ferroviario slate"
 * definita in Color.kt.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TreniTrackerTheme(
    darkTheme: Boolean = temaSceltoEScuro(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val dinamicoDisponibile = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val colorScheme = when {
        dinamicoDisponibile && darkTheme -> dynamicDarkColorScheme(context)
        dinamicoDisponibile -> dynamicLightColorScheme(context)
        darkTheme -> DarkColors
        else -> LightColors
    }

    val base = if (darkTheme) DarkExtraColors else LightExtraColors
    val extraColors = if (dinamicoDisponibile) {
        // In dark il primario dinamico e' un tono chiaro: per il gradiente
        // hero (che ospita testo bianco) si usa primaryContainer, piu' scuro
        val inizioGradiente = if (darkTheme) colorScheme.primaryContainer else colorScheme.primary
        val fineGradiente = lerp(inizioGradiente, Color.Black, if (darkTheme) 0.30f else 0.22f)
        base.copy(
            gradPrimaryStart = inizioGradiente,
            gradPrimaryEnd = fineGradiente,
            surfaceHome = lerp(colorScheme.surface, colorScheme.primaryContainer, 0.10f),
            surfaceDetail = lerp(colorScheme.surface, colorScheme.tertiaryContainer, 0.10f),
            surfaceTratta = lerp(colorScheme.surface, colorScheme.secondaryContainer, 0.10f),
            gradPendingStart = colorScheme.surfaceVariant,
            gradPendingEnd = lerp(colorScheme.surfaceVariant, colorScheme.surface, 0.45f),
            cardPendingBg = colorScheme.surfaceVariant,
            cardPendingOn = colorScheme.onSurfaceVariant,
            statusPendingGrey = colorScheme.outline
        )
    } else {
        base
    }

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
