**Languages:**

| 🇧🇷<br>**[Português](README.md)** | 🇮🇹<br>**[Italiano](README.it.md)** | 🇷🇺<br>**[Русский](README.ru.md)** | 🇬🇧<br>**[English](README.en.md)** | 🇪🇸<br>**[Català](README.ca.md)** |
|:---:|:---:|:---:|:---:|:---:|

# Aetheria

> **Aetheria** is an astronomy app for Android, rebuilt from
> [Expressive Weather](https://github.com/visiuun/expressive-weather), by
> [visiuun](https://github.com/visiuun). The top of the screen is the night sky — observation
> score, Moon, best time, Milky Way window, planets, meteor showers,
> aurora, eclipses and satellite passes — and the weather is only there as support
> for watching the sky. No accounts, no adverts, no tracking, no Google Play Services.
> The icon is the Aetheria logo (thin white circle and white crescent on black).

Current version: **13.8** · Package `dev.aetheria` · Android 7.0+

## The app

The home screen has only the most useful items from both sides of the sky, in 6 sections:

**Umbral (the night)**
- **Milky Way tonight** — tonight's window, or "no window tonight" with the next date and times
- **Stargazing today** — score from 0 to 100% with the Poor / Fair / Good / Excellent scale, cloud, moonlight and best time
- **Next 30 nights** — lunar calendar

**Lume (the day)**
- **Sun arc** — first light, sunrise, sunset and last light, with the length of the day
- **Sun today** — sunset direction, solar noon, elevation, golden hour and blue hour
- **Daylight** — change from yesterday, annual chart, longest and shortest day, solstice

The **Umbral** and **Lume** tabs (bottom bar) bring the rest: sky pointer,
visible planets, meteor showers, aurora and space weather, eclipses, satellites,
photo planner and the observation support cards (cloud cover, precipitation,
visibility, air quality, UV index, feels-like temperature, thermal comfort).

## Astronomy functions

- **True astronomical night** — first and last light calculated from the Sun's elevation (−18°), not from fixed times
- **Golden hour and blue hour** — from the Sun's elevation
- **Milky Way window** — when the galactic core is above the horizon during astronomical night
- **Visible planets** — Mercury to Saturn, from Keplerian elements (JPL), with altitude, direction, magnitude, rise and set
- **Meteor showers** — 17 showers (IMO 2026), peak, ZHR, radiant, parent body and the Moon on the night of the peak
- **Aurora and space weather** — Kp index in real time and a 3-day forecast (NOAA SWPC)
- **Eclipses** — 24 events 2026–2030 (Espenak/NASA), with visibility in Brazil
- **Sky pointer** — point your phone at the sky and see what is in that direction (planets, Moon, Milky Way core), with direction, altitude and best time for a photo
- **Satellite passes** — ISS, Tiangong and Hubble, with time, direction and elevation (TLEs from CelesTrak)
- **Photo planner** — best night and time in the next 30 days for the Milky Way, the Moon or a planet
- **Dew alert** — warns when dew may fog the lens
- **Red night mode** — preserves night vision

## Widgets

Seven astronomy widgets on the home screen: stargazing, Moon, Milky Way,
Sun arc, planets, ISS and satellites, and Umbral & Lume (Sun/Moon). Tap a widget
to open the matching section in the app.

## Alerts and notifications

All optional, in **Settings → Alerts and notifications**. Each alert has its
own screen with settings, an explanation of how it works and a test button.

| Alert | What it does |
|---|---|
| **ISS** | Warns when a visible pass of the ISS, Tiangong or Hubble starts within the next hour |
| **Meteor shower** | Warns on the day of the peak of a meteor shower |
| **Eclipse** | Warns on the day before and on the day of an eclipse visible from Brazil |
| **Aurora** | Watch when Kp reaches the threshold for your latitude |
| **Milky Way** | Warns when there is a Milky Way window tonight |
| **Stargazing** | Warns when the night reaches the observation score you chose |
| **Dew** | Warns when dew may fog the lens (at most once per night) |

## Appearance

The design is the original creator's, modern and professional, with the
Material 3 Expressive components: System / Light / Dark theme, OLED Black, colours from the
wallpaper (Material You) or customised, rounded corners, filled cards.
Default font Google Sans Flex; **Space Grotesk** as a secondary option; a
reading option for dyslexia (OpenDyslexic) with wider spacing between letters and lines.

## Privacy

- **No accounts, no adverts, no analytics, no tracking.**
- Location is only used to calculate the sky and look up the place name.
- **No Google Play Services**: location uses Android's `LocationManager`, and the app works on ROMs without Google (GrapheneOS, LineageOS, CalyxOS, /e/OS).
- Network data goes only to:
  - [Open-Meteo](https://open-meteo.com) — forecast, air quality and place search (CC BY 4.0)
  - [OpenStreetMap Nominatim](https://nominatim.openstreetmap.org) — place name
  - [NOAA SWPC](https://services.swpc.noaa.gov) — Kp index (public domain, US government)
  - [CelesTrak](https://celestrak.org) — satellite orbital elements (TLEs)
  - [GitHub](https://github.com/aetheria-by/aetheria/releases) — update check (can be switched off)

## Install

1. Open the **[latest release](https://github.com/aetheria-by/aetheria/releases/latest)** on your phone and download the file `aetheria-13.8.apk`.
2. Open the downloaded file. If Android asks, allow the browser or the file manager to **install unknown apps**.
3. Tap **Install**.

### Updates

The app checks this repository's **Releases** when it opens (at most once every 6 hours)
and offers new versions in a dialogue. Tap **Update** and Android asks you to
confirm the installation. You can switch it off or check manually in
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

The APK ends up in `app/build/outputs/apk/release/`. Or open the folder in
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
storePassword=sua-senha-do-keystore
keyAlias=seu-alias
keyPassword=sua-senha-da-chave
```

Or use the environment variables `SIGNING_STORE_FILE`, `SIGNING_STORE_PASSWORD`,
`SIGNING_KEY_ALIAS` and `SIGNING_KEY_PASSWORD`.

Note: Android only installs an update over an app if both were signed with
the same key. Builds signed by you do not update the official release, and
vice versa.

</details>

<details>
<summary><b>Project structure</b></summary>

```
app/src/main/java/dev/vis/weather/
├── alerts/     motor de alertas, notificações, agendamento (WorkManager + alarmes exatos)
├── data/       cliente Open-Meteo, modelos, astronomia (planetas, meteoros, eclipses,
│               satélites, apontador do céu, planejador de foto), preferências, cache
├── ui/         telas em Jetpack Compose: principal, Umbral, Lume, alertas, configurações
│   ├── components/   gráficos, cartões, ícones, bússola, efeitos de sensor, linhas de configuração
│   ├── detail/       telas de detalhe do Sol, da Lua e dos índices
│   └── theme/        cor, tipografia
└── widget/     widgets em Jetpack Glance, atualização em segundo plano, arte dos widgets
```

Made with Kotlin, Jetpack Compose, Material 3 Expressive, Jetpack Glance and
WorkManager. The only other library is the
[material-color-utilities](https://github.com/jordond/MaterialKolor) for the colour
schemes.

</details>

## Report a bug

Open an [issue in this repository](https://github.com/aetheria-by/aetheria/issues).
The app belongs to Aetheria; bugs are reported here, not in the original repository.

## Credits

- This app is based on **Expressive Weather**, by **visiuun** —
  [original repository](https://github.com/visiuun/expressive-weather).
  Credit goes only to the original creator, exactly as he required in his licence.
- Forecast and air quality by **[Open-Meteo.com](https://open-meteo.com)**, licence
  [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), from national
  weather services and Copernicus CAMS.
- Place names and maps © **[OpenStreetMap](https://www.openstreetmap.org/copyright)**
  contributors, ODbL.
- Space weather: **[NOAA Space Weather Prediction Center](https://www.swpc.noaa.gov)**.
  Orbital elements: **[CelesTrak](https://celestrak.org)**. Eclipses: Fred Espenak /
  NASA GSFC catalogue. Meteor showers: International Meteor Organization (IMO).
- Fonts: **Google Sans Flex** and **Space Grotesk** (SIL Open Font License),
  **OpenDyslexic** (SIL OFL).
- Design, motion and colour from **Material 3 Expressive** (Google).

## Licence

The code has two parts, under different licences — see the `NOTICE` file in the root:

- **Original code** (Expressive Weather, by visiuun): **[CC BY-NC 4.0](LICENSE)** —
  free to use, change, fork and share for **non-commercial** purposes, provided
  credit is given as "Expressive Weather by visiuun" with a link to the original
  repository, and provided you say what was changed.
- **New Aetheria code** (astronomy functions and all modifications):
  **public domain**. Aetheria asks for no credit for anything.

> There is no owner, no licence to ask for. What was made was made to be used.

© 2026 Aetheria
