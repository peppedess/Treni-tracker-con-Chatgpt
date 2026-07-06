package com.treni.tracker.wear

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.wear.ongoing.OngoingActivity
import androidx.wear.ongoing.Status

/**
 * Gestisce la notifica persistente sul quadrante dell'orologio
 * (Ongoing Activity, l'equivalente Wear OS di una live notification).
 * Mostra numero treno, ritardo e prossima fermata, e resta attiva solo
 * mentre il treno e' in viaggio.
 */
object WearNotifier {

    private const val CHANNEL_ID = "viaggio_orologio"
    private const val CHANNEL_NAME = "Viaggio in corso"
    private const val OFFSET_ID = 200_000

    private fun creaCanale(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Avanzamento del treno sul quadrante"
                setSound(null, null)
            }
        )
    }

    /**
     * Crea o aggiorna l'Ongoing Activity per un treno in viaggio.
     * L'id e' derivato dal numero treno per aggiornare la stessa
     * notifica a ogni ciclo invece di crearne di nuove.
     */
    fun mostraViaggio(context: Context, treno: TrenoWear) {
        creaCanale(context)
        val notificationId = OFFSET_ID + treno.numeroTreno.hashCode()

        val testoRitardo = when (val r = treno.ritardo) {
            null -> "in attesa"
            else -> if (r > 0) "+$r min" else if (r < 0) "$r min" else "in orario"
        }
        val titolo = "Treno ${treno.numeroTreno} • $testoRitardo"
        val corpo = treno.prossimaFermata?.let { "Prossima: $it" }
            ?: treno.ultimaStazione?.let { "A $it" }
            ?: "In viaggio"

        val intentApp = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, notificationId, intentApp,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_wear)
            .setContentTitle(titolo)
            .setContentText(corpo)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(pendingIntent)

        // Se conosciamo l'avanzamento, lo mostriamo come barra determinata
        val totale = treno.fermateTotali
        val indice = treno.indiceFermata
        if (totale != null && totale > 0 && indice != null) {
            builder.setProgress(totale, indice, false)
        }

        // Status testuale della Ongoing Activity (mostrato dal sistema Wear)
        val status = Status.Builder()
            .addTemplate("$testoRitardo • $corpo")
            .build()

        val ongoing = OngoingActivity.Builder(context, notificationId, builder)
            .setStaticIcon(R.drawable.ic_launcher_wear)
            .setTouchIntent(pendingIntent)
            .setStatus(status)
            .build()
        ongoing.apply(context)

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.notify(notificationId, builder.build())
    }

    /** Rimuove l'Ongoing Activity del treno (arrivo o fine viaggio). */
    fun rimuoviViaggio(context: Context, numeroTreno: String) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.cancel(OFFSET_ID + numeroTreno.hashCode())
    }
}
