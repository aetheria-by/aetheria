**Idiomes:**

| 🇧🇷<br>**[Português](README.md)** | 🇮🇹<br>**[Italiano](README.it.md)** | 🇷🇺<br>**[Русский](README.ru.md)** | 🇬🇧<br>**[English](README.en.md)** | 🇪🇸<br>**[Català](README.ca.md)** |
|:---:|:---:|:---:|:---:|:---:|

# Aetheria

> **Aetheria** és una aplicació d'astronomia per a Android, reconstruïda a partir de
> [Expressive Weather](https://github.com/visiuun/expressive-weather), de
> [visiuun](https://github.com/visiuun). La part superior de la pantalla és el cel nocturn — puntuació
> d'observació, Lluna, millor hora, finestra de la Via Làctia, planetes, pluges de meteors,
> aurora, eclipsis i passos de satèl·lits — i el clima queda només com a suport per a
> observar el cel. Sense comptes, sense anuncis, sense seguiment, sense Google Play Services.
> L'ícone és el logotip d'Aetheria (cercle prim blanc i creixent blanc sobre negre).

Versió actual: **13.8** · Paquet `dev.aetheria` · Android 7.0+

## L'aplicació

La pantalla inicial té només el més útil dels dos costats del cel, en 6 seccions:

**Umbral (la nit)**
- **Via Làctia aquesta nit** — finestra d'aquesta nit, o "sense finestra aquesta nit" amb la pròxima data i hores
- **Observació d'estrelles avui** — puntuació de 0 a 100% amb l'escala Dolenta / Acceptable / Bona / Excel·lent, núvols, claror de Lluna i millor hora
- **Pròximes 30 nits** — calendari lunar

**Lume (el dia)**
- **Arc del Sol** — primera llum, sortida, posta i última llum, amb la durada del dia
- **Sol avui** — direcció de la posta de sol, migdia solar, elevació, hora daurada i hora blava
- **Llum del dia** — variació respecte a ahir, gràfic anual, dia més llarg i més curt, solstici

Les pestanyes **Umbral** i **Lume** (barra inferior) porten la resta: apuntador del cel,
planetes visibles, pluges de meteors, aurora i clima espacial, eclipsis, satèl·lits,
planificador de fotos i les targetes de suport a l'observació (nuvolositat, precipitació,
visibilitat, qualitat de l'aire, índex UV, sensació tèrmica, confort tèrmic).

## Funcions d'astronomia

- **Nit astronòmica veritable** — primera i última llum calculades per l'elevació del Sol (−18°), no per horaris fixos
- **Hora daurada i hora blava** — per l'elevació del Sol
- **Finestra de la Via Làctia** — quan el nucli galàctic és per sobre de l'horitzó durant la nit astronòmica
- **Planetes visibles** — Mercuri a Saturn, per elements keplerians (JPL), amb alçada, direcció, magnitud, sortida i posta
- **Pluges de meteors** — 17 pluges (IMO 2026), pic, ZHR, radiant, cos parental i la Lluna la nit del pic
- **Aurora i clima espacial** — índex Kp en temps real i previsió de 3 dies (NOAA SWPC)
- **Eclipsis** — 24 esdeveniments 2026–2030 (Espenak/NASA), amb visibilitat al Brasil
- **Apuntador del cel** — apunta el mòbil cap al cel i veu què hi ha en aquella direcció (planetes, Lluna, nucli de la Via Làctia), amb direcció, alçada i millor hora per a la foto
- **Passos de satèl·lits** — ISS, Tiangong i Hubble, amb hora, direcció i elevació (TLEs del CelesTrak)
- **Planificador de fotos** — millor nit i hora en els pròxims 30 dies per a Via Làctia, Lluna o planeta
- **Alerta de rosada** — avisa quan la rosada pot entelar la lent
- **Mode nocturn vermell** — preserva la visió nocturna

## Ginys

Set ginys astronòmics a la pantalla inicial: observació d'estrelles, Lluna, Via Làctia,
arc del Sol, planetes, ISS i satèl·lits, i Umbral & Lume (Sol/Lluna). Toca un giny
per obrir la secció corresponent a l'app.

## Alertes i notificacions

Tot opcional, a **Configuració → Alertes i notificacions**. Cada alerta té la seva
pantalla amb configuració, explicació de com funciona i botó de prova.

| Alerta | Què fa |
|---|---|
| **ISS** | Avisa quan comença un pas visible de la ISS, Tiangong o Hubble en la pròxima hora |
| **Pluja de meteors** | Avisa el dia del pic d'una pluja de meteors |
| **Eclipsi** | Avisa la vigília i el dia d'un eclipsi visible des del Brasil |
| **Aurora** | Vigilància quan el Kp arriba al llindar de la teva latitud |
| **Via Làctia** | Avisa quan hi ha finestra de la Via Làctia aquesta nit |
| **Observació d'estrelles** | Avisa quan la nit arriba a la puntuació d'observació que has triat |
| **Rosada** | Avisa quan la rosada pot entelar la lent (com a màxim 1 cop per nit) |

## Aparença

El disseny és el del creador original, modern i professional, amb els components del
Material 3 Expressive: tema Sistema / Clar / Fosc, Negre OLED, colors pel fons de
pantalla (Material You) o personalitzats, cantonades arrodonides, targetes plenes.
Font per defecte Google Sans Flex; **Space Grotesk** com a opció secundària; opció de
lectura per a dislèxia (OpenDyslexic) amb més espai entre lletres i línies.

## Privacitat

- **Sense comptes, sense anuncis, sense analítica, sense seguiment.**
- La ubicació només serveix per calcular el cel i cercar el nom del lloc.
- **Sense Google Play Services**: la ubicació utilitza el `LocationManager` d'Android, i l'app funciona en ROMs sense Google (GrapheneOS, LineageOS, CalyxOS, /e/OS).
- Les dades de xarxa van només a:
  - [Open-Meteo](https://open-meteo.com) — previsió, qualitat de l'aire i cerca de llocs (CC BY 4.0)
  - [OpenStreetMap Nominatim](https://nominatim.openstreetmap.org) — nom del lloc
  - [NOAA SWPC](https://services.swpc.noaa.gov) — índex Kp (domini públic, govern dels EUA)
  - [CelesTrak](https://celestrak.org) — elements orbitals (TLEs) de satèl·lits
  - [GitHub](https://github.com/aetheria-by/aetheria/releases) — comprovació d'actualitzacions (es pot desactivar)

## Instal·lació

1. Obre la **[darrera versió](https://github.com/aetheria-by/aetheria/releases/latest)** al mòbil i baixa el fitxer `aetheria-13.8.apk`.
2. Obre el fitxer baixat. Si l'Android et pregunta, permet que el navegador o el gestor de fitxers **instal·li aplicacions desconegudes**.
3. Toca **Instal·la**.

### Actualitzacions

L'app comprova les **Releases** d'aquest repositori en obrir-la (com a màxim cada 6 hores)
i ofereix les noves versions en una finestra. Toca **Actualitza** i l'Android demana
confirmar la instal·lació. Es pot desactivar o comprovar manualment a
*Configuració → Actualitzacions*. La comprovació és una única petició anònima a l'API pública
de GitHub. La instal·lació per sobre només funciona si l'APK nou té la mateixa signatura
que l'instal·lat.

## Compilació

Cal un **JDK 17 o més recent**. La resta (Gradle, Android Gradle Plugin,
biblioteques i la plataforma de l'Android SDK) es baixa automàticament a la primera compilació.

```bash
git clone https://github.com/aetheria-by/aetheria.git
cd aetheria
./gradlew assembleRelease        # Windows: gradlew.bat assembleRelease
```

L'APK queda a `app/build/outputs/apk/release/`. O obre la carpeta a
**Android Studio** i prem *Run*.

Si encara no tens l'Android SDK, instal·la
[Android Studio](https://developer.android.com/studio) o les eines de línia
d'ordres una vegada i apunta `ANDROID_HOME` (o `sdk.dir` a `local.properties`) cap a
ell. El Gradle baixa sol la versió de la plataforma que cal.

<details>
<summary><b>Signa les teves pròpies compilacions de llançament</b></summary>

Sense clau, les compilacions de llançament se signen amb la clau de depuració, cosa que serveix
per provar. Per signar amb la teva pròpia clau, crea `keystore.properties` a l'arrel
del projecte (el fitxer és ignorat pel git):

```properties
storeFile=app/release.jks
storePassword=la-teva-contrasenya-del-keystore
keyAlias=el-teu-àlies
keyPassword=la-teva-contrasenya-de-la-clau
```

O utilitza les variables d'entorn `SIGNING_STORE_FILE`, `SIGNING_STORE_PASSWORD`,
`SIGNING_KEY_ALIAS` i `SIGNING_KEY_PASSWORD`.

Atenció: l'Android només instal·la una actualització per sobre d'una app si totes dues són
signades amb la mateixa clau. Les compilacions signades per tu no actualitzen la versió
oficial, i viceversa.

</details>

<details>
<summary><b>Estructura del projecte</b></summary>

```
app/src/main/java/dev/vis/weather/
├── alerts/     motor d'alertes, notificacions, programació (WorkManager + alarmes exactes)
├── data/       client Open-Meteo, models, astronomia (planetes, meteors, eclipsis,
│               satèl·lits, apuntador del cel, planificador de fotos), preferències, memòria cau
├── ui/         pantalles en Jetpack Compose: principal, Umbral, Lume, alertes, configuració
│   ├── components/   gràfics, targetes, icones, brúixola, efectes de sensor, línies de configuració
│   ├── detail/       pantalles de detall del Sol, de la Lluna i dels índexs
│   └── theme/        color, tipografia
└── widget/     ginys en Jetpack Glance, actualització en segon pla, art dels ginys
```

Fet amb Kotlin, Jetpack Compose, Material 3 Expressive, Jetpack Glance i
WorkManager. L'única altra biblioteca és el
[material-color-utilities](https://github.com/jordond/MaterialKolor) per als esquemes
de color.

</details>

## Informa d'un error

Obre un [issue en aquest repositori](https://github.com/aetheria-by/aetheria/issues).
L'app és d'Aetheria; els errors s'informen aquí, no al repositori original.

## Crèdits

- Aquesta app es basa en **Expressive Weather**, de **visiuun** —
  [repositori original](https://github.com/visiuun/expressive-weather).
  El crèdit és només del creador original, exactament com ell va exigir a la seva llicència.
- Previsió i qualitat de l'aire per **[Open-Meteo.com](https://open-meteo.com)**, llicència
  [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), a partir de serveis
  meteorològics nacionals i del Copernicus CAMS.
- Noms de llocs i mapes © **[OpenStreetMap](https://www.openstreetmap.org/copyright)**
  col·laboradors, ODbL.
- Clima espacial: **[NOAA Space Weather Prediction Center](https://www.swpc.noaa.gov)**.
  Elements orbitals: **[CelesTrak](https://celestrak.org)**. Eclipsis: catàleg de
  Fred Espenak / NASA GSFC. Pluges de meteors: Organització Internacional de Meteors (IMO).
- Fonts: **Google Sans Flex** i **Space Grotesk** (SIL Open Font License),
  **OpenDyslexic** (SIL OFL).
- Disseny, moviment i color del **Material 3 Expressive** (Google).

## Llicència

El codi té dues parts, amb llicències diferents — vegeu el fitxer `NOTICE` a l'arrel:

- **Codi original** (Expressive Weather, de visiuun): **[CC BY-NC 4.0](LICENSE)** —
  lliure per utilitzar, canviar, bifurcar i compartir per a fins **no comercials**, sempre que
  es doni crèdit amb "Expressive Weather by visiuun" i un enllaç al repositori
  original, i es digui què s'ha canviat.
- **Codi nou d'Aetheria** (funcions d'astronomia i totes les modificacions):
  **domini públic**. Aetheria no exigeix cap crèdit per res.

> No hi ha amo, no hi ha llicència a demanar. El que es va fer, es va fer per ser utilitzat.

© 2026 Aetheria
