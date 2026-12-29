![Ondas gravitacionais](https://raw.githubusercontent.com/aetheria-by/aetheria-by/main/capa-ondas.png)

<h3 align="center"><strong>AETHERIA</strong></h3>

<p align="center"><strong>Aetheria</strong> és una aplicació d'astronomia per a Android, centrada en la nit: la part superior de la pantalla és el cel — observació, Lluna, Via Làctia, planetes, meteors, aurora, eclipsis i satèl·lits — amb les dades de suport per a observar. Sense comptes, sense anuncis, sense seguiment, sense Google Play Services.</p>

<p align="center"><a href="https://github.com/aetheria-by/aetheria/releases/latest"><img alt="Versão" src="https://img.shields.io/github/v/release/aetheria-by/aetheria?style=for-the-badge&label=versi%C3%B3&color=1a0000&labelColor=000000"></a> <a href="https://aetheria-by.github.io/aetheria-site/"><img alt="Site" src="https://img.shields.io/badge/web-aetheria-1a0000?style=for-the-badge&labelColor=000000"></a></p>

<p align="center"><strong>Versió actual: 13.8.200 — última actualització de l'any.</strong></p>

<p align="center"><a href="README.md"><img alt="🇧🇷 Português" src="https://img.shields.io/badge/%F0%9F%87%A7%F0%9F%87%B7_Portugu%C3%AAs-009739?style=for-the-badge"></a> <a href="README.it.md"><img alt="🇮🇹 Italiano" src="https://img.shields.io/badge/%F0%9F%87%AE%F0%9F%87%B9_Italiano-CE2B37?style=for-the-badge"></a> <a href="README.ru.md"><img alt="🇷🇺 Русский" src="https://img.shields.io/badge/%F0%9F%87%B7%F0%9F%87%BA_%D0%A0%D1%83%D1%81%D1%81%D0%BA%D0%B8%D0%B9-0039A6?style=for-the-badge"></a> <a href="README.sco.md"><img alt="🏴󠁧󠁢󠁳󠁣󠁴󠁿 Scots" src="https://img.shields.io/badge/Scots-0065BF?style=for-the-badge&logo=data%3Aimage%2Fsvg%2Bxml%3Bbase64%2CPHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCA2MCAzNiI%2BPHJlY3Qgd2lkdGg9IjYwIiBoZWlnaHQ9IjM2IiBmaWxsPSIjMDA2NUJGIi8%2BPHBhdGggZD0iTTAgMCBMNjAgMzYgTTYwIDAgTDAgMzYiIHN0cm9rZT0iI2ZmZiIgc3Ryb2tlLXdpZHRoPSI3Ii8%2BPC9zdmc%2B"></a> <a href="README.en.md"><img alt="🇬🇧 English" src="https://img.shields.io/badge/%F0%9F%87%AC%F0%9F%87%A7_English-012169?style=for-the-badge"></a> <a href="README.ca.md"><img alt="🇪🇸 Català" src="https://img.shields.io/badge/%F0%9F%87%AA%F0%9F%87%B8_Catal%C3%A0-C60B1E?style=for-the-badge"></a></p>

---
<h4><strong>01 — L'aplicació</strong></h4>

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
aurora i activitat solar, eclipsis, satèl·lits, cometes brillants, catàleg Messier, cerca
d'objectes, simulador de camp de visió, diari d'observació i les targetes de suport a
l'observació (nuvolositat, visibilitat, qualitat de l'aire, índex UV, sensació
tèrmica, confort tèrmic, seeing i núvols de la nit).

<h4><strong>02 — Funcionalitats</strong></h4>

