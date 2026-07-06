package com.treni.tracker.worker

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.treni.tracker.wear.WearSync
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.treni.tracker.data.AppDatabase
import com.treni.tracker.data.TrenoMonitorato
import com.treni.tracker.network.TrainResult
import com.treni.tracker.network.ViaggiaTrenoClient
import com.treni.tracker.notification.Notifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val SOGLIA_VARIAZIONE_RITARDO = 2 // minuti

class TrainCheckWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    private val client = ViaggiaTrenoClient()

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val db = AppDatabase.getInstance(applicationContext)
        val dao = db.trenoDao()
        val treni = dao.getTreniAttivi()

        // Raccoglie lo snapshot per l'orologio: chi produce dati di viaggio
        // ricchi (prossima fermata, in-viaggio) li mette qui, gli altri
        // vengono aggiunti in forma base dopo il ciclo.
        val snapshotWear = LinkedHashMap<Long, com.treni.tracker.wear.TrenoWear>()

        for (treno in treni) {
            controllaTreno(treno, snapshotWear)
        }

        // Aggiorna il widget home screen con i dati appena raccolti
        com.treni.tracker.widget.TrenoWidget().updateAll(applicationContext)

        // Sincronizza lo stato corrente col Galaxy Watch (se presente).
        // Fire-and-forget: se l'orologio non c'e' o non e' raggiungibile,
        // il Data Layer conserva l'ultimo dato per la riconnessione.
        try {
            val perOrologio = dao.getTreniAttivi().map { t ->
                snapshotWear[t.id] ?: WearSync.daMonitorato(t)
            }
            WearSync.inviaTreni(applicationContext, perOrologio)
        } catch (e: Exception) {
            // orologio non disponibile: si ignora
        }

        Result.success()
    }

    private suspend fun controllaTreno(
        treno: TrenoMonitorato,
        snapshotWear: MutableMap<Long, com.treni.tracker.wear.TrenoWear>
    ) {
        val db = AppDatabase.getInstance(applicationContext)
        val dao = db.trenoDao()

        val result = client.andamentoTreno(
            treno.stazionePartenzaCod,
            treno.numeroTreno,
            treno.timestampMs
        )

        when (result) {
            is TrainResult.Success -> {
                val stato = result.data

                if (stato.soppresso) {
                    Notifier.notifica(
                        applicationContext,
                        treno.id.toInt(),
                        "Treno ${treno.numeroTreno} soppresso",
                        "Il treno ${treno.numeroTreno} (${treno.stazionePartenzaNome} → ${treno.stazioneDestinazioneNome}) è stato soppresso.",
                        treno.numeroTreno,
                        treno.stazionePartenzaCod,
                        treno.stazionePartenzaNome,
                        treno.stazioneDestinazioneNome,
                        treno.timestampMs
                    )
                    Notifier.annullaViaggioLive(applicationContext, treno.id.toInt())
                    dao.rimuovi(treno.id)
                    return
                }

                val ritardoAttuale = stato.ritardoMinuti
                val ultimaStazioneRilevata = stato.ultimaStazioneRilevata
                val ritardoPrecedente = treno.ultimoRitardo
                val stazionePrecedente = treno.ultimaStazioneNotificata

                // Registra il rilevamento nello storico (per le statistiche)
                dao.inserisciRilevamento(
                    com.treni.tracker.data.RilevamentoStorico(
                        numeroTreno = treno.numeroTreno,
                        ritardoMinuti = ritardoAttuale,
                        dataCorsa = treno.dataCorsa
                    )
                )

                val cambioStazione = ultimaStazioneRilevata != null && ultimaStazioneRilevata != stazionePrecedente
                val variazioneSignificativa = ritardoPrecedente == null ||
                    kotlin.math.abs(ritardoAttuale - ritardoPrecedente) >= SOGLIA_VARIAZIONE_RITARDO

                // Avanzamento del percorso: quante fermate sono già state passate sul totale
                val totaleFermate = stato.fermate.size.takeIf { it > 0 }
                val indiceFermataCorrente = stato.fermate.count { it.passata }.takeIf { totaleFermate != null }

                if (cambioStazione || variazioneSignificativa) {
                    val corpo = costruisciMessaggio(ultimaStazioneRilevata, ritardoAttuale)
                    Notifier.notifica(
                        applicationContext,
                        treno.id.toInt(),
                        "Treno ${treno.numeroTreno}",
                        corpo,
                        treno.numeroTreno,
                        treno.stazionePartenzaCod,
                        treno.stazionePartenzaNome,
                        treno.stazioneDestinazioneNome,
                        treno.timestampMs
                    )
                    dao.aggiornaStato(treno.id, ritardoAttuale, ultimaStazioneRilevata, indiceFermataCorrente, totaleFermate, stato.categoria)
                }

                // Notifica "viaggio live" (Android 16 Live Updates): progresso
                // persistente nella tendina finche' il treno e' in corsa,
                // aggiornata a ogni ciclo del worker
                val prossimaFermata = stato.fermate.firstOrNull { !it.passata }?.stazione
                val inViaggio = indiceFermataCorrente != null && indiceFermataCorrente > 0 &&
                    (totaleFermate == null || indiceFermataCorrente < totaleFermate)

                // Snapshot ricco per l'orologio
                snapshotWear[treno.id] = com.treni.tracker.wear.TrenoWear(
                    numeroTreno = treno.numeroTreno,
                    partenza = treno.stazionePartenzaNome,
                    destinazione = treno.stazioneDestinazioneNome,
                    ritardo = ritardoAttuale,
                    ultimaStazione = ultimaStazioneRilevata,
                    categoria = stato.categoria,
                    indiceFermata = indiceFermataCorrente,
                    fermateTotali = totaleFermate,
                    prossimaFermata = prossimaFermata,
                    inViaggio = inViaggio
                )

                if (totaleFermate != null && indiceFermataCorrente != null && indiceFermataCorrente > 0) {
                    Notifier.notificaViaggioLive(
                        applicationContext,
                        treno.id.toInt(),
                        treno.numeroTreno,
                        ritardoAttuale,
                        ultimaStazioneRilevata,
                        prossimaFermata,
                        indiceFermataCorrente,
                        totaleFermate,
                        treno.stazioneDestinazioneNome,
                        treno.stazionePartenzaCod,
                        treno.stazionePartenzaNome,
                        treno.timestampMs
                    )
                }

                // Se l'ultima fermata della corsa è stata raggiunta ed è la destinazione, fine monitoraggio
                val ultimaFermata = stato.fermate.lastOrNull()
                if (ultimaFermata != null && ultimaFermata.passata && ultimaFermata.stazione == stato.stazioneDestinazione) {
                    Notifier.notifica(
                        applicationContext,
                        treno.id.toInt(),
                        "Treno ${treno.numeroTreno} arrivato",
                        "Il treno ${treno.numeroTreno} è arrivato a ${stato.stazioneDestinazione}.",
                        treno.numeroTreno,
                        treno.stazionePartenzaCod,
                        treno.stazionePartenzaNome,
                        treno.stazioneDestinazioneNome,
                        treno.timestampMs
                    )
                    Notifier.annullaViaggioLive(applicationContext, treno.id.toInt())
                    dao.rimuovi(treno.id)
                }
            }
            is TrainResult.NoData -> {
                // Dati non disponibili in questo ciclo: non facciamo nulla, riproviamo al prossimo giro
            }
            is TrainResult.NotFound -> {
                // Non dovrebbe succedere qui (il treno è già stato validato all'aggiunta)
            }
            is TrainResult.NetworkError -> {
                // Errore di rete temporaneo: riproviamo al prossimo ciclo
            }
        }
    }

    private fun costruisciMessaggio(stazione: String?, ritardo: Int): String {
        val rigaRitardo = when {
            ritardo > 0 -> "in ritardo di $ritardo min"
            ritardo < 0 -> "in anticipo di ${kotlin.math.abs(ritardo)} min"
            else -> "in orario"
        }
        return if (stazione != null) "A $stazione, $rigaRitardo." else "Aggiornamento: $rigaRitardo."
    }
}
