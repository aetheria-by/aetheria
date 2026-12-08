**Idiomes:**

| 🇧🇷<br>**[Português](README.md)** | 🇮🇹<br>**[Italiano](README.it.md)** | 🇷🇺<br>**[Русский](README.ru.md)** | 🇬🇧<br>**[English](README.en.md)** | 🇪🇸<br>**[Català](README.ca.md)** |
|:---:|:---:|:---:|:---:|:---:|

# Aetheria

> **Aetheria** és una aplicació d'astronomia per a Android, centrada en la nit: la
> part superior de la pantalla és el cel — observació, Lluna, Via Làctia,
> planetes, meteors, aurora, eclipsis i satèl·lits — i el clima només hi és com a suport per a observar. Sense comptes, sense anuncis, sense seguiment, sense Google Play Services.

Versió actual: **13.8.113** · Paquet `dev.aetheria` · Android 7.0+

**Baixa:** [llista de versions](https://github.com/aetheria-by/aetheria/releases) — tria la versió i baixa l'APK.

## L'aplicació

La pantalla inicial reuneix l'essencial dels dos costats del cel, en 6 seccions:

**Umbral (la nit)**
- **Via Làctia aquesta nit** — la finestra d'aquesta nit, o "sense finestra de la Via Làctia aquesta nit" amb la pròxima data i hores
- **Observació d'estrelles avui** — puntuació de 0 a 100% amb l'escala Dolenta / Raonable / Bona / Excel·lent, núvols, clar de lluna i millor hora
- **Pròximes 30 nits** — calendari lunar

**Lume (el dia)**
- **Arc del Sol** — primera llum, sortida, posta i darrera llum, amb la durada del dia
- **Sol avui** — direcció de la posta de sol, migdia solar, elevació, hora daurada i hora blava
- **Llum del dia** — variació respecte a ahir, gràfic anual, dia més llarg i més curt, solstici

Les pestanyes **Umbral** i **Lume** (barra inferior) reuneixen la resta: mapa complet del cel,
calendari d'esdeveniments astronòmics, apuntador del cel, planetes visibles, pluges de meteors,
aurora i clima espacial, eclipsis, satèl·lits, cometes brillants, catàleg Messier, cerca
d'objectes, simulador de camp de visió, diari d'observació i les targetes de suport a
l'observació (nuvolositat, precipitació, visibilitat, qualitat de l'aire, índex UV, sensació
tèrmica, confort tèrmic, seeing i núvols de la nit).

## Novetats de la 13.8.1

- **Memòria del cel local** — l'historial de seeing, Via Làctia i rosada d'aquell lloc, només a l'aparell, sense compte ni núvol
- **Mode apagada de llum** — vermell extrem, sense llum blanca ni blava, sense notificacions no astronòmiques, brillantor al mínim
- **El que no veuré** — diu honestament el que no es podrà veure avui i el motiu
- **Registre de "gairebé" al diari** — gairebé, però es va ennuvolar; va aparèixer 3 minuts i va desaparèixer; només amb el canto de l'ull
- **Apuntador amb para i respira** — de 15 a 20 segons de pantalla gairebé negra, només amb el nom i l'altura
- **Calendari invertit** — mostra les pitjors nits del mes
- **Exportar el diari a un fitxer local** — amb textos, àudios i fotos, i importar-lo de nou, sense núvol ni compte
- **Finestra de foscor total de la nit** — amb compte enrere
- **Llista de la nit** — amb els objectius triats abans de sortir i marcats a mesura que es troben
- **Temporitzador d'adaptació de l'ull** — de 20 a 30 minuts en pantalla vermella
- **Mode Òrbita** — en entrar a l'òrbita d'un planeta, el mapa del cel passa a ser un mapa d'òrbita, amb les llunes un 50% més petites i a distàncies properes a les reals

## Què ha canviat des de la 13.8.1

- **Mode Òrbita automàtic** — en fer zoom en un planeta, el mapa passa a ser un mapa d'òrbita, amb l'òrbita completa i totes les llunes del planeta a distàncies properes a les reals (Júpiter 115, Saturn 274, Urà 29, Neptú 16); l'òrbita del Sol mostra els planetes, i des del mapa solar es pot entrar a l'òrbita d'un planeta i tornar
- **248 fotos reals** — tots els objectes que tenen una foto real verificable tenen una foto real a la fitxa
- **Mode Translúcid** — a Aparença, l'Aspecte de la targeta pot ser Ple o Translúcid (actiu per defecte); l'efecte val per a tota la interfície
- **Cerca al costat de la píndola** — botó amb lupa al costat de la barra de navegació, que obre la mateixa cerca del mapa del cel
- **Millores de rendiment i usabilitat**

