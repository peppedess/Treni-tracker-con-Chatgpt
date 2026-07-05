# Treni Tracker 🚂

App Android nativa per monitorare i treni italiani in tempo reale tramite
l'API pubblica ViaggiaTreno. Interamente in Kotlin e Jetpack Compose con
Material 3 Expressive, sviluppata al 100% da telefono (GitHub Codespaces +
GitHub Actions, nessun PC).

## Funzionalità

- **Monitoraggio treni** per numero, con disambiguazione delle corse omonime,
  controlli periodici in background (WorkManager) e notifiche su ritardi,
  cambi fermata, arrivo e soppressioni.
- **Notifica "viaggio live"** (Android 16 Live Updates / ProgressStyle):
  avanzamento del percorso, ritardo nel chip della status bar e prossima
  fermata, sempre visibili finché il treno è in corsa.
- **Dettaglio treno** con timeline delle fermate (la fermata corrente pulsa),
  orari teorici ed effettivi, statistiche storiche dei ritardi con contatori
  animati, condivisione dello stato e preferiti.
- **Tabellone di stazione** con partenze/arrivi, auto-refresh, stazioni
  vicine via GPS, cronologia ricerche e toolbar flottante espressiva.
- **Ricerca per tratta** con autocomplete stazioni e risultati a cascata.
- **Widget home screen** in Jetpack Glance con tema dinamico Material You.
- **Material You pervasivo**: colori dinamici dal wallpaper su gradienti,
  sfondi e widget; icona adattiva con layer monocromatico; tema
  chiaro/scuro/sistema; animazioni espressive su tutte le schermate
  (spring, swipe-to-dismiss, pull-to-refresh, wavy progress).

## Stack tecnico

Kotlin 2.2 · Jetpack Compose (BOM 2025.12) · Material 3 `1.5.0-alpha11`
(le API Expressive sono pubbliche solo sulle alpha — vedi commento di
guardia in `app/build.gradle.kts` prima di alzare il pin) · Room 2.8 + KSP ·
WorkManager · OkHttp · kotlinx-serialization · Jetpack Glance · AGP 8.13 ·
compileSdk 36 / minSdk 26.

## Build e installazione

Ogni push su `main` esegue la build su GitHub Actions e pubblica due
artifact: **`treni-tracker-apk-release`** (consigliato: più veloce, da
installare sul telefono) e `treni-tracker-apk-debug`. Entrambi sono firmati
con il keystore persistente in `keystore/` — quindi ogni APK si installa
come aggiornamento del precedente, e il `versionCode` cresce col numero di
run. ⚠️ Il keystore committato è di comodo per uso personale: **non**
usarlo per una pubblicazione sul Play Store.

## Note sull'API ViaggiaTreno

- I nomi ufficiali delle stazioni usano abbreviazioni incoerenti
  ("COMO S. GIOVANNI" ma "SAN BENEDETTO DEL TRONTO"): il client prova
  automaticamente le varianti San/Santa/Santo ↔ "S." e unisce i risultati.
- I treni FSE (Ferrovie del Sud Est) non sono esposti dall'API.
- L'API non è documentata ufficialmente: comportamenti soggetti a cambi.

## Roadmap

- Migrazione a single-activity con Navigation Compose e transizioni
  shared-element (card → dettaglio), con predictive back.

Progetto personale, sviluppato in coppia con Claude (Anthropic).
