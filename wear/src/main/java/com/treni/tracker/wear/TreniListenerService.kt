package com.treni.tracker.wear

import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.serialization.json.Json

/**
 * Gira in background sull'orologio: riceve gli aggiornamenti spinti dal
 * telefono anche ad app chiusa, e gestisce le notifiche persistenti
 * (Ongoing Activity) per i treni in viaggio.
 *
 * Il telefono aggiorna ~ogni 15 minuti (WorkManager), quindi anche la
 * notifica sul quadrante segue quel ritmo, e richiede l'orologio connesso.
 */
class TreniListenerService : WearableListenerService() {

    private val json = Json { ignoreUnknownKeys = true }

    override fun onDataChanged(eventi: DataEventBuffer) {
        for (evento in eventi) {
            if (evento.type != DataEvent.TYPE_CHANGED) continue
            val item = evento.dataItem
            if (item.uri.path != WearPaths.PERCORSO_TRENI) continue

            val dataMap = DataMapItem.fromDataItem(item).dataMap
            val jsonStr = dataMap.getString(WearPaths.CHIAVE_PAYLOAD) ?: continue
            val payload = runCatching {
                json.decodeFromString<TreniWearPayload>(jsonStr)
            }.getOrNull() ?: continue

            // Una Ongoing Activity per ogni treno in viaggio; rimossa per
            // gli altri (arrivati, non ancora partiti, o soppressi)
            for (treno in payload.treni) {
                if (treno.inViaggio) {
                    WearNotifier.mostraViaggio(this, treno)
                } else {
                    WearNotifier.rimuoviViaggio(this, treno.numeroTreno)
                }
            }
        }
        eventi.release()
    }
}
