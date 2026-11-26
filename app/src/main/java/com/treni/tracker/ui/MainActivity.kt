package com.treni.tracker.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.compose.rememberNavController
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.treni.tracker.notification.Notifier
import com.treni.tracker.ui.components.DialogAggiornamento
import com.treni.tracker.ui.components.DialogSceltaTema
import com.treni.tracker.ui.theme.TreniTrackerTheme
import com.treni.tracker.update.Aggiornamento
import com.treni.tracker.update.UpdateChecker
import com.treni.tracker.util.ThemeManager
import com.treni.tracker.worker.TrainCheckWorker
import java.util.concurrent.TimeUnit

/**
 * Activity unica dell'app: ospita l'intero grafo di navigazione Compose
 * (Home, Ricerca tratta, Tabellone, Dettaglio). La navigazione interna
 * avviene tramite NavHost invece che con Intent tra Activity separate,
 * abilitando transizioni condivise e il predictive back di Android.
 *
 * Nota: TrenoDetailActivity resta come entry point dedicato per i
 * PendingIntent delle notifiche (apertura diretta di un treno da tendina
 * o Now Bar), indipendente dallo stato dell'app.
 */
class MainActivity : ComponentActivity() {

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        Notifier.creaCanali(this)
        chiediPermessoNotifiche()
        pianificaControlloPeriodico()

        setContent {
            TreniTrackerTheme {
                val navController = rememberNavController()

                // Stato del dialogo scelta tema (Compose, non piu' di sistema)
                var mostraDialogoTema by remember { mutableStateOf(false) }

                // Controllo aggiornamenti all'avvio: se su GitHub c'e' una
                // release piu' recente di quella installata, mostra il dialogo.
                // Best-effort: in assenza di rete o release, non succede nulla.
                var aggiornamento by remember { mutableStateOf<Aggiornamento?>(null) }
                LaunchedEffect(Unit) {
                    aggiornamento = UpdateChecker.controlla(this@MainActivity)
                }

                TreniNavGraph(
                    navController = navController,
                    onApriSceltaTema = { mostraDialogoTema = true }
                )

                if (mostraDialogoTema) {
                    DialogSceltaTema(
                        temaCorrente = ThemeManager.leggiTema(this),
                        onConferma = { scelta ->
                            mostraDialogoTema = false
                            ThemeManager.salvaTema(this, scelta)
                            recreate()
                        },
                        onAnnulla = { mostraDialogoTema = false }
                    )
                }

                aggiornamento?.let { agg ->
                    DialogAggiornamento(
                        aggiornamento = agg,
                        onScarica = {
                            aggiornamento = null
                            // Apre il link all'APK nel browser: l'utente lo
                            // scarica e lo installa come aggiornamento (stessa
                            // firma, quindi niente disinstallazione).
                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(agg.urlApk)))
                        },
                        onPiuTardi = { aggiornamento = null }
                    )
                }
            }
        }
    }

    private fun chiediPermessoNotifiche() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun pianificaControlloPeriodico() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<TrainCheckWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "controllo_treni",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
