package com.treni.tracker.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.treni.tracker.ui.TrenoDetailViewModel
import com.treni.tracker.ui.components.CardStoricoRitardi
import com.treni.tracker.ui.components.FermataRow
import com.treni.tracker.ui.theme.LocalTreniExtraColors

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalSharedTransitionApi::class
)
@Composable
fun TrenoDetailScreen(
    numeroTreno: String,
    stazionePartenzaCod: String,
    stazionePartenzaNome: String,
    stazioneDestinazioneNome: String?,
    timestampMs: Long,
    onIndietro: () -> Unit,
    viewModel: TrenoDetailViewModel = viewModel(),
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val extraColors = LocalTreniExtraColors.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val statoLista = rememberLazyListState()
    var scrollInizialeFatto by remember { mutableStateOf(false) }

    // Al primo caricamento delle fermate, scorre automaticamente fino
    // alla fermata corrente (quella col pallino pulsante), lasciando
    // una fermata di contesto sopra. Solo una volta: poi il controllo
    // dello scroll resta all'utente.
    LaunchedEffect(uiState.fermate) {
        if (!scrollInizialeFatto && uiState.fermate.isNotEmpty()) {
            val indice = uiState.fermate.indexOfLast { it.passata }
            if (indice >= 2) {
                statoLista.animateScrollToItem(indice - 1)
            }
            scrollInizialeFatto = true
        }
    }

    LaunchedEffect(Unit) {
        viewModel.inizializza(numeroTreno, stazionePartenzaCod, stazionePartenzaNome, stazioneDestinazioneNome, timestampMs)
    }

    LaunchedEffect(uiState.messaggio) {
        uiState.messaggio?.let {
            android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_SHORT).show()
            viewModel.consumaMessaggio()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(extraColors.surfaceDetail)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        TopAppBar(
            title = { Text("Treno $numeroTreno") },
            navigationIcon = {
                IconButton(onClick = onIndietro) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = extraColors.surfaceDetail
            )
        )

        // Stessa chiave della TrenoCard in Home: l'header eredita le bounds
        // della card e le espande (container transform).
        val headerCondiviso = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
            with(sharedTransitionScope) {
                Modifier.sharedBounds(
                    rememberSharedContentState(key = "treno-$numeroTreno"),
                    animatedVisibilityScope = animatedVisibilityScope
                )
            }
        } else {
            Modifier
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .then(headerCondiviso),
            shape = RoundedCornerShape(topStart = 40.dp, topEnd = 24.dp, bottomEnd = 40.dp, bottomStart = 24.dp),
            shadowElevation = 4.dp,
            color = Color.Transparent
        ) {
            Row(
                modifier = Modifier
                    .background(Brush.linearGradient(listOf(extraColors.gradPrimaryStart, extraColors.gradPrimaryEnd)))
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    uiState.categoria?.takeIf { it.isNotBlank() }?.let { cat ->
                        androidx.compose.material3.Surface(
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.22f),
                            modifier = Modifier.padding(bottom = 6.dp)
                        ) {
                            Text(
                                text = cat,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = uiState.tratta,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                    // Il ritardo in evidenza scorre come un contatore quando cambia
                    AnimatedContent(
                        targetState = uiState.testoRitardo,
                        transitionSpec = {
                            (fadeIn() + slideInVertically { altezza -> altezza / 2 }) togetherWith
                                (fadeOut() + slideOutVertically { altezza -> -altezza / 2 })
                        },
                        label = "testoRitardoHeader"
                    ) { testo ->
                        Text(
                            text = testo,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
                IconButton(onClick = {
                    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(android.content.Intent.EXTRA_TEXT, viewModel.testoPerCondivisione())
                    }
                    context.startActivity(android.content.Intent.createChooser(intent, "Condividi stato treno"))
                }) {
                    Icon(Icons.Filled.Share, contentDescription = "Condividi", tint = Color.White)
                }
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.alternaPreferito(numeroTreno, stazionePartenzaCod, stazionePartenzaNome, stazioneDestinazioneNome)
                    },
                    enabled = uiState.preferitoAbilitato
                ) {
                    // La stella fa "pop" elastico quando cambia stato
                    AnimatedContent(
                        targetState = uiState.giaPreferito,
                        transitionSpec = {
                            (scaleIn(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                initialScale = 0.4f
                            ) + fadeIn()) togetherWith (scaleOut(targetScale = 0.4f) + fadeOut())
                        },
                        label = "stellaPreferito"
                    ) { preferito ->
                        Icon(
                            if (preferito) Icons.Filled.Star else Icons.Filled.StarBorder,
                            contentDescription = "Preferito",
                            tint = Color.White
                        )
                    }
                }
            }
        }

        uiState.statistiche?.let { statistiche ->
            CardStoricoRitardi(
                statistiche = statistiche,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }

        // Il LoadingIndicator espressivo appare e scompare con una molla
        AnimatedVisibility(
            visible = uiState.caricamento,
            enter = fadeIn() + expandVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
            exit = fadeOut() + shrinkVertically()
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                LoadingIndicator(modifier = Modifier.padding(16.dp))
            }
        }

        // Indice della fermata corrente: l'ultima gia' passata dal treno.
        // Il suo pallino pulsa nella timeline.
        val indiceCorrente = uiState.fermate.indexOfLast { it.passata }

        LazyColumn(
            state = statoLista,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
        ) {
            itemsIndexed(
                uiState.fermate,
                key = { _, fermata -> fermata.stazione }
            ) { index, fermata ->
                FermataRow(
                    fermata = fermata,
                    isUltima = index == uiState.fermate.lastIndex,
                    isCorrente = index == indiceCorrente,
                    modifier = Modifier.animateItem()
                )
            }
        }
    }
}