El codi de cada funcionalitat d'astronomia, en un zip propi, és a
[Funcionalitats d'Aetheria — codis](https://github.com/aetheria-by/aetheria-by/blob/main/FUNCOES.md).

## Funcions d'astronomia

- **Nit astronòmica** — primera i darrera llum calculades per l'elevació del Sol (−18°), no per horaris fixos
- **Hora daurada i hora blava** — per l'elevació del Sol
- **Finestra de la Via Làctia** — quan el nucli galàctic és per sobre de l'horitzó durant la nit astronòmica
- **Planetes visibles** — de Mercuri a Saturn, per elements keplerians (JPL), amb altura, direcció, magnitud, sortida i posta
- **Pluges de meteors** — 17 pluges (IMO 2026), pic, ZHR, radiant, cos parental i la Lluna la nit del pic
- **Aurora i clima espacial** — índex Kp en temps real i previsió de 3 dies (NOAA SWPC)
- **Eclipsis** — 24 esdeveniments 2026–2030 (Espenak/NASA), amb visibilitat al Brasil
- **Apuntador del cel** — guiat: el millor objectiu visible ara lidera, amb la instrucció directa («Apunta el mòbil cap a NNO 329°, 88° per sobre de l'horitzó») i una fletxa en directe que indica cap on girar i quant pujar o baixar; a sota queda la llista del que hi ha en la direcció cap on apunta el mòbil (planetes, Lluna, nucli de la Via Làctia, objectes de Messier i constel·lacions), amb direcció, altura, millor hora per a una foto, equip necessari i consells de foto; també funciona amb la càmera: l'objectiu apareix sobre la imatge real del cel. Per als objectius difícils, el mode "para i respira" fa una pausa de 15 a 20 segons en pantalla gairebé negra, només amb el nom i l'altura
- **Mapa complet del cel** — carta celeste dibuixada i en directe, només línies fines que uneixen les estrelles i rètols, sense figures ni foto de fons; estrelles, constel·lacions, objectes de Messier, planetes, Lluna i nucli de la Via Làctia, amb −1 h / ara / +1 h; Lluna i Sol més grans; i el Mode Òrbita: en entrar a l'òrbita d'un planeta, la carta passa a ser un mapa d'òrbita, amb les llunes a distàncies properes a les reals
- **Calendari d'esdeveniments astronòmics** — eclipsis, pluges de meteors, oposicions i conjuncions de planetes, elongacions de Mercuri i Venus i passos de la ISS en un sol lloc, amb recordatoris
- **Cometes brillants** — els cometes febles també apareixen a la cerca, marcats com només de telescopi, amb magnitud; quan hi ha un cometa visible, on és, magnitud i millor hora (elements orbitals del JPL Small-Body Database)
- **Catàleg Messier complet** — els 110 objectes amb cerca i filtre per tipus (nebulosa, cúmul, galàxia), magnitud, mida, constel·lació i millor època; les galàxies mostren el tipus: espiral, espiral barrada, el·líptica, lenticular, irregular; tocar un objecte porta a l'apuntador guiat d'ell
- **Cerca d'objectes** — cercar qualsevol estrella, planeta, objecte de Messier o constel·lació i anar-hi directament, a l'apuntador guiat o al mapa del cel
- **Simulador de camp de visió** — distància focal i obertura del telescopi i sensor de la càmera, per veure l'enquadrament de cada objectiu i planificar la foto; amb una explicació curta i un exemple d'ús
- **ISS en directe al mapa** — posició de l'estació en temps real al mapa, amb la trajectòria, la línia dia/nit i els pròxims passos
- **Núvols hora a hora de la nit** — gràfic de la nuvolositat al llarg de la nit astronòmica, per planificar la sortida
- **Sortida i posta de la Lluna** — hores de la sortida i de la posta de la Lluna i el percentatge il·luminat, junt amb el calendari lunar
- **Diari d'observació** — registrar el que s'ha vist, amb data, lloc i notes, guardat només a l'aparell, sense compte ni núvol; amb registre "gairebé" (gairebé, però es va ennuvolar) i exportació i importació del diari en un fitxer local
- **Previsió del seeing** — estabilitat de l'aire per a astrofotografia aquesta nit, a partir de nuvolositat, vent i humitat
- **Passos de satèl·lits** — ISS, Tiangong i Hubble, amb hora, direcció i elevació (TLE de CelesTrak)
- **Planificador de fotos** — millor nit i hora en els pròxims 30 dies per a la Via Làctia, la Lluna o un planeta
- **Alerta de rosada** — avisa quan la rosada pot entelar la lent
- **Mode nocturn vermell** — preserva la visió nocturna

## Ginys

Set ginys astronòmics a la pantalla inicial: observació d'estrelles, Lluna, Via Làctia,
arc del Sol, planetes, ISS i satèl·lits, i Umbral & Lume (Sol/Lluna). Un toc en un giny
obre la secció corresponent a l'app.

## Alertes i notificacions

Tot opcional, a **Configuració → Alertes i notificacions**. Cada alerta té la seva
pantalla, amb configuració, explicació del funcionament i botó de prova.

| Alerta | Què fa |
|---|---|
| **ISS** | Avisa quan un pas visible de la ISS, de Tiangong o de Hubble comença dins la pròxima hora |
| **Pluja de meteors** | Avisa el dia del pic d'una pluja de meteors |
| **Eclipsi** | Avisa la vigília i el dia d'un eclipsi visible des del Brasil |
| **Aurora** | Vigila quan el Kp arriba al llindar de la teva latitud |
| **Via Làctia** | Avisa quan hi ha finestra de la Via Làctia aquesta nit |
| **Observació d'estrelles** | Avisa quan la nit arriba a la puntuació d'observació que has triat |
| **Rosada** | Avisa quan la rosada pot entelar la lent (com a màxim 1 vegada per nit) |

## Aparença

Aparença moderna i professional, amb els components del
Material 3 Expressive: tema Sistema / Clar / Fosc, Negre OLED, colors del fons
(Material You) o personalitzats, cantonades arrodonides, targetes plenes.
Tres tipus de lletra: **Per defecte** (Google Sans Flex), **Espacial** (Space Grotesk) i **Dislèxia** (OpenDyslexic, amb més espai entre lletres i línies). A Aparença, l'**Aspecte de la targeta** pot ser Ple o Translúcid.

## Privacitat

- **Sense comptes, sense anuncis, sense analítica, sense seguiment.**
- La ubicació només serveix per calcular el cel i obtenir el nom del lloc.
- **Sense Google Play Services**: la ubicació utilitza el `LocationManager` d'Android, i l'app funciona en ROMs sense Google (GrapheneOS, LineageOS, CalyxOS, /e/OS).
- L'aplicació només es connecta a:
  - [Open-Meteo](https://open-meteo.com) — previsió, qualitat de l'aire i cerca de llocs (CC BY 4.0)
  - [OpenStreetMap Nominatim](https://nominatim.openstreetmap.org) — nom del lloc
  - [NOAA SWPC](https://services.swpc.noaa.gov) — índex Kp (domini públic, govern dels EUA)
  - [CelesTrak](https://celestrak.org) — elements orbitals (TLE) de satèl·lits
  - [GitHub](https://github.com/aetheria-by/aetheria/releases) — comprovació d'actualitzacions (es pot desactivar)

## Instal·lació

1. Obre la **[llista de versions](https://github.com/aetheria-by/aetheria/releases)** al mòbil, tria la versió i baixa el fitxer `app-release.apk`.
2. Obre el fitxer baixat. Si l'Android et pregunta, permet que el navegador o el gestor de fitxers **instal·li aplicacions desconegudes**.
3. Toca **Instal·la**.

### Actualitzacions

L'app comprova les **Releases** d'aquest repositori en obrir-la (com a màxim cada 6 hores)
i ofereix les noves versions en una finestra. Toca **Actualitza** i l'Android demana
confirmar la instal·lació. Es pot desactivar la comprovació o fer-la manualment a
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

L'APK queda a `app/build/outputs/apk/release/`. O obre la carpeta a **Android Studio** i prem *Run*.

Si encara no tens l'Android SDK, instal·la
[Android Studio](https://developer.android.com/studio) o les eines de línia
d'ordres una vegada i apunta `ANDROID_HOME` (o `sdk.dir` a `local.properties`) cap a
ell. Gradle baixa pel seu compte la versió de la plataforma necessària.

<details>
<summary><b>Signar les teves pròpies compilacions de llançament</b></summary>

Sense clau, les compilacions de llançament se signen amb la clau de depuració, cosa que serveix per provar. Per signar amb la teva pròpia clau, crea `keystore.properties` a l'arrel del projecte (el fitxer és ignorat pel git):

```properties
storeFile=app/release.jks
storePassword=la-teva-contrasenya-del-magatzem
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
├── alerts/     motor d'avisos, notificacions, programació (WorkManager + alarmes exactes)
├── data/       client Open-Meteo, models, astronomia (planetes, meteors, eclipsis,
│               satèl·lits, apuntador del cel, planificador de fotos), preferències, memòria cau
├── ui/         pantalles en Jetpack Compose: principal, Umbral, Lume, avisos, configuració
│   ├── components/   gràfics, targetes, icones, brúixola, efectes del sensor, files de configuració
│   ├── detail/       pantalles de detall del Sol, de la Lluna i dels índexs
│   └── theme/        color, tipografia
└── widget/     ginys en Jetpack Glance, actualització en segon pla, art dels ginys
```

Fet amb Kotlin, Jetpack Compose, Material 3 Expressive, Jetpack Glance i
WorkManager. L'única altra biblioteca és
[material-color-utilities](https://github.com/jordond/MaterialKolor) per als esquemes
de color.

</details>

## Informa d'un error

Obre un [issue en aquest repositori](https://github.com/aetheria-by/aetheria/issues).
Els errors s'informen aquí, no al repositori original.

## Crèdits

- Aquesta app es basa en **Expressive Weather by visiuun** —
  [repositori original](https://github.com/visiuun/expressive-weather) — i ha estat
  modificada per Aetheria.
- Previsió i qualitat de l'aire per **[Open-Meteo.com](https://open-meteo.com)**, llicència
  [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), a partir de serveis
  meteorològics nacionals i del Copernicus CAMS.
- Noms de llocs i mapes © **[OpenStreetMap](https://www.openstreetmap.org/copyright)**
  col·laboradors, ODbL.
- Clima espacial: **[NOAA Space Weather Prediction Center](https://www.swpc.noaa.gov)**.
  Elements orbitals: **[CelesTrak](https://celestrak.org)**. Eclipsis: catàleg de
  Fred Espenak / NASA GSFC. Pluges de meteors: Organització Internacional de Meteors (IMO).
  Cometes: elements orbitals del **[JPL Small-Body Database](https://ssd.jpl.nasa.gov/sbdb.cgi)**.
  Catàleg Messier: **[SEDS](https://messier.obspm.fr)**.
- Fonts: **Google Sans Flex** i **Space Grotesk** (SIL Open Font License),
  **OpenDyslexic** (SIL OFL).
- Mapa del cel: fotos reals de nebuloses i galàxies dels
  **[DESI Legacy Imaging Surveys](https://www.legacysurvey.org)**; foto de M87* de la
  **[Event Horizon Telescope Collaboration](https://eventhorizontelescope.org)**; textura
  del Sol de la **[NASA Solar Dynamics Observatory (SDO)](https://sdo.gsfc.nasa.gov)**;
  planetes confirmats del **[NASA Exoplanet Archive](https://exoplanetarchive.ipac.caltech.edu)**.
- Disseny, moviment i color del **Material 3 Expressive** (Google).

## Llicència

El codi té dues parts, amb llicències diferents — vegeu el fitxer `NOTICE` a l'arrel:

- **Codi nou d'Aetheria** (funcions d'astronomia i totes les modificacions):
  lliure per utilitzar, modificar i compartir per a fins **no comercials**. Aetheria no exigeix cap crèdit per res.
- **Codi original**: **[CC BY-NC 4.0](LICENSE)** —
  lliure per utilitzar, modificar i compartir per a fins **no comercials**, sempre que
  es digui què s'ha canviat. El crèdit a l'autor original és a Crèdits, a dalt.

> No hi ha amo, no hi ha llicència a demanar. El que es va fer, es va fer per ser utilitzat.

© 2026 Aetheria
