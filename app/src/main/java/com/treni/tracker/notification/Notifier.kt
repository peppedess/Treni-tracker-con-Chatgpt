package com.treni.tracker.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.graphics.drawable.IconCompat
import com.treni.tracker.R
import com.treni.tracker.ui.TrenoDetailActivity

object Notifier {

    private const val CHANNEL_ID = "treni_tracker_channel"
    private const val CHANNEL_NAME = "Aggiornamenti treni"
    private const val CHANNEL_LIVE_ID = "viaggio_live_channel"
    private const val CHANNEL_LIVE_NAME = "Viaggio in corso"

    // Spazio ID separato per le notifiche live, per non collidere con
    // le notifiche evento che usano direttamente treno.id
    private const val OFFSET_ID_LIVE = 100_000

    // Colori semantici della palette "blu ferroviario" (Color.kt)
    private const val COLORE_RITARDO = 0xFFA94640.toInt()
    private const val COLORE_IN_ORARIO = 0xFF3E7355.toInt()

    fun creaCanali(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifiche su ritardi, fermate e arrivi dei treni monitorati"
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_LIVE_ID,
                CHANNEL_LIVE_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Avanzamento live del viaggio dei treni monitorati"
                setSound(null, null)
            }
        )
    }

    /**
     * Mostra una notifica che, se toccata, apre direttamente il dettaglio
     * del treno a cui si riferisce (non solo l'app in generale).
     */
    fun notifica(
        context: Context,
        notificationId: Int,
        titolo: String,
        corpo: String,
        numeroTreno: String,
        stazionePartenzaCod: String,
        stazionePartenzaNome: String,
        stazioneDestinazioneNome: String?,
        timestampMs: Long
    ) {
        creaCanali(context)

        val pendingIntent = pendingIntentDettaglio(
            context, notificationId, numeroTreno, stazionePartenzaCod,
            stazionePartenzaNome, stazioneDestinazioneNome, timestampMs
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_train)
            .setContentTitle(titolo)
            .setContentText(corpo)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.notify(notificationId, builder.build())
    }

    /**
     * Notifica "viaggio live" (Android 16 Live Updates): persistente e
     * silenziosa, con la barra di avanzamento del percorso, il ritardo nel
     * chip della status bar e la prossima fermata nel testo. Sui dispositivi
     * senza Live Updates degrada automaticamente a notifica con progresso.
     */
    fun notificaViaggioLive(
        context: Context,
        idTreno: Int,
        numeroTreno: String,
        ritardo: Int,
        ultimaStazione: String?,
        prossimaFermata: String?,
        fermatePassate: Int,
        fermateTotali: Int,
        stazioneDestinazioneNome: String?,
        stazionePartenzaCod: String,
        stazionePartenzaNome: String,
        timestampMs: Long
    ) {
        creaCanali(context)

        val notificationId = OFFSET_ID_LIVE + idTreno
        val pendingIntent = pendingIntentDettaglio(
            context, notificationId, numeroTreno, stazionePartenzaCod,
            stazionePartenzaNome, stazioneDestinazioneNome, timestampMs
        )

        val testoRitardo = when {
            ritardo > 0 -> "+$ritardo min"
            ritardo < 0 -> "$ritardo min"
            else -> "in orario"
        }
        val testoChip = when {
            ritardo > 0 -> "+$ritardo min"
            ritardo < 0 -> "$ritardo min"
            else -> "OK"
        }
        val corpo = buildString {
            if (ultimaStazione != null) append("A $ultimaStazione")
            if (prossimaFermata != null) {
                if (isNotEmpty()) append(" • ")
                append("Prossima: $prossimaFermata")
            }
            if (isEmpty()) append("In viaggio")
        }

        val progresso = ((fermatePassate * 100) / fermateTotali).coerceIn(0, 100)
        val coloreSegmento = if (ritardo > 0) COLORE_RITARDO else COLORE_IN_ORARIO

        val stile = NotificationCompat.ProgressStyle()
            .setProgressSegments(
                listOf(
                    NotificationCompat.ProgressStyle.Segment(100).setColor(coloreSegmento)
                )
            )
            .setProgress(progresso)
            .setProgressTrackerIcon(IconCompat.createWithResource(context, R.drawable.ic_train))

        val builder = NotificationCompat.Builder(context, CHANNEL_LIVE_ID)
            .setSmallIcon(R.drawable.ic_train)
            .setContentTitle("Treno $numeroTreno → ${stazioneDestinazioneNome ?: "?"} • $testoRitardo")
            .setContentText(corpo)
            .setStyle(stile)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            // La Now Bar di Samsung vive sulla lock screen: dichiariamo
            // esplicitamente visibilita' pubblica e categoria "progresso"
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setRequestPromotedOngoing(true)
            .setShortCriticalText(testoChip)
            .setContentIntent(pendingIntent)

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.notify(notificationId, builder.build())
    }

    /** Rimuove la notifica "viaggio live" del treno (arrivo, soppressione o rimozione manuale). */
    fun annullaViaggioLive(context: Context, idTreno: Int) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.cancel(OFFSET_ID_LIVE + idTreno)
    }

    private fun pendingIntentDettaglio(
        context: Context,
        requestCode: Int,
        numeroTreno: String,
        stazionePartenzaCod: String,
        stazionePartenzaNome: String,
        stazioneDestinazioneNome: String?,
        timestampMs: Long
    ): PendingIntent {
        val intent = Intent(context, TrenoDetailActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(TrenoDetailActivity.EXTRA_NUMERO_TRENO, numeroTreno)
            putExtra(TrenoDetailActivity.EXTRA_STAZIONE_PARTENZA_COD, stazionePartenzaCod)
            putExtra(TrenoDetailActivity.EXTRA_STAZIONE_PARTENZA_NOME, stazionePartenzaNome)
            putExtra(TrenoDetailActivity.EXTRA_STAZIONE_DESTINAZIONE_NOME, stazioneDestinazioneNome)
            putExtra(TrenoDetailActivity.EXTRA_TIMESTAMP_MS, timestampMs)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