El codi de cada funcionalitat d'astronomia, en un zip propi, és a
[Funcionalitats d'Aetheria — codis](https://github.com/aetheria-by/aetheria-by/blob/main/FUNCOES.md).

- **Mapa complet del cel i Mode Òrbita** — carta celeste dibuixada i en directe, només línies fines que uneixen les estrelles i rètols, sense figures ni foto de fons; estrelles, constel·lacions, objectes de Messier, planetes, Lluna i nucli de la Via Làctia, amb −1 h / ara / +1 h; Lluna i Sol més grans; i el Mode Òrbita automàtic: en fer zoom en un planeta, el mapa passa a ser un mapa d'òrbita, amb l'òrbita completa i totes les llunes del planeta a distàncies properes a les reals (Júpiter 115, Saturn 274, Urà 29, Neptú 16); l'òrbita del Sol mostra els planetes, i des del mapa solar es pot entrar a l'òrbita d'un planeta i tornar
- **Apuntador del cel** — guiat: el millor objectiu visible ara lidera, amb la instrucció directa («Apunta el mòbil cap a NNO 329°, 88° per sobre de l'horitzó») i una fletxa en directe que indica cap on girar i quant pujar o baixar; a sota queda la llista del que hi ha en la direcció cap on apunta el mòbil (planetes, Lluna, nucli de la Via Làctia, objectes de Messier i constel·lacions), amb direcció, altura, millor hora per a una foto, equip necessari i consells de foto; també funciona amb la càmera: l'objectiu apareix sobre la imatge real del cel. Per als objectius difícils, el mode "para i respira" fa una pausa de 15 a 20 segons en pantalla gairebé negra, només amb el nom i l'altura
- **Cerca d'objectes** — cercar qualsevol estrella, planeta, objecte de Messier o constel·lació i anar-hi directament, a l'apuntador guiat o al mapa del cel; botó amb lupa al costat de la barra de navegació, que obre la mateixa cerca del mapa del cel
- **Planetes visibles** — de Mercuri a Saturn, per elements keplerians, amb altura, direcció, magnitud, sortida i posta
- **Calendari d'esdeveniments astronòmics** — eclipsis, pluges de meteors, oposicions i conjuncions de planetes, elongacions de Mercuri i Venus i passos de la ISS en un sol lloc, amb recordatoris
- **Catàleg Messier complet** — els 110 objectes amb cerca i filtre per tipus (nebulosa, cúmul, galàxia), magnitud, mida, constel·lació i millor època; les galàxies mostren el tipus: espiral, espiral barrada, el·líptica, lenticular, irregular; tocar un objecte porta a l'apuntador guiat d'ell
- **248 fotos reals** — tots els objectes que tenen una foto real verificable tenen una foto real a la fitxa
- **Pluges de meteors** — 17 pluges (IMO 2026), pic, ZHR, radiant, cos parental i la Lluna la nit del pic
- **Eclipsis** — 24 esdeveniments 2026–2030, amb visibilitat al Brasil
- **Cometes brillants** — els cometes febles també apareixen a la cerca, marcats com només de telescopi, amb magnitud; quan hi ha un cometa visible, on és, magnitud i millor hora
- **Finestra de la Via Làctia** — quan el nucli galàctic és per sobre de l'horitzó durant la nit astronòmica
- **Nit astronòmica** — primera i darrera llum calculades per l'elevació del Sol (−18°), no per horaris fixos
- **ISS en directe al mapa** — posició de l'estació en temps real al mapa, amb la trajectòria, la línia dia/nit i els pròxims passos
- **Passos de satèl·lits** — ISS, Tiangong i Hubble, amb hora, direcció i elevació
- **Aurora i activitat solar** — índex Kp en temps real i per als pròxims 3 dies
- **Diari d'observació** — registrar el que s'ha vist, amb data, lloc i notes, guardat només a l'aparell, sense compte ni núvol; amb registre "gairebé" (gairebé, però es va ennuvolar; va aparèixer 3 minuts i va desaparèixer; només amb el canto de l'ull) i exportació i importació del diari en un fitxer local, amb textos, àudios i fotos
- **Llista de la nit** — amb els objectius triats abans de sortir i marcats a mesura que es troben
- **Memòria del cel local** — l'historial de seeing, Via Làctia i rosada d'aquell lloc, només a l'aparell, sense compte ni núvol
- **Simulador de camp de visió** — distància focal i obertura del telescopi i sensor de la càmera, per veure l'enquadrament de cada objectiu i planificar la foto; amb una explicació curta i un exemple d'ús
- **Planificador de fotos** — millor nit i hora en els pròxims 30 dies per a la Via Làctia, la Lluna o un planeta
- **Seeing** — estabilitat de l'aire per a astrofotografia aquesta nit, a partir de nuvolositat, vent i humitat
- **Sortida i posta de la Lluna** — hores de la sortida i de la posta de la Lluna i el percentatge il·luminat, junt amb el calendari lunar
- **Hora daurada i hora blava** — per l'elevació del Sol
- **Núvols hora a hora de la nit** — gràfic de la nuvolositat al llarg de la nit astronòmica, per planificar la sortida
- **Finestra de foscor total de la nit** — amb compte enrere
- **El que no veuré** — diu honestament el que no es podrà veure avui i el motiu
- **Temporitzador d'adaptació de l'ull** — de 20 a 30 minuts en pantalla vermella
- **Mode apagada de llum** — vermell extrem, sense llum blanca ni blava, sense notificacions no astronòmiques, brillantor al mínim
- **Mode nocturn vermell** — preserva la visió nocturna
- **Modes de targeta** — a Aparença, l'Aspecte de la targeta pot ser Translúcid, Desenfocament o Opac; l'efecte val per a tota la interfície
- **Calendari invertit** — mostra les pitjors nits del mes
- **Alerta de rosada** — avisa quan la rosada pot entelar la lent
- **Millores de rendiment i usabilitat**

**Total: 33 funcionalitats.**

<h4><strong>03 — Ginys</strong></h4>

Set ginys astronòmics a la pantalla inicial: observació d'estrelles, Lluna, Via Làctia,
arc del Sol, planetes, ISS i satèl·lits, i Umbral & Lume (Sol/Lluna). Un toc en un giny
obre la secció corresponent a l'app.

<h4><strong>04 — Alertes i notificacions</strong></h4>

Tot opcional, a **Configuració → Alertes i notificacions**. Cada alerta té la seva
pantalla, amb configuració, explicació del funcionament i botó de prova.

- **ISS** — Avisa quan un pas visible de la ISS, de Tiangong o de Hubble comença dins la pròxima hora
- **Pluja de meteors** — Avisa el dia del pic d'una pluja de meteors
- **Eclipsi** — Avisa la vigília i el dia d'un eclipsi visible des del Brasil
- **Aurora** — Vigila quan el Kp arriba al llindar de la teva latitud
- **Via Làctia** — Avisa quan hi ha finestra de la Via Làctia aquesta nit
- **Observació d'estrelles** — Avisa quan la nit arriba a la puntuació d'observació que has triat
- **Rosada** — Avisa quan la rosada pot entelar la lent (com a màxim 1 vegada per nit)

<h4><strong>05 — Aparença</strong></h4>

Una interfície pròpia, dibuixada per a la nit i per al negre absolut: tema Sistema / Clar / Fosc, Negre OLED, colors del fons
(Material You), cantonades arrodonides i targetes en els modes Translúcid, Desenfocament i Opac.
Tres tipus de lletra: **Per defecte** (Google Sans Flex), **Espacial** (Space Grotesk) i **Dislèxia** (OpenDyslexic, amb més espai entre lletres i línies). A Aparença, l'**Aspecte de la targeta** pot ser Translúcid, Desenfocament o Opac.

<h4><strong>06 — Privacitat</strong></h4>

- **Sense comptes, sense anuncis, sense analítica, sense seguiment.**
- La ubicació només serveix per calcular el cel i obtenir el nom del lloc.
- **Sense Google Play Services**: la ubicació utilitza el `LocationManager` d'Android, i l'app funciona en ROMs sense Google (GrapheneOS, LineageOS, CalyxOS, /e/OS).
- L'aplicació només es connecta a:
  - [Open-Meteo](https://open-meteo.com) — dades, qualitat de l'aire i cerca de llocs (CC BY 4.0)
  - [OpenStreetMap Nominatim](https://nominatim.openstreetmap.org) — nom del lloc
  - [NOAA SWPC](https://services.swpc.noaa.gov) — índex Kp (domini públic, govern dels EUA)
  - [NOAA National Hurricane Center](https://www.nhc.noaa.gov) — huracans al mapa (domini públic, govern dels EUA)
  - [CelesTrak](https://celestrak.org) — elements orbitals (TLE) de satèl·lits
  - [RainViewer](https://www.rainviewer.com) — radar al mapa
  - [CARTO](https://carto.com) — rajoles del mapa (dades © OpenStreetMap, ODbL)
  - [GitHub](https://github.com/aetheria-by/aetheria/releases) — comprovació d'actualitzacions (es pot desactivar)

<h4><strong>07 — Instal·lació</strong></h4>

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

<h4><strong>08 — Compilació</strong></h4>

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
app/src/main/java/dev/aetheria/
├── alerts/     motor d'avisos, notificacions, programació (WorkManager + alarmes exactes)
├── data/       client Open-Meteo, models, astronomia (planetes, meteors, eclipsis,
│               satèl·lits, apuntador del cel, planificador de fotos), preferències, memòria cau
├── ui/         pantalles en Jetpack Compose: principal, Umbral, Lume, avisos, configuració
│   ├── components/   gràfics, targetes, icones, brúixola, efectes del sensor, files de configuració
│   ├── detail/       pantalles de detall del Sol, de la Lluna i dels índexs
│   └── theme/        color, tipografia
└── widget/     ginys en Jetpack Glance, actualització en segon pla, art dels ginys
```

Fet amb Kotlin, Jetpack Compose, own interface, Jetpack Glance i
WorkManager. Les altres biblioteques són
[material-color-utilities](https://github.com/jordond/MaterialKolor) per als esquemes
de color i [Kyant0/backdrop](https://github.com/Kyant0/backdrop) per al
desenfocament del fons.

</details>

<h4><strong>09 — Informa d'un error</strong></h4>

Obre un [issue en aquest repositori](https://github.com/aetheria-by/aetheria/issues).

<h4><strong>10 — Crèdits</strong></h4>

- Dades i qualitat de l'aire per **[Open-Meteo.com](https://open-meteo.com)**, llicència
  [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), amb Copernicus CAMS.
- Noms de llocs i mapes © **[OpenStreetMap](https://www.openstreetmap.org/copyright)**
  col·laboradors, ODbL.
- Radar: **[RainViewer](https://www.rainviewer.com)** — el crèdit apareix
  on apareix el radar.
- Foto de M87* de la **[Event Horizon Telescope Collaboration](https://eventhorizontelescope.org)**.
  La resta de fotos es crediten una a una dins de l'aplicació.
- Tipografies: **Google Sans Flex** i **Space Grotesk** (SIL Open Font License),
  **OpenDyslexic** (SIL OFL).
- Desenfocament del fons: **[backdrop](https://github.com/Kyant0/backdrop)** de Kyant0
  (Apache-2.0).

<h4><strong>11 — Llicència</strong></h4>

El codi d'Aetheria és cent per cent dels autors d'Aetheria, reescrit des de zero. El
text complet de la llicència és al fitxer `LICENSE` a l'arrel.

Es pot prendre, llegir, copiar, estudiar, ensenyar, modificar i tornar a publicar
aquest codi, per a ús professional, científic, acadèmic o per mera curiositat —
**excepte amb finalitats comercials**. És prohibida la comercialització d'aquest
codi, en tot o en part. Una versió modificada ha de dir clarament que ha estat
modificada i no pot fer servir el nom Aetheria per suggerir que és l'original o
que els autors l'avalen. En general, no s'exigeix crèdit a Aetheria; el crèdit
només s'exigeix quan qui fa servir el codi és una empresa, per a ús no comercial
(gratuït).

© 2026 Aetheria
