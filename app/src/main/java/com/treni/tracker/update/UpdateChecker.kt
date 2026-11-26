package com.treni.tracker.update

import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

private const val TAG = "UpdateChecker"

// Repo GitHub da cui leggere le release. L'API releases/latest e' pubblica
// e non richiede autenticazione.
private const val API_RELEASE_LATEST =
    "https://api.github.com/repos/peppedess/Treni-tracker-con-Chatgpt/releases/latest"

/**
 * Informazioni su un aggiornamento disponibile.
 * - versioneNome: es. "1.0.42" (il tag della release)
 * - versioneCodice: numero di build crescente, confrontato con quello installato
 * - urlApk: link diretto all'APK allegato alla release
 * - note: corpo della release (changelog), puo' essere vuoto
 */
data class Aggiornamento(
    val versioneNome: String,
    val versioneCodice: Long,
    val urlApk: String,
    val note: String,
    val urlPagina: String
)

/**
 * Controlla su GitHub se esiste una release piu' recente di quella installata.
 *
 * Il versionCode dell'app e' legato al numero di run di GitHub Actions
 * (crescente). La CI pubblica una release il cui tag termina con lo stesso
 * numero (es. "v42"): confrontiamo quel numero col versionCode installato.
 *
 * Tutto best-effort: in caso di rete assente, assenza di release o formato
 * inatteso, restituisce null senza disturbare l'utente.
 */
object UpdateChecker {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    /** versionCode dell'app attualmente installata. */
    private fun versioneInstallata(context: Context): Long {
        return try {
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                pInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pInfo.versionCode.toLong()
            }
        } catch (e: PackageManager.NameNotFoundException) {
            Long.MAX_VALUE // in caso di errore, non proporre aggiornamenti
        }
    }

    /**
     * Estrae il numero di build dal tag della release. Accetta formati come
     * "v42", "42", "1.0.42": prende l'ultima sequenza di cifre.
     */
    private fun numeroDaTag(tag: String): Long? {
        val cifre = Regex("(\\d+)(?!.*\\d)").find(tag)?.groupValues?.getOrNull(1)
        return cifre?.toLongOrNull()
    }

    suspend fun controlla(context: Context): Aggiornamento? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(API_RELEASE_LATEST)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "TreniTracker-UpdateChecker")
                .build()
            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                Log.w(TAG, "HTTP ${response.code} da releases/latest")
                response.close()
                return@withContext null
            }
            val body = response.body?.string() ?: return@withContext null
            val root = json.parseToJsonElement(body).jsonObject

            val tag = root["tag_name"]?.jsonPrimitive?.content ?: return@withContext null
            val versioneCodiceRemota = numeroDaTag(tag) ?: return@withContext null
            val note = root["body"]?.jsonPrimitive?.content ?: ""
            val urlPagina = root["html_url"]?.jsonPrimitive?.content ?: ""

            // Cerca tra gli asset l'APK del telefono (non il wear)
            val assets = root["assets"]?.jsonArray ?: return@withContext null
            val urlApk = assets
                .map { it.jsonObject }
                .firstOrNull { asset ->
                    val nome = asset["name"]?.jsonPrimitive?.content ?: ""
                    nome.endsWith(".apk") && !nome.contains("wear", ignoreCase = true)
                }
                ?.get("browser_download_url")?.jsonPrimitive?.content
                ?: return@withContext null

            if (versioneCodiceRemota > versioneInstallata(context)) {
                Aggiornamento(
                    versioneNome = tag.removePrefix("v"),
                    versioneCodice = versioneCodiceRemota,
                    urlApk = urlApk,
                    note = note,
                    urlPagina = urlPagina
                )
            } else {
                null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Errore nel controllo aggiornamenti: ${e.message}")
            null
        }
    }
}
