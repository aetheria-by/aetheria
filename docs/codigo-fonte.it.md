# Codice sorgente

Il codice pubblicato si trova in `app/src/main/java/dev/vis/weather/`. I commenti nel codice sono in inglese, la lingua di lavoro comune nella programmazione; questa guida traduce la struttura e la funzione di ogni parte.

## Dati e astronomia

`data/` contiene calcoli e dati: `Astro.kt` (Sole, Luna e cielo), `Planets.kt`, `Eclipses.kt`, `MeteorShowers.kt`, `Satellites.kt` (passaggi e orbite), `SkyPointer.kt`, `SpaceWeather.kt`, `PhotoPlanner.kt`, `Observations.kt`, `Stats.kt`, oltre a impostazioni, preferenze, posizione e aggiornamenti.

## Interfaccia

`ui/` contiene le schermate: inizio, giorno, metriche, aspetto, impostazioni, luoghi, statistiche e aggiornamento, con componenti in `ui/components/` e sezioni del cielo in `ui/detail/`.

## Avvisi e widget

`alerts/` contiene il motore di avvisi e notifiche. `widget/` contiene i widget della schermata iniziale: Luna, arco del Sole, pianeti, Via Lattea, osservazione e ISS. I testi dell'interfaccia si trovano in `app/src/main/res/values/` e `values-pt-rBR/`.
