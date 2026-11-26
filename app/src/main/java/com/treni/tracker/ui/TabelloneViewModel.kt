package com.treni.tracker.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.treni.tracker.data.AppDatabase
import com.treni.tracker.data.StazioneRecente
import com.treni.tracker.data.stazioniPiuVicine
import com.treni.tracker.network.ArrivoTreno
import com.treni.tracker.network.PartenzaTreno
import com.treni.tracker.network.TrainResult
import com.treni.tracker.network.ViaggiaTrenoClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TabelloneUiState(
    val nomeStazioneSelezionata: String? = null,
    val codStazioneSelezionata: String? = null,
    val suggerimenti: List<String> = emptyList(),
    val stazioniRecenti: List<String> = emptyList(),
    val stazioniVicine: List<String> = emptyList(),
    val partenze: List<PartenzaTreno> = emptyList(),
    val arrivi: List<ArrivoTreno> = emptyList(),
    val caricamento: Boolean = false,
    val messaggio: String? = null
)

class TabelloneViewModel(application: Application) : AndroidViewModel(application) {

    private val client = ViaggiaTrenoClient()
    private val stazioneRecenteDao = AppDatabase.getInstance(application).stazioneRecenteDao()

    private val _uiState = MutableStateFlow(TabelloneUiState())
    val uiState: StateFlow<TabelloneUiState> = _uiState

    private var jobAutocomplete: Job? = null
    private var jobAutoRefresh: Job? = null

    init {
        caricaStazioniRecenti()
    }

    fun consumaMessaggio() {
        _uiState.value = _uiState.value.copy(messaggio = null)
    }

    private fun caricaStazioniRecenti() {
        viewModelScope.launch {
            val recenti = withContext(Dispatchers.IO) { stazioneRecenteDao.recenti() }
            _uiState.value = _uiState.value.copy(stazioniRecenti = recenti.map { it.nome })
        }
    }

    /**
     * Calcola le stazioni principali più vicine alla posizione fornita.
     * La posizione viene letta dalla UI (che gestisce il permesso runtime);
     * il ViewModel si limita a usarla per il calcolo, senza occuparsi
     * direttamente di permessi o sensori di sistema.
     */
    fun aggiornaStazioniVicine(lat: Double, lon: Double) {
        _uiState.value = _uiState.value.copy(stazioniVicine = stazioniPiuVicine(lat, lon))
    }

    fun aggiornaSuggerimenti(testo: String) {
        jobAutocomplete?.cancel()
        if (testo.trim().length < 2) {
            _uiState.value = _uiState.value.copy(suggerimenti = emptyList())
            return
        }
        jobAutocomplete = viewModelScope.launch {
            delay(300)
            val result = withContext(Dispatchers.IO) { client.autocompletaStazione(testo.trim()) }
            if (result is TrainResult.Success) {
                _uiState.value = _uiState.value.copy(suggerimenti = result.data.map { it.nome })
            }
        }
    }

    fun selezionaStazione(nome: String) {
        _uiState.value = _uiState.value.copy(
            nomeStazioneSelezionata = nome,
            suggerimenti = emptyList()
        )

        jobAutoRefresh?.cancel()
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { client.autocompletaStazione(nome) }
            if (result is TrainResult.Success && result.data.isNotEmpty()) {
                // Adotta il nome ufficiale ViaggiaTreno (es. "COMO S. GIOVANNI"
                // anche se l'utente ha scritto "Como San Giovanni"), cosi'
                // tabellone e stazioni recenti restano coerenti
                val stazione = result.data.first()
                _uiState.value = _uiState.value.copy(
                    nomeStazioneSelezionata = stazione.nome,
                    codStazioneSelezionata = stazione.codice
                )
                withContext(Dispatchers.IO) { stazioneRecenteDao.salva(StazioneRecente(nome = stazione.nome)) }
                caricaStazioniRecenti()
                caricaTabellone(stazione.codice, stazione.nome)
                avviaAutoRefresh(stazione.codice, stazione.nome)
            } else {
                // Distingue l'errore di rete (il servizio risponde con errore)
                // da "stazione davvero non trovata", per diagnosi piu' chiare
                val messaggio = if (result is TrainResult.NetworkError) {
                    "Servizio non raggiungibile. Riprova."
                } else {
                    "Stazione non trovata"
                }
                _uiState.value = _uiState.value.copy(messaggio = messaggio)
            }
        }
    }

    private fun avviaAutoRefresh(cod: String, nome: String) {
        jobAutoRefresh = viewModelScope.launch {
            while (true) {
                delay(60_000) // il tabellone si aggiorna da solo ogni minuto
                caricaTabellone(cod, nome)
            }
        }
    }

    fun aggiornaManualmente() {
        val cod = _uiState.value.codStazioneSelezionata
        val nome = _uiState.value.nomeStazioneSelezionata
        if (cod != null && nome != null) {
            caricaTabellone(cod, nome)
        }
    }

    private fun caricaTabellone(cod: String, nome: String) {
        _uiState.value = _uiState.value.copy(caricamento = true)
        viewModelScope.launch {
            val partenzeResult = withContext(Dispatchers.IO) { client.partenzeDaStazione(cod, nome) }
            val arriviResult = withContext(Dispatchers.IO) { client.arriviPerStazione(cod, nome) }

            val partenze = (partenzeResult as? TrainResult.Success)?.data ?: emptyList()
            val arrivi = (arriviResult as? TrainResult.Success)?.data ?: emptyList()

            _uiState.value = _uiState.value.copy(
                caricamento = false,
                partenze = partenze,
                arrivi = arrivi
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        jobAutoRefresh?.cancel()
    }
}
