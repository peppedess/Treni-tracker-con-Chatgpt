package com.treni.tracker.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.treni.tracker.util.ThemeManager

/**
 * Dialogo Compose (Material 3) per la scelta del tema chiaro/scuro/sistema,
 * al posto del vecchio AlertDialog di sistema. Coerente col linguaggio
 * Expressive del resto dell'app: forme arrotondate, RadioButton M3,
 * selezione con feedback immediato.
 *
 * La conferma restituisce il tema scelto: la MainActivity lo salva e si
 * ricrea per applicarlo.
 */
@Composable
fun DialogSceltaTema(
    temaCorrente: Int,
    onConferma: (Int) -> Unit,
    onAnnulla: () -> Unit
) {
    val opzioni = listOf(
        ThemeManager.TEMA_SISTEMA to "Sistema (automatico)",
        ThemeManager.TEMA_CHIARO to "Sempre chiaro",
        ThemeManager.TEMA_SCURO to "Sempre scuro"
    )
    var selezione by remember { mutableIntStateOf(temaCorrente) }

    AlertDialog(
        onDismissRequest = onAnnulla,
        title = { Text("Tema dell'app") },
        text = {
            Column {
                opzioni.forEach { (valore, etichetta) ->
                    val selezionato = selezione == valore
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selezionato) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .selectable(
                                selected = selezionato,
                                onClick = { selezione = valore }
                            )
                    ) {
                        androidx.compose.foundation.layout.Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            RadioButton(
                                selected = selezionato,
                                onClick = { selezione = valore }
                            )
                            Text(
                                text = etichetta,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConferma(selezione) }) {
                Text("Applica")
            }
        },
        dismissButton = {
            TextButton(onClick = onAnnulla) {
                Text("Annulla")
            }
        }
    )
}
