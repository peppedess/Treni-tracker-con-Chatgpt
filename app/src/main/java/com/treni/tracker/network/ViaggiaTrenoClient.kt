package com.treni.tracker.network

import android.util.Log
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

private const val TAG_API = "ViaggiaTrenoAPI"

/**
 * Client per le API non ufficiali di ViaggiaTreno (Trenitalia/RFI).
 *
 * Non documentate ufficialmente, possono cambiare o interrompersi
 * senza preavviso. Coprono treni Trenitalia e buona parte del TPL
 * ferroviario su rete RFI. Italo e Trenord su rete non-RFI non sono
 * coperti: nessuna API pubblica nota per questi casi.
 */

private const val BASE_URL = "http://www.viaggiatreno.it/infomobilita/resteasy/viaggiatreno"

data class TrainCandidate(
    val numero: String,
    val stazionePartenzaNome: String,
    val stazionePartenzaCod: String,
    val timestampMs: Long
)

data class StopInfo(
    val stazione: String,
    val arrivoTeorico: Long?,
    val arrivoEffettivo: Long?,
    val partenzaTeorica: Long?,
    val partenzaEffettiva: Long?,
    val ritardo: Int?,
    val passata: Boolean
)

data class TrainStatus(
    val numero: String,
    val stazionePartenza: String?,
    val stazioneDestinazione: String?,
    val ritardoMinuti: Int,
    val soppresso: Boolean,
    val ultimaStazioneRilevata: String?,
    val fermate: List<StopInfo>,
    val categoria: String?
)

data class StazioneAutocomplete(
    val nome: String,
    val codice: String
)

data class PartenzaTreno(
    val numeroTreno: String,
    val codStazionePartenza: String,
    val nomeStazionePartenza: String,
    val destinazione: String,
    val orarioPartenza: String,
    val timestampMs: Long,
    val ritardo: Int? = null,
    val binario: String? = null
)

data class ArrivoTreno(
    val numeroTreno: String,
    val codStazioneArrivo: String,
    val provenienza: String,
    val orarioArrivo: String,
    val timestampMs: Long,
    val ritardo: Int? = null,
    val binario: String? = null
)

sealed class TrainResult<out T> {
    data class Success<T>(val data: T) : TrainResult<T>()
    data class NotFound(val message: String) : TrainResult<Nothing>()
    data class NoData(val message: String) : TrainResult<Nothing>()
    data class NetworkError(val message: String) : TrainResult<Nothing>()
}

class ViaggiaTrenoClient {

