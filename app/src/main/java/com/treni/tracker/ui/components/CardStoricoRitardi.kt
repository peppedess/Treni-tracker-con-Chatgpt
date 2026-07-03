package com.treni.tracker.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.treni.tracker.ui.StatisticheTreno
import com.treni.tracker.ui.theme.LocalTreniExtraColors

/**
 * Card statistiche storico ritardi: tre metriche affiancate con numero
 * grande in evidenza e etichetta sotto. All'apertura i numeri "contano"
 * da zero al valore reale, e il colore della percentuale attraversa le
 * soglie semantiche (verde/giallo/rosso) durante il conteggio.
 */
@Composable
fun CardStoricoRitardi(
    statistiche: StatisticheTreno,
    modifier: Modifier = Modifier
) {
    val extraColors = LocalTreniExtraColors.current

    // All'apertura della schermata i contatori partono da zero
    var avviato by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { avviato = true }

    val corseAnimate by animateIntAsState(
        targetValue = if (avviato) statistiche.numCorse else 0,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "contatoreCorse"
    )
    val ritardoMedioAnimato by animateFloatAsState(
        targetValue = if (avviato) statistiche.ritardoMedio.toFloat() else 0f,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "contatoreRitardoMedio"
    )
    val percAnimata by animateIntAsState(
        targetValue = if (avviato) statistiche.percentualeRitardo else 0,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "contatorePercentuale"
    )

    // Il colore segue il valore animato, cosi' attraversa le soglie
    // durante il conteggio invece di scattare al colore finale
    val coloreTargetRitardo: Color = when {
        percAnimata >= 50 -> extraColors.statusLate
        percAnimata >= 20 -> extraColors.cardPendingOn
        else -> extraColors.statusOntime
    }
    val coloreRitardo by animateColorAsState(
        targetValue = coloreTargetRitardo,
        animationSpec = tween(durationMillis = 300),
        label = "coloreRitardo"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "STORICO RITARDI",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatisticaSingola(
                    valore = "$corseAnimate",
                    etichetta = "corse",
                    colore = MaterialTheme.colorScheme.onSurface
                )

                Box(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .width(1.dp)
                        .height(40.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )

                StatisticaSingola(
                    valore = "%.1f".format(ritardoMedioAnimato),
                    etichetta = "min medi",
                    colore = MaterialTheme.colorScheme.onSurface
                )

                Box(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .width(1.dp)
                        .height(40.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )

                StatisticaSingola(
                    valore = "$percAnimata%",
                    etichetta = "in ritardo",
                    colore = coloreRitardo
                )
            }
        }
    }
}

@Composable
private fun StatisticaSingola(valore: String, etichetta: String, colore: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = valore,
            style = MaterialTheme.typography.headlineSmall,
            color = colore,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = etichetta,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}
