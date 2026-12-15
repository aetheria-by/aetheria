# Codice sorgente

Il codice pubblicato si trova in `codigo/dev/aetheria/`. I commenti nel codice sono in inglese, la lingua di lavoro comune nella programmazione; questa guida traduce la struttura e la funzione di ogni parte. Nella 13.8.125, `HomeEventCard` mostra l'evento prossimo accanto alla frase della notte e il diario ha guadagnato la sezione “Su di te”, con oggetti, luoghi e orari frequenti contati solo dalle voci del diario, su questo dispositivo.

## Dati e astronomia

`data/` contiene calcoli e dati: `Astro.kt` (Sole, Luna e cielo), `Planets.kt`, `Eclipses.kt`, `MeteorShowers.kt`, `Satellites.kt` (passaggi e orbite), `SkyPointer.kt`, `SpaceWeather.kt`, `PhotoPlanner.kt`, `Observations.kt`, `Stats.kt`, oltre a impostazioni, preferenze, posizione e aggiornamenti.

## Interfaccia

`ui/` contiene le schermate: inizio, giorno, metriche, aspetto, impostazioni, luoghi, statistiche e aggiornamento, con componenti in `ui/components/` e sezioni del cielo in `ui/detail/`.

## Avvisi e widget

`alerts/` contiene il motore di avvisi e notifiche. `widget/` contiene i widget della schermata iniziale: Luna, arco del Sole, pianeti, Via Lattea, osservazione e ISS. I testi dell'interfaccia si trovano in `app/src/main/res/values/` e `values-pt-rBR/`.
