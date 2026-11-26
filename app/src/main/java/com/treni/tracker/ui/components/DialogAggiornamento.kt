package com.treni.tracker.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.treni.tracker.update.Aggiornamento

/**
 * Dialogo Compose (Material 3) che avvisa della disponibilita' di un
 * aggiornamento. "Scarica" apre il link all'APK nel browser; "Più tardi"
 * chiude senza insistere. Coerente col linguaggio Expressive dell'app.
 */
@Composable
fun DialogAggiornamento(
    aggiornamento: Aggiornamento,
    onScarica: () -> Unit,
    onPiuTardi: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onPiuTardi,
        icon = {
            Icon(Icons.Filled.Download, contentDescription = null)
        },
        title = { Text("Aggiornamento disponibile") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = "È disponibile la versione ${aggiornamento.versioneNome}.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (aggiornamento.note.isNotBlank()) {
                    Text(
                        text = "Novità:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                    Text(
                        text = aggiornamento.note.trim(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onScarica) {
                Icon(
                    Icons.Filled.Download,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text("Scarica")
            }
        },
        dismissButton = {
            TextButton(onClick = onPiuTardi) {
                Text("Più tardi")
            }
        }
    )
}
