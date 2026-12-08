**Languages:**

| 🇧🇷<br>**[Português](README.md)** | 🇮🇹<br>**[Italiano](README.it.md)** | 🇷🇺<br>**[Русский](README.ru.md)** | 🇬🇧<br>**[English](README.en.md)** | 🇪🇸<br>**[Català](README.ca.md)** |
|:---:|:---:|:---:|:---:|:---:|

# Aetheria

> **Aetheria** is an astronomy app for Android, centred on the night: the top
> of the screen is the sky — observing, the Moon, the Milky Way, planets, meteors,
> aurora, eclipses and satellites — and the weather is only there to support
> observing. No accounts, no adverts, no tracking, no Google Play Services.

Current version: **13.8.113** · Package `dev.aetheria` · Android 7.0+

**Download:** [releases list](https://github.com/aetheria-by/aetheria/releases) — pick a version and download the APK.

## The app

The home screen brings together the essentials from both sides of the sky, in 6 sections:

**Umbral (the night)**
- **Milky Way tonight** — tonight's window, or "no Milky Way window tonight" with the next date and times
- **Stargazing today** — score from 0 to 100% on the Poor / Fair / Good / Excellent scale, cloud, moonlight and best time
- **Next 30 nights** — lunar calendar

**Lume (the day)**
- **Sun arc** — first light, sunrise, sunset and last light, with the length of the day
- **Sun today** — sunset direction, solar noon, elevation, golden hour and blue hour
- **Daylight** — change from yesterday, yearly chart, longest and shortest day, solstice

The **Umbral** and **Lume** tabs (bottom bar) bring together the rest: full sky chart,
astronomy events calendar, sky pointer, visible planets, meteor showers, aurora and space
weather, eclipses, satellites, bright comets, Messier catalogue, object search, field-of-view
simulator, observation diary and the observation-support cards (cloud cover, precipitation,
visibility, air quality, UV index, feels-like temperature, thermal comfort, seeing and night clouds).

## What's new in 13.8.1

- **Local sky memory** — the history of seeing, the Milky Way and dew for that place, only on the device, with no account and no cloud
- **Blackout mode** — extreme red, no white or blue light, no non-astronomy notifications, brightness at minimum
- **What I won't see** — says honestly what cannot be seen today and why
- **"Almost" diary entries** — almost there, but it clouded over; it appeared for 3 minutes and was gone; only out of the corner of the eye
- **Pointer with stop and breathe** — 15 to 20 seconds of a nearly black screen, with only the name and altitude
- **Inverted calendar** — shows the worst nights of the month
- **Export the diary to a local file** — with texts, audio and photos, and import it back, with no cloud and no account
- **Total darkness window of the night** — with a countdown
- **Night list** — with the targets chosen before going out, marked as you find them
- **Eye adaptation timer** — 20 to 30 minutes on a red screen
- **Orbit Mode** — when entering a planet's orbit, the sky chart becomes an orbit map, with the moons 50% smaller and at distances close to the real ones

## What changed since 13.8.1

- **Automatic Orbit Mode** — zooming into a planet turns the chart into an orbit map, with the complete orbit and all of the planet's moons at distances close to the real ones (Jupiter 115, Saturn 274, Uranus 29, Neptune 16); the Sun's orbit shows the planets, and from the solar map you can enter a planet's orbit and come back
- **248 real photos** — every object with a verifiable real photo has a real photo on its card
- **Translucent Mode** — in Appearance, the Card Look can be Filled or Translucent (on by default); the effect applies to the whole interface
- **Search next to the pill** — a button with a magnifier next to the navigation bar, which opens the same search as the sky chart
- **Performance and usability improvements**

The code for each astronomy feature, in its own zip, is at
[Aetheria features — code](https://github.com/aetheria-by/aetheria-by/blob/main/FUNCOES.md).

## Astronomy features

- **Astronomical night** — first and last light calculated from the Sun's elevation (−18°), not fixed times
- **Golden hour and blue hour** — from the Sun's elevation
- **Milky Way window** — when the galactic core is above the horizon during astronomical night
- **Visible planets** — Mercury to Saturn, from Keplerian elements (JPL), with altitude, direction, magnitude, rise and set
- **Meteor showers** — 17 showers (IMO 2026), peak, ZHR, radiant, parent body and the Moon on the night of the peak
- **Aurora and space weather** — Kp index in real time and 3-day forecast (NOAA SWPC)
- **Eclipses** — 24 events 2026–2030 (Espenak/NASA), with visibility in Brazil
- **Sky pointer** — guided: the best visible target right now leads, with a direct instruction ("Point the phone at NNW 329°, 88° above the horizon") and a live arrow showing which way to turn and how far up or down; below it stays the list of what is in the direction the phone is pointing at (planets, Moon, Milky Way core, Messier objects and constellations), with direction, altitude, best time for a photo, equipment needed and photo tips; it also works with the camera: the target appears over the real image of the sky. For difficult targets, the "stop and breathe" mode pauses for 15 to 20 seconds on a nearly black screen, with only the name and altitude
- **Full sky chart** — a drawn, live celestial chart, only thin lines joining the stars, with labels, no figures and no background photo; stars, constellations, Messier objects, planets, the Moon and the Milky Way core, with −1 h / now / +1 h; the Moon and Sun are larger; and Orbit Mode: when entering a planet's orbit, the chart becomes an orbit map, with the moons at distances close to the real ones
- **Astronomy events calendar** — eclipses, meteor showers, planet oppositions and conjunctions, Mercury and Venus elongations and ISS passes in one place, with reminders
- **Bright comets** — faint comets also appear in search, marked as telescope-only, with magnitude; when a comet is visible, where it is, its magnitude and best time (orbital elements from the JPL Small-Body Database)
- **Full Messier catalogue** — all 110 objects with search and a filter by type (nebula, cluster, galaxy), magnitude, size, constellation and best season; galaxies show their type: spiral, barred spiral, elliptical, lenticular, irregular; tapping an object takes you to its guided pointer
- **Object search** — search for any star, planet, Messier object or constellation and go straight to it, in the guided pointer or on the sky chart
- **Field-of-view simulator** — telescope focal length and aperture and camera sensor, to see how each target frames and plan the photo; with a short explanation and an example of use
- **Live ISS on the map** — the station's position in real time on the map, with its track, the day/night line and the next passes
- **Hourly night clouds** — a chart of cloud cover through the astronomical night, to plan the outing
- **Moonrise and moonset** — the Moon's rise and set times and the illuminated percentage, next to the lunar calendar
- **Observation diary** — record what you saw, with date, place and notes, stored only on the device, with no account and no cloud; with "Almost" entries (almost there, but it clouded over) and diary export and import as a local file
- **Seeing forecast** — air steadiness for astrophotography tonight, from cloud cover, wind and humidity
- **Satellite passes** — ISS, Tiangong and Hubble, with time, direction and elevation (TLEs from CelesTrak)
- **Photo planner** — best night and time in the next 30 days for the Milky Way, Moon or a planet
- **Dew alert** — warns when dew may fog the lens
- **Red night mode** — preserves night vision

## Widgets

Seven astronomy widgets on the home screen: stargazing, Moon, Milky Way,
Sun arc, planets, ISS and satellites, and Umbral & Lume (Sun/Moon). Tapping a widget
opens the matching section in the app.

## Alerts and notifications

All optional, in **Settings → Alerts and notifications**. Each alert has its own
screen, with settings, an explanation of how it works and a test button.

| Alert | What it does |
|---|---|
| **ISS** | Warns when a visible pass of the ISS, Tiangong or Hubble starts within the next hour |
| **Meteor shower** | Warns on the day of a meteor shower's peak |
| **Eclipse** | Warns on the eve and on the day of an eclipse visible from Brazil |
| **Aurora** | Watches when the Kp reaches your latitude's threshold |
| **Milky Way** | Warns when there is a Milky Way window tonight |
| **Stargazing** | Warns when the night reaches the observing score you chose |
| **Dew** | Warns when dew may fog the lens (at most once per night) |

## Appearance

Modern and professional appearance, using
Material 3 Expressive components: System / Light / Dark theme, OLED black, colours
from the wallpaper (Material You) or custom colours, rounded corners, filled cards.
Three fonts: **Default** (Google Sans Flex), **Spatial** (Space Grotesk) and
**Dyslexia** (OpenDyslexic, with extra letter and line spacing). In Appearance, the **Card Look** can be Filled or Translucent.

## Privacy

- **No accounts, no adverts, no analytics, no tracking.**
- Location is only used to calculate the sky and look up the place name.
- **No Google Play Services**: location uses Android's `LocationManager`, and the app works on ROMs without Google (GrapheneOS, LineageOS, CalyxOS, /e/OS).
- The app only connects to:
  - [Open-Meteo](https://open-meteo.com) — forecast, air quality and place search (CC BY 4.0)
  - [OpenStreetMap Nominatim](https://nominatim.openstreetmap.org) — place name
  - [NOAA SWPC](https://services.swpc.noaa.gov) — Kp index (public domain, US government)
  - [CelesTrak](https://celestrak.org) — satellite orbital elements (TLEs)
  - [GitHub](https://github.com/aetheria-by/aetheria/releases) — update check (can be switched off)

## Install

1. Open the **[releases list](https://github.com/aetheria-by/aetheria/releases)** on your phone, pick a version and download the file `app-release.apk`.
2. Open the downloaded file. If Android asks, allow the browser or the file manager to **install unknown apps**.
3. Tap **Install**.

### Updates

The app checks this repository's **Releases** when it opens (at most once every 6 hours)
and offers new versions in a dialogue. Tap **Update** and Android asks to
confirm the installation. The check can be switched off or done manually in
*Settings → Updates*. The check is a single anonymous request to GitHub's public
API. Installing over the top only works if the new APK has the same signature
as the installed one.

## Build

You need a **JDK 17 or newer**. The rest (Gradle, Android Gradle Plugin,
libraries and the Android SDK platform) is downloaded automatically on the first build.

```bash
git clone https://github.com/aetheria-by/aetheria.git
cd aetheria
./gradlew assembleRelease        # Windows: gradlew.bat assembleRelease
```

The APK is in `app/build/outputs/apk/release/`. Or open the folder in
**Android Studio** and press *Run*.

If you do not have the Android SDK yet, install
[Android Studio](https://developer.android.com/studio) or the command-line
tools once and point `ANDROID_HOME` (or `sdk.dir` in `local.properties`) at
it. Gradle downloads the platform version it needs on its own.

<details>
<summary><b>Sign your own release builds</b></summary>

Without a key, release builds are signed with the debug key, which is fine
for testing. To sign with your own key, create `keystore.properties` in the
project root (the file is ignored by git):

```properties
storeFile=app/release.jks
storePassword=your-keystore-password
keyAlias=your-alias
keyPassword=your-key-password
```

Or use the environment variables `SIGNING_STORE_FILE`, `SIGNING_STORE_PASSWORD`,
`SIGNING_KEY_ALIAS` and `SIGNING_KEY_PASSWORD`.

Note: Android only installs an update over an app if both are signed
with the same key. Builds signed by you do not update the official
release, and vice versa.

</details>

<details>
<summary><b>Project structure</b></summary>

```
app/src/main/java/dev/vis/weather/
├── alerts/     alert engine, notifications, scheduling (WorkManager + exact alarms)
├── data/       Open-Meteo client, models, astronomy (planets, meteors, eclipses,
│               satellites, sky pointer, photo planner), preferences, cache
├── ui/         Jetpack Compose screens: main, Umbral, Lume, alerts, settings
│   ├── components/   charts, cards, icons, compass, sensor effects, settings rows
│   ├── detail/       detail screens for the Sun, the Moon and the indices
│   └── theme/        colour, typography
└── widget/     Jetpack Glance widgets, background updates, widget art
```

Built with Kotlin, Jetpack Compose, Material 3 Expressive, Jetpack Glance and
WorkManager. The only other library is
[material-color-utilities](https://github.com/jordond/MaterialKolor) for the
colour schemes.

</details>

## Report a bug

Open an [issue in this repository](https://github.com/aetheria-by/aetheria/issues).
Bugs are reported here, not in the original repository.

## Credits

- This app is based on **Expressive Weather by visiuun** —
  [original repository](https://github.com/visiuun/expressive-weather) — and
  was modified by Aetheria.
- Forecast and air quality by **[Open-Meteo.com](https://open-meteo.com)**, licence
  [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), from national
  weather services and Copernicus CAMS.
- Place names and maps © **[OpenStreetMap](https://www.openstreetmap.org/copyright)**
  contributors, ODbL.
- Space weather: **[NOAA Space Weather Prediction Center](https://www.swpc.noaa.gov)**.
  Orbital elements: **[CelesTrak](https://celestrak.org)**. Eclipses: Fred Espenak /
  NASA GSFC catalogue. Meteor showers: International Meteor Organization (IMO).
  Comets: orbital elements from the **[JPL Small-Body Database](https://ssd.jpl.nasa.gov/sbdb.cgi)**.
  Messier catalogue: **[SEDS](https://messier.obspm.fr)**.
- Fonts: **Google Sans Flex** and **Space Grotesk** (SIL Open Font License),
  **OpenDyslexic** (SIL OFL).
- Sky chart: real photos of nebulae and galaxies from the
  **[DESI Legacy Imaging Surveys](https://www.legacysurvey.org)**; the M87* photo from the
  **[Event Horizon Telescope Collaboration](https://eventhorizontelescope.org)**; the Sun
  texture from the **[NASA Solar Dynamics Observatory (SDO)](https://sdo.gsfc.nasa.gov)**;
  confirmed planets from the **[NASA Exoplanet Archive](https://exoplanetarchive.ipac.caltech.edu)**.
- Design, motion and colour from **Material 3 Expressive** (Google).

## Licence

The code has two parts, under different licences — see the `NOTICE` file in the root:

- **New Aetheria code** (astronomy functions and all modifications):
  free to use, modify and share for **non-commercial** purposes. Aetheria asks for no credit for anything.
- **Original code**: **[CC BY-NC 4.0](LICENSE)** —
  free to use, modify and share for **non-commercial** purposes, as long as
  changes are indicated. The credit to the original author is in Credits, above.

> There is no owner, no licence to ask for. What was made was made to be used.

© 2026 Aetheria