    // Header di un browser reale, applicati a ogni richiesta. ViaggiaTreno
    // dietro CDN rifiuta le chiamate con lo User-Agent di default di OkHttp.
    private val headerBrowser = Interceptor { chain ->
        val richiesta = chain.request().newBuilder()
            .header(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                    "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
            )
            .header("Accept", "application/json, text/plain, */*")
            .header("Accept-Language", "it-IT,it;q=0.9")
            .header("Referer", "http://www.viaggiatreno.it/infomobilita/index.jsp")
            .header("X-Requested-With", "XMLHttpRequest")
            .build()
        chain.proceed(richiesta)
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        // ViaggiaTreno ha iniziato a rifiutare le richieste senza uno
        // User-Agent da browser (misura anti-bot del CDN): senza questi
        // header il server risponde con un errore e l'app non trova piu'
        // nessun treno. L'interceptor aggiunge a OGNI chiamata gli header
        // che manderebbe un browser reale, in un punto solo.
        .addInterceptor(headerBrowser)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    fun cercaNumeroTreno(numeroTreno: String): TrainResult<List<TrainCandidate>> {
        val url = "$BASE_URL/cercaNumeroTrenoTrenoAutocomplete/$numeroTreno"
        return try {
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()

            // Un codice HTTP non-2xx qui NON significa "treno inesistente":
            // tipicamente e' il server/CDN che rifiuta la richiesta (es. 403
            // anti-bot, 5xx server giu'). Va segnalato come errore di rete, non
            // mascherato da "non trovato", cosi' il problema resta diagnosticabile.
            if (!response.isSuccessful) {
                val codice = response.code
                response.close()
                Log.w(TAG_API, "cercaNumeroTreno: HTTP $codice per $url")
                return TrainResult.NetworkError("Il servizio ha risposto con errore $codice")
            }

            val body = response.body?.string()?.trim()
            if (body.isNullOrEmpty()) {
                return TrainResult.NotFound("Nessuna corsa trovata per il treno $numeroTreno")
            }

            val candidati = body.lines().mapNotNull { riga ->
                try {
                    val parts = riga.split("|")
                    val label = parts[0]
                    val payload = parts[1]
                    val payloadParts = payload.split("-")
                    val num = payloadParts[0]
                    val codStazione = payloadParts[1]
                    val ts = payloadParts[2].toLong()
                    val nomeStazione = label.substringAfter(" - ")
                    TrainCandidate(num, nomeStazione, codStazione, ts)
                } catch (e: Exception) {
                    null
                }
            }

            if (candidati.isEmpty()) {
                TrainResult.NotFound("Nessuna corsa trovata per il treno $numeroTreno")
            } else {
                TrainResult.Success(candidati)
            }
        } catch (e: Exception) {
            TrainResult.NetworkError(e.message ?: "Errore di rete")
        }
    }

    fun andamentoTreno(codStazionePartenza: String, numeroTreno: String, timestampMs: Long): TrainResult<TrainStatus> {
        val url = "$BASE_URL/andamentoTreno/$codStazionePartenza/$numeroTreno/$timestampMs"
        return try {
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()

            if (response.code == 204) {
                return TrainResult.NoData("Dati non disponibili per il treno $numeroTreno (probabilmente cancellato o riprogrammato)")
            }
            if (!response.isSuccessful) {
                return TrainResult.NoData("Errore API ViaggiaTreno (status ${response.code}) per il treno $numeroTreno")
            }

            val body = response.body?.string() ?: return TrainResult.NoData("Risposta vuota")
            val obj = json.parseToJsonElement(body) as JsonObject

            val ritardo = obj["ritardo"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 0
            val provvedimento = obj["provvedimento"]?.jsonPrimitive?.contentOrNull?.toIntOrNull()
            val soppresso = provvedimento == 1 || provvedimento == 2

            val fermateJson = obj["fermate"]
            val fermate = mutableListOf<StopInfo>()
            if (fermateJson is kotlinx.serialization.json.JsonArray) {
                for (f in fermateJson) {
                    val fObj = f as JsonObject
                    val stazione = fObj["stazione"]?.jsonPrimitive?.contentOrNull ?: ""
                    val arrivoTeorico = fObj["arrivo_teorico"]?.jsonPrimitive?.contentOrNull?.toLongOrNull()
                    val arrivoReale = fObj["arrivoReale"]?.jsonPrimitive?.contentOrNull?.toLongOrNull()
                    val partenzaTeorica = fObj["partenza_teorica"]?.jsonPrimitive?.contentOrNull?.toLongOrNull()
                    val partenzaReale = fObj["partenzaReale"]?.jsonPrimitive?.contentOrNull?.toLongOrNull()
                    val ritardoFermata = fObj["ritardo"]?.jsonPrimitive?.contentOrNull?.toIntOrNull()
                    fermate.add(
                        StopInfo(
                            stazione = stazione,
                            arrivoTeorico = arrivoTeorico,
                            arrivoEffettivo = arrivoReale,
                            partenzaTeorica = partenzaTeorica,
                            partenzaEffettiva = partenzaReale,
                            ritardo = ritardoFermata,
                            passata = arrivoReale != null || partenzaReale != null
                        )
                    )
                }
            }

            val stazioneUltimoRilevamento = obj["stazioneUltimoRilevamento"]?.jsonPrimitive?.contentOrNull

            // Il nome del campo categoria non è documentato ufficialmente: proviamo
            // Il campo "categoria" è quasi sempre vuoto nelle risposte reali. La sigla
            // vera (FA, FR, IC, REG, ecc.) è dentro "compNumeroTreno", che contiene
            // sigla e numero concatenati con uno spazio, es. " FA 8596". Estraiamo
            // solo la parte di testo non numerica iniziale.
            val compNumeroTreno = obj["compNumeroTreno"]?.jsonPrimitive?.contentOrNull
            val categoria = compNumeroTreno
                ?.trim()
                ?.substringBefore(" ")
                ?.takeIf { it.isNotBlank() && it.any { ch -> ch.isLetter() } }
                ?: obj["categoria"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: obj["categoriaDescrizione"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }

            TrainResult.Success(
                TrainStatus(
                    numero = obj["numeroTreno"]?.jsonPrimitive?.contentOrNull ?: numeroTreno,
                    stazionePartenza = obj["origine"]?.jsonPrimitive?.contentOrNull,
                    stazioneDestinazione = obj["destinazione"]?.jsonPrimitive?.contentOrNull,
                    ritardoMinuti = ritardo,
                    soppresso = soppresso,
                    ultimaStazioneRilevata = stazioneUltimoRilevamento,
                    fermate = fermate,
                    categoria = categoria
                )
            )
        } catch (e: Exception) {
            TrainResult.NetworkError(e.message ?: "Errore di rete")
        }
    }

    /**
     * Cerca il codice di una stazione dal suo nome (parziale).
     * Endpoint: autocompletaStazione/{nome} → righe tipo "MILANO CENTRALE|S01700"
     */
    /**
     * Genera le varianti di ricerca per un nome stazione. ViaggiaTreno usa
     * nomi ufficiali con abbreviazioni incoerenti ("COMO S. GIOVANNI" ma
     * "SAN BENEDETTO DEL TRONTO"), quindi si prova sia la forma digitata sia
     * le conversioni San/Santa/Santo <-> "S." e si uniscono i risultati.
     * Se le varianti coincidono (nessun San/S. nel testo) la chiamata resta una.
     */
    private fun variantiRicerca(testo: String): List<String> {
        val pulito = testo.trim().replace(Regex("\\s+"), " ")
        val varianti = linkedSetOf(pulito)
        varianti.add(
            pulito
                .replace(Regex("(?i)\\bsan\\b"), "s.")
                .replace(Regex("(?i)\\bsanta\\b"), "s.")
                .replace(Regex("(?i)\\bsanto\\b"), "s.")
        )
        varianti.add(pulito.replace(Regex("(?i)\\bs\\.\\s*"), "san "))
        return varianti.toList()
    }

    /**
     * Endpoint: autocompletaStazione/{nome} -> righe tipo "MILANO CENTRALE|S01700".
     * Prova tutte le varianti del testo (San/S.) e unisce i risultati.
     * Il nome viene URL-encoded: senza, spazi e accenti ("Milano Centrale",
     * "Reggio Emilia") rompono la richiesta e la stazione non viene trovata.
     */
    fun autocompletaStazione(nome: String): TrainResult<List<StazioneAutocomplete>> {
        val trovate = LinkedHashMap<String, StazioneAutocomplete>()
        var erroreRete: TrainResult.NetworkError? = null

        for (variante in variantiRicerca(nome)) {
            when (val esito = chiamataAutocompleta(variante)) {
                is TrainResult.Success -> esito.data.forEach { staz ->
                    trovate.putIfAbsent(staz.codice, staz)
                }
                is TrainResult.NetworkError -> erroreRete = esito
                else -> { /* NotFound/NoData: si prova la variante successiva */ }
            }
        }

        return when {
            trovate.isNotEmpty() -> TrainResult.Success(trovate.values.toList())
            erroreRete != null -> erroreRete
            else -> TrainResult.NotFound("Nessuna stazione trovata per \"$nome\"")
        }
    }

    private fun chiamataAutocompleta(testo: String): TrainResult<List<StazioneAutocomplete>> {
        // URL-encoding del nome: spazi e accenti nel path HTTP vanno codificati
        val nomeEncoded = URLEncoder.encode(testo, "UTF-8").replace("+", "%20")
        val url = "$BASE_URL/autocompletaStazione/$nomeEncoded"
        return try {
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()

            if (!response.isSuccessful) {
                val codice = response.code
                response.close()
                Log.w(TAG_API, "autocompletaStazione: HTTP $codice per $url")
                return TrainResult.NetworkError("Il servizio ha risposto con errore $codice")
            }

            val body = response.body?.string()?.trim()
            if (body.isNullOrEmpty()) {
                return TrainResult.NotFound("Nessuna stazione trovata per \"$testo\"")
            }

            val stazioni = body.lines().mapNotNull { riga ->
                val parts = riga.split("|")
                if (parts.size >= 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                    StazioneAutocomplete(nome = parts[0].trim(), codice = parts[1].trim())
                } else null
            }

            if (stazioni.isEmpty()) {
                TrainResult.NotFound("Nessuna stazione trovata per \"$testo\"")
            } else {
                TrainResult.Success(stazioni)
            }
        } catch (e: Exception) {
            TrainResult.NetworkError(e.message ?: "Errore di rete")
        }
    }

    /**
     * Restituisce i treni in partenza da una stazione a partire da "adesso".
     * Endpoint: partenze/{codStazione}/{dataora-formato-EEE MMM dd yyyy HH:mm:ss}
     */
    fun partenzeDaStazione(codStazione: String, nomeStazione: String): TrainResult<List<PartenzaTreno>> {
        // Formato data richiesto dall'API: es. "Sun Jun 22 2026 11:30:00 GMT+0200"
        val sdf = java.text.SimpleDateFormat("EEE MMM dd yyyy HH:mm:ss 'GMT+0200'", java.util.Locale.ENGLISH)
        val dataOra = sdf.format(java.util.Date())
        val url = "$BASE_URL/partenze/$codStazione/$dataOra"

        return try {
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()

            if (!response.isSuccessful) {
                return TrainResult.NoData("Nessuna partenza disponibile per $nomeStazione")
            }

            val body = response.body?.string()
            if (body.isNullOrEmpty() || body.trim() == "[]") {
                return TrainResult.NoData("Nessuna partenza nelle prossime ore da $nomeStazione")
            }

            val arr = json.parseToJsonElement(body)
            val partenze = mutableListOf<PartenzaTreno>()
            if (arr is kotlinx.serialization.json.JsonArray) {
                for (el in arr) {
                    val o = el as JsonObject
                    val numTreno = o["numeroTreno"]?.jsonPrimitive?.contentOrNull ?: continue
                    val codOrigine = o["codOrigine"]?.jsonPrimitive?.contentOrNull ?: codStazione
                    val destinazione = o["destinazione"]?.jsonPrimitive?.contentOrNull ?: ""
                    val compOrarioPartenza = o["compOrarioPartenza"]?.jsonPrimitive?.contentOrNull ?: ""
                    val oraPartenzaMs = o["orarioPartenza"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: 0L
                    val ritardoTreno = o["ritardo"]?.jsonPrimitive?.contentOrNull?.toIntOrNull()
                    val binario = o["binarioProgrammatoPartenzaDescrizione"]?.jsonPrimitive?.contentOrNull
                        ?: o["binarioEffettivoPartenzaDescrizione"]?.jsonPrimitive?.contentOrNull

                    partenze.add(
                        PartenzaTreno(
                            numeroTreno = numTreno,
                            codStazionePartenza = codOrigine,
                            nomeStazionePartenza = nomeStazione,
                            destinazione = destinazione,
                            orarioPartenza = compOrarioPartenza,
                            timestampMs = oraPartenzaMs,
                            ritardo = ritardoTreno,
                            binario = binario
                        )
                    )
                }
            }

            if (partenze.isEmpty()) {
                TrainResult.NoData("Nessuna partenza nelle prossime ore da $nomeStazione")
            } else {
                TrainResult.Success(partenze)
            }
        } catch (e: Exception) {
            TrainResult.NetworkError(e.message ?: "Errore di rete")
        }
    }

    /**
     * Tabellone arrivi di una stazione: treni in arrivo nelle prossime ore,
     * con provenienza, orario e ritardo. Endpoint speculare a "partenze".
     */
    fun arriviPerStazione(codStazione: String, nomeStazione: String): TrainResult<List<ArrivoTreno>> {
        val sdf = java.text.SimpleDateFormat("EEE MMM dd yyyy HH:mm:ss 'GMT+0200'", java.util.Locale.ENGLISH)
        val dataOra = sdf.format(java.util.Date())
        val url = "$BASE_URL/arrivi/$codStazione/$dataOra"

        return try {
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()

            if (!response.isSuccessful) {
                return TrainResult.NoData("Nessun arrivo disponibile per $nomeStazione")
            }

            val body = response.body?.string()
            if (body.isNullOrEmpty() || body.trim() == "[]") {
                return TrainResult.NoData("Nessun arrivo nelle prossime ore a $nomeStazione")
            }

            val arr = json.parseToJsonElement(body)
            val arrivi = mutableListOf<ArrivoTreno>()
            if (arr is kotlinx.serialization.json.JsonArray) {
                for (el in arr) {
                    val o = el as JsonObject
                    val numTreno = o["numeroTreno"]?.jsonPrimitive?.contentOrNull ?: continue
                    val provenienza = o["origine"]?.jsonPrimitive?.contentOrNull ?: ""
                    val compOrarioArrivo = o["compOrarioArrivo"]?.jsonPrimitive?.contentOrNull ?: ""
                    val oraArrivoMs = o["orarioArrivo"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: 0L
                    val ritardoTreno = o["ritardo"]?.jsonPrimitive?.contentOrNull?.toIntOrNull()
                    val binario = o["binarioProgrammatoArrivoDescrizione"]?.jsonPrimitive?.contentOrNull
                        ?: o["binarioEffettivoArrivoDescrizione"]?.jsonPrimitive?.contentOrNull

                    arrivi.add(
                        ArrivoTreno(
                            numeroTreno = numTreno,
                            codStazioneArrivo = codStazione,
                            provenienza = provenienza,
                            orarioArrivo = compOrarioArrivo,
                            timestampMs = oraArrivoMs,
                            ritardo = ritardoTreno,
                            binario = binario
                        )
                    )
                }
            }

            if (arrivi.isEmpty()) {
                TrainResult.NoData("Nessun arrivo nelle prossime ore a $nomeStazione")
            } else {
                TrainResult.Success(arrivi)
            }
        } catch (e: Exception) {
            TrainResult.NetworkError(e.message ?: "Errore di rete")
        }
    }
}
