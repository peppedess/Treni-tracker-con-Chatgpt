package com.treni.tracker.wear

import kotlinx.serialization.Serializable

// Deve rispecchiare il payload prodotto dal telefono in
// app/.../wear/WearSync.kt (stessi nomi di campo per la deserializzazione)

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
