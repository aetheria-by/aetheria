# Source code

The published code lives in `codigo/dev/aetheria/`. Code comments are in English, the common warkin leid in programmin; this guide translates the structure an the role o ilka pairt. In 13.8.125, `HomeEventCard` shaws the upcomin event aside the nicht summary an the diary gained an “Aboot ye” section, wi frequent objects, places an times countit anerly frae diary entries, on this device.

## Data an astronomy

`data/` hauds calculations an data: `Astro.kt` (Sun, Muin an sky), `Planets.kt`, `Eclipses.kt`, `MeteorShowers.kt`, `Satellites.kt` (passes an orbits), `SkyPointer.kt`, `SpaceWeather.kt`, `PhotoPlanner.kt`, `Observations.kt`, `Stats.kt`, plus settings, preferences, location an updates.

## Interface

`ui/` hauds the screens: hame, day, metrics, appearance, settings, places, statistics an update, wi components in `ui/components/` an sky sections in `ui/detail/`.

## Alerts an widgets

`alerts/` hauds the alert an notification engine. `widget/` hauds the hame-screen widgets: Muin, Sun arc, planets, Milky Way, stargazin an ISS. Interface texts live in `app/src/main/res/values/` an `values-pt-rBR/`.
