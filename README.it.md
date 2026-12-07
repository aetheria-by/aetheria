**Lingue:**

| 🇧🇷<br>**[Português](README.md)** | 🇮🇹<br>**[Italiano](README.it.md)** | 🇷🇺<br>**[Русский](README.ru.md)** | 🇬🇧<br>**[English](README.en.md)** | 🇪🇸<br>**[Català](README.ca.md)** |
|:---:|:---:|:---:|:---:|:---:|

# Aetheria

> **Aetheria** è un'app di astronomia per Android, ricostruita a partire da
> [Expressive Weather](https://github.com/visiuun/expressive-weather), di
> [visiuun](https://github.com/visiuun). La parte superiore dello schermo è il cielo notturno — punteggio di
> osservazione, Luna, ora migliore, finestra della Via Lattea, pianeti, piogge di meteore,
> aurora, eclissi e passaggi di satelliti — e il meteo resta solo come supporto per
> osservare il cielo. Senza account, senza pubblicità, senza tracciamento, senza Google Play Services.
> L'icona è il logo di Aetheria (cerchio sottile bianco e mezzaluna bianca su nero).

Versione attuale: **13.8** · Pacchetto `dev.aetheria` · Android 7.0+

## L'app

La schermata iniziale ha solo il più utile dei due lati del cielo, in 6 sezioni:

**Umbral (la notte)**
- **Via Lattea stanotte** — finestra di stanotte, oppure "nessuna finestra stanotte" con la prossima data e le ore
- **Osservazione delle stelle oggi** — punteggio da 0 a 100% con la scala Scarsa / Discreta / Buona / Eccellente, nuvole, luce della Luna e ora migliore
- **Prossime 30 notti** — calendario lunare

**Lume (il giorno)**
- **Arco del Sole** — prima luce, alba, tramonto e ultima luce, con la durata del giorno
- **Sole oggi** — direzione del tramonto, mezzogiorno solare, elevazione, ora dorata e ora blu
- **Luce del giorno** — variazione rispetto a ieri, grafico annuale, giorno più lungo e più corto, solstizio

Le schede **Umbral** e **Lume** (barra inferiore) portano il resto: puntatore del cielo,
pianeti visibili, piogge di meteore, aurora e meteo spaziale, eclissi, satelliti,
pianificatore di foto e le schede di supporto all'osservazione (nuvolosità, precipitazioni,
visibilità, qualità dell'aria, indice UV, temperatura percepita, comfort termico).

## Funzioni di astronomia

- **Notte astronomica vera** — prima e ultima luce calcolate dall'elevazione del Sole (−18°), non da orari fissi
- **Ora dorata e ora blu** — dall'elevazione del Sole
- **Finestra della Via Lattea** — quando il nucleo galattico è sopra l'orizzonte durante la notte astronomica
- **Pianeti visibili** — da Mercurio a Saturno, per elementi kepleriani (JPL), con altezza, direzione, magnitudine, alba e tramonto
- **Piogge di meteore** — 17 piogge (IMO 2026), picco, ZHR, radiante, corpo genitore e la Luna nella notte del picco
- **Aurora e meteo spaziale** — indice Kp in tempo reale e previsione di 3 giorni (NOAA SWPC)
- **Eclissi** — 24 eventi 2026–2030 (Espenak/NASA), con visibilità in Brasile
- **Puntatore del cielo** — punta il telefono verso il cielo e vedi che cosa c'è in quella direzione (pianeti, Luna, nucleo della Via Lattea), con direzione, altezza e ora migliore per la foto
- **Passaggi di satelliti** — ISS, Tiangong e Hubble, con ora, direzione ed elevazione (TLE di CelesTrak)
- **Pianificatore di foto** — notte e ora migliori nei prossimi 30 giorni per Via Lattea, Luna o pianeta
- **Avviso di rugiada** — avvisa quando la rugiada può appannare l'obiettivo
- **Modalità notturna rossa** — preserva la visione notturna

## Widgets

Sette widget astronomici nella schermata iniziale: osservazione delle stelle, Luna, Via Lattea,
arco del Sole, pianeti, ISS e satelliti, e Umbral & Lume (Sole/Luna). Tocca un widget
per aprire la sezione corrispondente nell'app.

## Avvisi e notifiche

Tutto facoltativo, in **Impostazioni → Avvisi e notifiche**. Ogni avviso ha la sua
schermata con impostazioni, spiegazione di come funziona e pulsante di prova.

| Avviso | Che cosa fa |
|---|---|
| **ISS** | Avvisa quando inizia un passaggio visibile di ISS, Tiangong o Hubble nella prossima ora |
| **Pioggia di meteore** | Avvisa nel giorno del picco di una pioggia di meteore |
| **Eclissi** | Avvisa il giorno prima e il giorno di un'eclissi visibile dal Brasile |
| **Aurora** | Sorveglianza quando il Kp raggiunge la soglia della tua latitudine |
| **Via Lattea** | Avvisa quando c'è una finestra della Via Lattea stanotte |
| **Osservazione delle stelle** | Avvisa quando la notte raggiunge il punteggio di osservazione che hai scelto |
| **Rugiada** | Avvisa quando la rugiada può appannare l'obiettivo (al massimo 1 volta per notte) |

## Aspetto

Il design è quello del creatore originale, moderno e professionale, con i componenti di
Material 3 Expressive: tema Sistema / Chiaro / Scuro, Nero OLED, colori dallo sfondo
(Material You) o personalizzati, angoli arrotondati, schede piene.
Carattere predefinito Google Sans Flex; **Space Grotesk** come opzione secondaria; opzione di
lettura per la dislessia (OpenDyslexic) con maggiore spaziatura tra lettere e righe.

## Privacy

- **Senza account, senza pubblicità, senza analisi, senza tracciamento.**
- La posizione serve solo a calcolare il cielo e a cercare il nome del luogo.
- **Senza Google Play Services**: la posizione usa il `LocationManager` di Android, e l'app funziona su ROM senza Google (GrapheneOS, LineageOS, CalyxOS, /e/OS).
- I dati di rete vanno solo a:
  - [Open-Meteo](https://open-meteo.com) — previsioni, qualità dell'aria e ricerca di luoghi (CC BY 4.0)
  - [OpenStreetMap Nominatim](https://nominatim.openstreetmap.org) — nome del luogo
  - [NOAA SWPC](https://services.swpc.noaa.gov) — indice Kp (dominio pubblico, governo degli USA)
  - [CelesTrak](https://celestrak.org) — elementi orbitali (TLE) dei satelliti
  - [GitHub](https://github.com/aetheria-by/aetheria/releases) — verifica degli aggiornamenti (può essere disattivata)

## Installare

1. Apri l'**[ultima release](https://github.com/aetheria-by/aetheria/releases/latest)** sul telefono e scarica il file `aetheria-13.8.apk`.
2. Apri il file scaricato. Se Android chiede, consenti al browser o al gestore di file di **installare app sconosciute**.
3. Tocca **Installa**.

### Aggiornamenti

L'app controlla le **Release** di questo repository all'apertura (al massimo ogni 6 ore)
e offre le nuove versioni in una finestra. Tocca **Aggiorna** e Android chiede di
confermare l'installazione. Si può disattivare o controllare manualmente in
*Impostazioni → Aggiornamenti*. Il controllo è una singola richiesta anonima all'API pubblica
di GitHub. L'installazione sopra quella esistente funziona solo se il nuovo APK ha la stessa firma
di quello installato.

## Compilare

Serve un **JDK 17 o più recente**. Il resto (Gradle, Android Gradle Plugin,
librerie e la piattaforma dell'Android SDK) viene scaricato automaticamente alla prima build.

```bash
git clone https://github.com/aetheria-by/aetheria.git
cd aetheria
./gradlew assembleRelease        # Windows: gradlew.bat assembleRelease
```

L'APK si trova in `app/build/outputs/apk/release/`. Oppure apri la cartella in
**Android Studio** e premi *Run*.

Se non hai ancora l'Android SDK, installa
[Android Studio](https://developer.android.com/studio) o gli strumenti da riga
di comando una volta e punta `ANDROID_HOME` (o `sdk.dir` in `local.properties`) a
esso. Gradle scarica da solo la versione della piattaforma di cui ha bisogno.

<details>
<summary><b>Firmare le proprie build di release</b></summary>

Senza chiave, le build di release sono firmate con la chiave di debug, il che va bene
per i test. Per firmare con la propria chiave, crea `keystore.properties` nella radice
del progetto (il file è ignorato da git):

```properties
storeFile=app/release.jks
storePassword=sua-senha-do-keystore
keyAlias=seu-alias
keyPassword=sua-senha-da-chave
```

Oppure usa le variabili d'ambiente `SIGNING_STORE_FILE`, `SIGNING_STORE_PASSWORD`,
`SIGNING_KEY_ALIAS` e `SIGNING_KEY_PASSWORD`.

Attenzione: Android installa un aggiornamento sopra un'app solo se entrambe sono
firmate con la stessa chiave. Le build firmate da te non aggiornano la release
ufficiale, e viceversa.

</details>

<details>
<summary><b>Struttura del progetto</b></summary>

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

Fatto con Kotlin, Jetpack Compose, Material 3 Expressive, Jetpack Glance e
WorkManager. L'unica altra libreria è
[material-color-utilities](https://github.com/jordond/MaterialKolor) per gli schemi
di colore.

</details>

## Segnalare un bug

Apri un [issue in questo repository](https://github.com/aetheria-by/aetheria/issues).
L'app è di Aetheria; i bug si segnalano qui, non nel repository originale.

## Crediti

- Questa app è basata su **Expressive Weather**, di **visiuun** —
  [repository originale](https://github.com/visiuun/expressive-weather).
  Il merito è solo del creatore originale, esattamente come ha richiesto nella sua licenza.
- Previsioni e qualità dell'aria da **[Open-Meteo.com](https://open-meteo.com)**, licenza
  [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), a partire da servizi
  meteorologici nazionali e dal Copernicus CAMS.
- Nomi di luoghi e mappe © **[OpenStreetMap](https://www.openstreetmap.org/copyright)**
  collaboratori, ODbL.
- Meteo spaziale: **[NOAA Space Weather Prediction Center](https://www.swpc.noaa.gov)**.
  Elementi orbitali: **[CelesTrak](https://celestrak.org)**. Eclissi: catalogo di
  Fred Espenak / NASA GSFC. Piogge di meteore: Organizzazione Internazionale delle Meteore (IMO).
- Caratteri: **Google Sans Flex** e **Space Grotesk** (SIL Open Font License),
  **OpenDyslexic** (SIL OFL).
- Design, movimento e colore di **Material 3 Expressive** (Google).

## Licenza

Il codice ha due parti, con licenze diverse — vedi il file `NOTICE` nella radice:

- **Codice originale** (Expressive Weather, di visiuun): **[CC BY-NC 4.0](LICENSE)** —
  libero da usare, modificare, biforcare e condividere per fini **non commerciali**, purché
  si dia credito con "Expressive Weather by visiuun" e un link al repository
  originale, e si dica che cosa è stato cambiato.
- **Codice nuovo di Aetheria** (funzioni di astronomia e tutte le modifiche):
  **dominio pubblico**. Aetheria non richiede alcun credito per nulla.

> Non c'è padrone, non c'è licenza da chiedere. Ciò che è stato fatto, è stato fatto per essere usato.

© 2026 Aetheria
