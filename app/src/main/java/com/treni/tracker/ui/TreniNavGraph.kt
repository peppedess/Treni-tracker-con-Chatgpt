package com.treni.tracker.ui

import android.net.Uri
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.treni.tracker.ui.screens.HomeScreen
import com.treni.tracker.ui.screens.RicercaTrattaScreen
import com.treni.tracker.ui.screens.TabelloneScreen
import com.treni.tracker.ui.screens.TrenoDetailScreen

/**
 * Rotte dell'app. I parametri del dettaglio treno viaggiano nell'URL della
 * rotta (codificati), cosi' la navigazione Compose sostituisce gli Intent
 * extra usati in precedenza tra Activity.
 */
object Rotte {
    const val HOME = "home"
    const val RICERCA_TRATTA = "ricerca_tratta"
    const val TABELLONE = "tabellone"

    const val DETTAGLIO_BASE = "dettaglio"
    const val ARG_NUMERO = "numero"
    const val ARG_COD_PARTENZA = "codPartenza"
    const val ARG_NOME_PARTENZA = "nomePartenza"
    const val ARG_NOME_DEST = "nomeDest"
    const val ARG_TIMESTAMP = "timestamp"

    const val DETTAGLIO = "$DETTAGLIO_BASE/{$ARG_NUMERO}/{$ARG_COD_PARTENZA}/{$ARG_NOME_PARTENZA}/{$ARG_NOME_DEST}/{$ARG_TIMESTAMP}"

    /** Costruisce la rotta concreta del dettaglio, codificando i campi testuali. */
    fun dettaglio(
        numero: String,
        codPartenza: String,
        nomePartenza: String,
        nomeDest: String?,
        timestamp: Long
    ): String {
        val n = Uri.encode(numero)
        val cp = Uri.encode(codPartenza)
        val np = Uri.encode(nomePartenza)
        // "-" come sentinella per destinazione nulla (Uri.encode non produce "-")
        val nd = Uri.encode(nomeDest ?: "-")
        return "$DETTAGLIO_BASE/$n/$cp/$np/$nd/$timestamp"
    }
}

private const val DURATA_MOLLA = Spring.StiffnessMediumLow

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun TreniNavGraph(
    navController: NavHostController,
    onApriSceltaTema: () -> Unit
) {
    // SharedTransitionLayout avvolge il NavHost: fornisce lo scope che
    // permette alla card del treno di espandersi nel dettaglio (container
    // transform) durante la navigazione Home -> Dettaglio.
    SharedTransitionLayout {
        NavHost(
            navController = navController,
            startDestination = Rotte.HOME
        ) {
        composable(
            route = Rotte.HOME,
            // La Home rientra dal fondo quando si torna indietro dalle altre
            exitTransition = { fadeOut() },
            popEnterTransition = { fadeIn() }
        ) {
            HomeScreen(
                onApriDettaglio = { _, numero, codPartenza, nomePartenza, destinazione, timestamp ->
                    navController.navigate(
                        Rotte.dettaglio(numero, codPartenza, nomePartenza, destinazione, timestamp)
                    )
                },
                onApriRicercaTratta = { navController.navigate(Rotte.RICERCA_TRATTA) },
                onApriTabellone = { navController.navigate(Rotte.TABELLONE) },
                onApriSceltaTema = onApriSceltaTema,
                sharedTransitionScope = this@SharedTransitionLayout,
                animatedVisibilityScope = this@composable
            )
        }

        composable(
            route = Rotte.RICERCA_TRATTA,
            enterTransition = { slideInDalBasso() },
            popExitTransition = { slideOutVersoBasso() }
        ) {
            RicercaTrattaScreen(onIndietro = { navController.popBackStack() })
        }

        composable(
            route = Rotte.TABELLONE,
            enterTransition = { slideInDalBasso() },
            popExitTransition = { slideOutVersoBasso() }
        ) {
            TabelloneScreen(onIndietro = { navController.popBackStack() })
        }

        composable(
            route = Rotte.DETTAGLIO,
            arguments = listOf(
                navArgument(Rotte.ARG_NUMERO) { type = NavType.StringType },
                navArgument(Rotte.ARG_COD_PARTENZA) { type = NavType.StringType },
                navArgument(Rotte.ARG_NOME_PARTENZA) { type = NavType.StringType },
                navArgument(Rotte.ARG_NOME_DEST) { type = NavType.StringType },
                navArgument(Rotte.ARG_TIMESTAMP) { type = NavType.LongType }
            ),
            enterTransition = { slideInDalBasso() },
            popExitTransition = { slideOutVersoBasso() }
        ) { backStackEntry ->
            val args = backStackEntry.arguments!!
            val nomeDestRaw = Uri.decode(args.getString(Rotte.ARG_NOME_DEST) ?: "-")
            TrenoDetailScreen(
                numeroTreno = Uri.decode(args.getString(Rotte.ARG_NUMERO) ?: ""),
                stazionePartenzaCod = Uri.decode(args.getString(Rotte.ARG_COD_PARTENZA) ?: ""),
                stazionePartenzaNome = Uri.decode(args.getString(Rotte.ARG_NOME_PARTENZA) ?: ""),
                stazioneDestinazioneNome = nomeDestRaw.takeIf { it != "-" },
                timestampMs = args.getLong(Rotte.ARG_TIMESTAMP),
                onIndietro = { navController.popBackStack() },
                sharedTransitionScope = this@SharedTransitionLayout,
                animatedVisibilityScope = this@composable
            )
            }
        }
    }
}

private fun AnimatedContentTransitionScope<*>.slideInDalBasso() =
    slideInVertically(
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = DURATA_MOLLA),
        initialOffsetY = { it / 4 }
    ) + fadeIn()

private fun AnimatedContentTransitionScope<*>.slideOutVersoBasso() =
    slideOutVertically(
        animationSpec = spring(stiffness = DURATA_MOLLA),
        targetOffsetY = { it / 4 }
    ) + fadeOut()
