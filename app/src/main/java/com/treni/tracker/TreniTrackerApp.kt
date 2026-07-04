package com.treni.tracker

import android.app.Application
import com.treni.tracker.util.ThemeManager

class TreniTrackerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Dynamic color (Material You) disattivato deliberatamente:
        // la palette sobria "blu ferroviario" e' definita staticamente in
        // ui/theme/Color.kt e non deve essere sovrascritta dal wallpaper.
        // Per riattivarlo: DynamicColors.applyToActivitiesIfAvailable(this)
        // Applica il tema chiaro/scuro/sistema scelto dall'utente
        ThemeManager.applicaTemaSalvato(this)
    }
}
