package com.treni.tracker.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Card
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.json.Json

class MainActivity : ComponentActivity() {

    private val json = Json { ignoreUnknownKeys = true }
    private var onNuoviTreni: ((List<TrenoWear>) -> Unit)? = null

    // Ascolta gli aggiornamenti spinti dal telefono sul Data Layer
    private val listener = DataClient.OnDataChangedListener { eventi: DataEventBuffer ->
        for (evento in eventi) {
            val item = evento.dataItem
            if (item.uri.path == WearPaths.PERCORSO_TRENI) {
                val dataMap = DataMapItem.fromDataItem(item).dataMap
                val jsonStr = dataMap.getString(WearPaths.CHIAVE_PAYLOAD) ?: continue
                val payload = runCatching { json.decodeFromString<TreniWearPayload>(jsonStr) }.getOrNull()
                if (payload != null) onNuoviTreni?.invoke(payload.treni)
            }
        }
        eventi.release()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var treni by remember { mutableStateOf<List<TrenoWear>?>(null) }
            onNuoviTreni = { treni = it }

            // Al primo avvio recupera l'ultimo dato gia' presente nel
            // Data Layer, senza aspettare un nuovo ciclo del telefono
            LaunchedEffectCaricaIniziale { treni = it }

            SchermataTreni(treni)
        }
    }

    override fun onResume() {
        super.onResume()
        Wearable.getDataClient(this).addListener(listener)
    }

    override fun onPause() {
        super.onPause()
        Wearable.getDataClient(this).removeListener(listener)
    }

    @Composable
    private fun LaunchedEffectCaricaIniziale(onCaricati: (List<TrenoWear>) -> Unit) {
        androidx.compose.runtime.LaunchedEffect(Unit) {
            runCatching {
                val client = Wearable.getDataClient(this@MainActivity)
                val buffer = client.dataItems.await()
                for (item in buffer) {
                    if (item.uri.path == WearPaths.PERCORSO_TRENI) {
                        val dataMap = DataMapItem.fromDataItem(item).dataMap
                        val jsonStr = dataMap.getString(WearPaths.CHIAVE_PAYLOAD)
                        if (jsonStr != null) {
                            json.decodeFromString<TreniWearPayload>(jsonStr).let { onCaricati(it.treni) }
                        }
                    }
                }
                buffer.release()
            }
        }
    }
}

@Composable
private fun SchermataTreni(treni: List<TrenoWear>?) {
    MaterialTheme {
        val statoLista = rememberScalingLazyListState()
        TimeText()
        when {
            treni == null -> MessaggioCentrale("Caricamento…")
            treni.isEmpty() -> MessaggioCentrale("Nessun treno monitorato.\nAggiungine uno dal telefono.")
            else -> ScalingLazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = statoLista,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    Text(
                        text = "Treni Tracker",
                        style = MaterialTheme.typography.title3,
                        color = MaterialTheme.colors.primary,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                items(treni) { treno ->
                    CardTreno(treno)
                }
            }
        }
    }
}

@Composable
private fun CardTreno(treno: TrenoWear) {
    val ritardo = treno.ritardo
    val testoStato = when {
        ritardo == null -> "In attesa"
        ritardo > 0 -> "+$ritardo min"
        ritardo < 0 -> "$ritardo min"
        else -> "In orario"
    }
    val coloreStato = when {
        ritardo == null -> Color(0xFF9AA0A6)
        ritardo > 0 -> Color(0xFFD08983)
        ritardo < 0 -> Color(0xFF8FB2D4)
        else -> Color(0xFF8CBF9F)
    }

    Card(onClick = {}, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            androidx.compose.foundation.layout.Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val etichettaTreno = treno.categoria?.takeIf { it.isNotBlank() }
                    ?.let { "$it ${treno.numeroTreno}" } ?: treno.numeroTreno
                Text(
                    text = etichettaTreno,
                    style = MaterialTheme.typography.button,
                    color = MaterialTheme.colors.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = testoStato,
                    style = MaterialTheme.typography.caption1,
                    color = coloreStato
                )
            }
            Text(
                text = "${treno.partenza} → ${treno.destinazione ?: "?"}",
                style = MaterialTheme.typography.caption2,
                color = MaterialTheme.colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            treno.ultimaStazione?.let { ultima ->
                Text(
                    text = "Ultima: $ultima",
                    style = MaterialTheme.typography.caption2,
                    color = MaterialTheme.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MessaggioCentrale(testo: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = testo,
            style = MaterialTheme.typography.body2,
            color = MaterialTheme.colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
