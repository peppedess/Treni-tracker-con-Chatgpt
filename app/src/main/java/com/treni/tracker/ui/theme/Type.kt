package com.treni.tracker.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Scala tipografica ispirata a Material 3 Expressive: rispetto alla
 * baseline, i titoli "eroici" (display/headline/title) hanno pesi piu'
 * marcati e un letter-spacing leggermente negativo che da' carattere,
 * mentre il corpo resta molto leggibile. L'obiettivo e' un contrasto
 * piu' espressivo tra gerarchie senza sacrificare la chiarezza.
 *
 * Nota: si usano i campi standard del Typography (non i *Emphasized,
 * ancora sperimentali nella material3 in uso) per non dipendere da API
 * che potrebbero cambiare tra le alpha.
 */
val TreniTypography = Typography(
    // Display: il titolone "Treni Tracker" in Home. Extra-bold, arioso.
    displaySmall = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 38.sp,
        lineHeight = 46.sp,
        letterSpacing = (-0.02).sp
    ),
    // Headline: ritardo in evidenza nel dettaglio, titoli di sezione forti.
    headlineSmall = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 25.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.015).sp
    ),
    // Title large: intestazioni di card e schermate.
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.01).sp
    ),
    // Title medium: numero treno, titoli compatti.
    titleMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp
    ),
    // Body: testo corrente, massima leggibilita'.
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.01.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.01.sp
    ),
    // Label: etichette e metadati. La small serve al grafico storico
    // e alle legende (aggiunta rispetto alla versione precedente).
    labelLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.02.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.04.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.04.sp
    )
)
