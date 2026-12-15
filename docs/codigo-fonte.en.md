# Source code

The published code lives in `codigo/dev/aetheria/`. Code comments are in English, the common working language in programming; this guide translates the structure and the role of each part. In 13.8.125, `HomeEventCard` shows the upcoming event beside the night summary and the diary gained an “About you” section, with frequent objects, places and times counted only from diary entries, on this device.

## Data and astronomy

`data/` holds calculations and data: `Astro.kt` (Sun, Moon and sky), `Planets.kt`, `Eclipses.kt`, `MeteorShowers.kt`, `Satellites.kt` (passes and orbits), `SkyPointer.kt`, `SpaceWeather.kt`, `PhotoPlanner.kt`, `Observations.kt`, `Stats.kt`, plus settings, preferences, location and updates.

## Interface

`ui/` holds the screens: home, day, metrics, appearance, settings, places, statistics and update, with components in `ui/components/` and sky sections in `ui/detail/`.

## Alerts and widgets

`alerts/` holds the alert and notification engine. `widget/` holds the home-screen widgets: Moon, Sun arc, planets, Milky Way, stargazing and ISS. Interface texts live in `app/src/main/res/values/` and `values-pt-rBR/`.
