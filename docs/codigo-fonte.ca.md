# Codi font

El codi publicat viu a `codigo/dev/aetheria/`. Els comentaris del codi són en anglès, la llengua de treball comuna en programació; aquesta guia tradueix l'estructura i la funció de cada part. A la 13.8.125, `HomeEventCard` mostra l'esdeveniment proper al costat de la frase de la nit i el diari va guanyar la secció «Sobre tu», amb objectes, llocs i horaris freqüents comptats només de les entrades del diari, en aquest dispositiu.

## Dades i astronomia

`data/` guarda els càlculs i les dades: `Astro.kt` (Sol, Lluna i cel), `Planets.kt`, `Eclipses.kt`, `MeteorShowers.kt`, `Satellites.kt` (passos i òrbites), `SkyPointer.kt`, `SpaceWeather.kt`, `PhotoPlanner.kt`, `Observations.kt`, `Stats.kt`, a més de configuració, preferències, ubicació i actualitzacions.

## Interfície

`ui/` guarda les pantalles: inici, dia, mètriques, aparença, configuració, llocs, estadístiques i actualització, amb components a `ui/components/` i seccions del cel a `ui/detail/`.

## Alertes i ginys

`alerts/` guarda el motor d'alertes i notificacions. `widget/` guarda els ginys de la pantalla d'inici: Lluna, arc del Sol, planetes, Via Làctia, observació i ISS. Els textos de la interfície viuen a `app/src/main/res/values/` i `values-pt-rBR/`.
