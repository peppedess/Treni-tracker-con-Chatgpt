package com.treni.tracker.wear

import android.content.Context
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.treni.tracker.data.TrenoMonitorato
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Payload minimale inviato all'orologio: solo cio' che serve a mostrare
 * la lista, non l'intera entita' Room.
 */
@Serializable
data class TrenoWear(
    val numeroTreno: String,
    val partenza: String,
    val destinazione: String?,
    val ritardo: Int?,
    val ultimaStazione: String?,
    val categoria: String?,
    val indiceFermata: Int?,
    val fermateTotali: Int?,
    val prossimaFermata: String? = null,
    val inViaggio: Boolean = false
)

@Serializable
data class TreniWearPayload(
    val treni: List<TrenoWear>,
    val aggiornatoIl: Long
)

/**
 * Ponte verso il Galaxy Watch tramite il Wearable Data Layer.
 * Il telefono resta la fonte di verita': a ogni ciclo del worker questa
 * classe pubblica lo stato corrente dei treni monitorati su un percorso
 * condiviso. L'orologio ascolta quel percorso e ridisegna la lista.
 *
 * Requisiti (gia' soddisfatti dal progetto): stesso applicationId e
 * stessa firma su app e modulo :wear.
 */
object WearSync {

    const val PERCORSO_TRENI = "/treni_tracker/treni"
    const val CHIAVE_PAYLOAD = "payload_json"

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Costruisce un TrenoWear "base" a partire dall'entita' Room, usato per i
     * treni che nel ciclo corrente non hanno prodotto dati di viaggio ricchi
     * (es. non ancora partiti). Chi ha i dati di andamento usa direttamente
     * il costruttore di TrenoWear con prossimaFermata e inViaggio.
     */
    fun daMonitorato(t: TrenoMonitorato): TrenoWear = TrenoWear(
        numeroTreno = t.numeroTreno,
        partenza = t.stazionePartenzaNome,
        destinazione = t.stazioneDestinazioneNome,
        ritardo = t.ultimoRitardo,
        ultimaStazione = t.ultimaStazioneNotificata,
        categoria = t.categoria,
        indiceFermata = t.indiceFermataCorrente,
        fermateTotali = t.numeroFermateTotali,
        prossimaFermata = null,
        inViaggio = false
    )

    fun inviaTreni(context: Context, treni: List<TrenoWear>) {
        val payload = TreniWearPayload(
            treni = treni,
            aggiornatoIl = System.currentTimeMillis()
        )

        val richiesta = PutDataMapRequest.create(PERCORSO_TRENI).apply {
            dataMap.putString(CHIAVE_PAYLOAD, json.encodeToString(payload))
            dataMap.putLong("ts", payload.aggiornatoIl)
        }.asPutDataRequest().setUrgent()

        Wearable.getDataClient(context).putDataItem(richiesta)
    }
}
