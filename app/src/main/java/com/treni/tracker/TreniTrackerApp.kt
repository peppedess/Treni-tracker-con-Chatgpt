package com.treni.tracker

import android.app.Application
import com.google.android.material.color.DynamicColors
import com.treni.tracker.util.ThemeManager

class TreniTrackerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Material You: applica i colori estratti dal wallpaper alle
        // Activity con tema View (Android 12+). Il tema Compose fa lo
        // stesso in ui/theme/Theme.kt, dove dal tema dinamico vengono
        // derivati anche gradiente hero e sfondi per schermata.
        DynamicColors.applyToActivitiesIfAvailable(this)
        // Applica il tema chiaro/scuro/sistema scelto dall'utente
        ThemeManager.applicaTemaSalvato(this)
    }
}
