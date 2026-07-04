package com.treni.tracker.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.treni.tracker.ui.RicercaTrattaViewModel
import com.treni.tracker.ui.components.CampoConSuggerimenti
import com.treni.tracker.ui.components.PartenzaCard
import com.treni.tracker.ui.theme.LocalTreniExtraColors
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RicercaTrattaScreen(
    onIndietro: () -> Unit,
    viewModel: RicercaTrattaViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val extraColors = LocalTreniExtraColors.current
    val context = LocalContext.current

    var partenza by remember { mutableStateOf("") }
    var destinazione by remember { mutableStateOf("") }
    var suggerimentiPartenzaVisibili by remember { mutableStateOf(true) }
    var suggerimentiDestinazioneVisibili by remember { mutableStateOf(true) }

    LaunchedEffect(uiState.messaggio) {
        uiState.messaggio?.let {
            android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_SHORT).show()
            viewModel.consumaMessaggio()
        }
    }

    LaunchedEffect(uiState.trenoAggiunto) {
        if (uiState.trenoAggiunto) {
            viewModel.consumaTrenoAggiunto()
            onIndietro()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(extraColors.surfaceTratta)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        TopAppBar(
            title = { Text("Cerca per tratta") },
            navigationIcon = {
                IconButton(onClick = onIndietro) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = extraColors.surfaceTratta
            )
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            shape = RoundedCornerShape(28.dp),
            shadowElevation = 4.dp,
            color = Color.Transparent
        ) {
            Column(
                modifier = Modifier
                    .background(Brush.linearGradient(listOf(extraColors.gradPrimaryStart, extraColors.gradPrimaryEnd)))
                    .padding(20.dp)
            ) {
                CampoConSuggerimenti(
                    valore = partenza,
                    onValoreChange = {
                        partenza = it
                        suggerimentiPartenzaVisibili = true
                        viewModel.aggiornaSuggerimentiPartenza(it)
                    },
                    onSuggerimentoScelto = {
                        partenza = it
                        suggerimentiPartenzaVisibili = false
                    },
                    suggerimenti = if (suggerimentiPartenzaVisibili) uiState.suggerimentiPartenza else emptyList(),
                    label = "Stazione di partenza"
                )

                CampoConSuggerimenti(
                    valore = destinazione,
                    onValoreChange = {
                        destinazione = it
                        suggerimentiDestinazioneVisibili = true
                        viewModel.aggiornaSuggerimentiDestinazione(it)
                    },
                    onSuggerimentoScelto = {
                        destinazione = it
                        suggerimentiDestinazioneVisibili = false
                    },
                    suggerimenti = if (suggerimentiDestinazioneVisibili) uiState.suggerimentiDestinazione else emptyList(),
                    label = "Stazione di arrivo",
                    modifier = Modifier.padding(top = 16.dp)
                )

                // Squish elastico alla pressione, come il bottone Cerca della Home
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (isPressed) 0.94f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "scaleBottoneCercaTratta"
                )

                Button(
                    onClick = {
                        suggerimentiPartenzaVisibili = false
                        suggerimentiDestinazioneVisibili = false
                        viewModel.cercaTratta(partenza, destinazione)
                    },
                    interactionSource = interactionSource,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp)
                        .height(56.dp)
                        .graphicsLayer { scaleX = scale; scaleY = scale },
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                    Text("Cerca")
                }

                // Loader espressivo con apparizione a molla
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
                        LoadingIndicator(
                            color = Color.White,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                }
            }
        }

        // Il messaggio "nessun risultato" appare e scompare in morbidezza
        AnimatedVisibility(
            visible = uiState.messaggioVuoto != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Text(
                text = uiState.messaggioVuoto.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 16.dp),
                textAlign = TextAlign.Center
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
        ) {
            itemsIndexed(uiState.risultati) { index, partenzaTreno ->
                // Entrata a cascata: ogni card entra dal basso con un piccolo
                // ritardo progressivo (solo le prime, per non rallentare lo
                // scroll). graphicsLayer riserva subito lo spazio, quindi la
                // lista non "salta" durante la cascata.
                var visibile by remember(uiState.risultati) { mutableStateOf(false) }
                LaunchedEffect(uiState.risultati) {
                    if (index < 7) delay(index * 45L)
                    visibile = true
                }
                val alfa by animateFloatAsState(
                    targetValue = if (visibile) 1f else 0f,
                    animationSpec = tween(durationMillis = 250),
                    label = "alfaRisultato"
                )
                val traslazione by animateFloatAsState(
                    targetValue = if (visibile) 0f else 24f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "traslazioneRisultato"
                )
                Box(
                    modifier = Modifier
                        .padding(bottom = 12.dp)
                        .graphicsLayer {
                            alpha = alfa
                            translationY = traslazione.dp.toPx()
                        }
                ) {
                    PartenzaCard(
                        partenza = partenzaTreno,
                        onAggiungi = { viewModel.aggiungiTreno(partenzaTreno) }
                    )
                }
            }
        }
    }
}
