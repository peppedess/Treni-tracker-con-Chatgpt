package com.treni.tracker.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.treni.tracker.R
import com.treni.tracker.data.AppDatabase
import com.treni.tracker.data.TrenoMonitorato
import com.treni.tracker.ui.MainActivity
import com.treni.tracker.worker.TrainCheckWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Widget home screen in Jetpack Glance: mostra il primo treno monitorato
 * con numero, tratta e stato. Tema dinamico Material You su Android 12+
 * (GlanceTheme senza argomenti usa i colori del wallpaper), fallback
 * Material baseline sotto. I colori dello stato restano semantici.
 */
class TrenoWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // provideGlance gira in un worker Glance: e' il posto giusto
        // per leggere il database prima di comporre la UI
        val treno = withContext(Dispatchers.IO) {
            AppDatabase.getInstance(context).trenoDao().getTreniAttivi().firstOrNull()
        }
        provideContent {
            GlanceTheme {
                ContenutoWidget(treno)
            }
        }
    }
}

/**
 * Tap sull'icona refresh: lancia subito un controllo dei treni monitorati.
 * A fine ciclo il worker chiama TrenoWidget().updateAll, che rilegge il
 * database e ricompone il widget con i dati freschi.
 */
class AzioneAggiornaWidget : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val richiesta = OneTimeWorkRequestBuilder<TrainCheckWorker>().build()
        WorkManager.getInstance(context).enqueue(richiesta)
    }
}

@Composable
private fun ContenutoWidget(treno: TrenoMonitorato?) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(24.dp)
            .padding(16.dp)
            .clickable(actionStartActivity<MainActivity>())
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Treni Tracker",
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Image(
                provider = ImageProvider(R.drawable.ic_refresh),
                contentDescription = "Aggiorna",
                colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant),
                modifier = GlanceModifier.clickable(actionRunCallback<AzioneAggiornaWidget>())
            )
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        if (treno == null) {
            Text(
                text = "Nessun treno monitorato",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            )
            Text(
                text = "Tocca per aggiungerne uno",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 12.sp
                )
            )
        } else {
            val ritardo = treno.ultimoRitardo
            val testoStato = when {
                ritardo == null -> "In attesa"
                ritardo > 0 -> "+$ritardo min"
                ritardo < 0 -> "$ritardo min"
                else -> "In orario"
            }
            // Stati semantici: mattone/salvia/ardesia della palette, in
            // coppie giorno/notte (indipendenti dal colore dinamico)
            val coloreStato = when {
                ritardo == null -> ColorProvider(day = Color(0xFF8A929B), night = Color(0xFF7E868E))
                ritardo > 0 -> ColorProvider(day = Color(0xFFA94640), night = Color(0xFFD08983))
                ritardo < 0 -> ColorProvider(day = Color(0xFF3E648F), night = Color(0xFF8FB2D4))
                else -> ColorProvider(day = Color(0xFF3E7355), night = Color(0xFF8CBF9F))
            }

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = treno.numeroTreno,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = testoStato,
                    style = TextStyle(
                        color = coloreStato,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            Text(
                text = "${treno.stazionePartenzaNome} → ${treno.stazioneDestinazioneNome ?: "?"}",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 12.sp
                ),
                maxLines = 1
            )
            treno.ultimaStazioneNotificata?.let { ultima ->
                Text(
                    text = "Ultima: $ultima",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
            }
        }
    }
}
