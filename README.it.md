**Lingue:**

| 🇧🇷<br>**[Português](README.md)** | 🇮🇹<br>**[Italiano](README.it.md)** | 🇷🇺<br>**[Русский](README.ru.md)** | 🇬🇧<br>**[English](README.en.md)** | 🇪🇸<br>**[Català](README.ca.md)** |
|:---:|:---:|:---:|:---:|:---:|

# Aetheria

> **Aetheria** è un'app di astronomia per Android, centrata sulla notte: la parte
> superiore dello schermo è il cielo — osservazione, Luna, Via Lattea, pianeti,
> meteore, aurora, eclissi e satelliti — e il meteo resta solo un supporto per
> osservare. Senza account, senza pubblicità, senza tracciamento, senza Google Play Services.

Versione attuale: **13.8.113** · Pacchetto `dev.aetheria` · Android 7.0+

**Scarica:** [elenco delle release](https://github.com/aetheria-by/aetheria/releases) — scegli la versione e scarica l'APK.

## L'app

La schermata iniziale riunisce l'essenziale dei due lati del cielo, in 6 sezioni:

**Umbral (la notte)**
- **Via Lattea stanotte** — la finestra di stanotte, oppure "nessuna finestra della Via Lattea stanotte" con la prossima data e gli orari
- **Osservazione delle stelle oggi** — punteggio da 0 a 100% con la scala Scarsa / Discreta / Buona / Eccellente, nuvole, chiaro di luna e ora migliore
- **Prossime 30 notti** — calendario lunare

**Lume (il giorno)**
- **Arco del Sole** — prima luce, alba, tramonto e ultima luce, con la durata del giorno
- **Sole oggi** — direzione del tramonto, mezzogiorno solare, elevazione, ora dorata e ora blu
- **Luce del giorno** — variazione rispetto a ieri, grafico annuale, giorno più lungo e più corto, solstizio

Le schede **Umbral** e **Lume** (barra inferiore) riuniscono il resto: mappa del cielo,
calendario degli eventi, puntatore del cielo, pianeti visibili, piogge di meteore, aurora e
meteo spaziale, eclissi, satelliti, comete, catalogo Messier, ricerca di oggetti, simulatore
di campo visivo, diario di osservazione e le schede di supporto all'osservazione (nuvolosità,
precipitazioni, visibilità, qualità dell'aria, indice UV, temperatura percepita, comfort
termico, seeing e nuvole della notte).

## Novità della 13.8.1

- **Memoria del cielo locale** — lo storico di seeing, Via Lattea e rugiada di quel luogo, solo sul dispositivo, senza account né cloud
- **Modalità blackout** — rosso estremo, senza luce bianca o blu, senza notifiche non astronomiche, luminosità al minimo
- **Cosa non vedrò** — dice onestamente cosa non si potrà vedere oggi e il motivo
- **Registrazione "quasi" nel diario** — c'ero quasi, ma si è annuvolato; è apparso per 3 minuti e poi è sparito; solo con la coda dell'occhio
- **Puntatore con fermati e respira** — da 15 a 20 secondi di schermo quasi nero, solo con il nome e l'altezza
- **Calendario invertito** — mostra le notti peggiori del mese
- **Esportare il diario in un file locale** — con testi, audio e foto, e importarlo di nuovo, senza cloud né account
- **Finestra di buio totale della notte** — con conto alla rovescia
- **Lista della notte** — con i bersagli scelti prima di uscire e segnati man mano che li si trova
- **Timer di adattamento dell'occhio** — da 20 a 30 minuti su schermo rosso
- **Modalità Orbita** — entrando nell'orbita di un pianeta, la mappa del cielo diventa una mappa dell'orbita, con le lune del 50% più piccole e a distanze vicine a quelle reali

## Cosa è cambiato dalla 13.8.1

- **Modalità Orbita automatica** — ingrandendo su un pianeta, la mappa diventa una mappa dell'orbita, con l'orbita completa e tutte le lune del pianeta a distanze vicine a quelle reali (Giove 115, Saturno 274, Urano 29, Nettuno 16); l'orbita del Sole mostra i pianeti, e dalla mappa solare si può entrare nell'orbita di un pianeta e tornare indietro
- **248 foto reali** — tutti gli oggetti che hanno una foto reale verificabile hanno una foto reale nella scheda
- **Modalità Traslucida** — in Aspetto, l'Aspetto della scheda può essere Pieno o Traslucido (attivo per impostazione predefinita); l'effetto vale per tutta l'interfaccia
- **Ricerca accanto alla pillola** — pulsante con lente d'ingrandimento accanto alla barra di navigazione, che apre la stessa ricerca della mappa del cielo
- **Miglioramenti delle prestazioni e dell'usabilità**

Il codice di ogni funzione di astronomia, in un proprio zip, si trova in
[Funzionalità di Aetheria — codici](https://github.com/aetheria-by/aetheria-by/blob/main/FUNCOES.md).

## Funzioni di astronomia

- **Notte astronomica** — prima e ultima luce calcolate dall'elevazione del Sole (−18°), non da orari fissi
- **Ora dorata e ora blu** — dall'elevazione del Sole
- **Finestra della Via Lattea** — quando il nucleo galattico è sopra l'orizzonte durante la notte astronomica
- **Pianeti visibili** — da Mercurio a Saturno, da elementi kepleriani (JPL), con altezza, direzione, magnitudine, sorgere e tramonto
- **Piogge di meteore** — 17 piogge (IMO 2026), picco, ZHR, radiante, corpo progenitore e la Luna nella notte del picco
- **Aurora e meteo spaziale** — indice Kp in tempo reale e previsione di 3 giorni (NOAA SWPC)
- **Eclissi** — 24 eventi 2026–2030 (Espenak/NASA), con visibilità in Brasile
- **Puntatore del cielo** — guidato: il bersaglio visibile migliore in questo momento guida, con l'istruzione diretta («Punta il telefono verso NNO 329°, 88° sopra l'orizzonte») e una freccia dal vivo che indica dove girarsi e quanto salire o scendere; sotto resta l'elenco di ciò che si trova nella direzione verso cui punta il telefono (pianeti, Luna, nucleo della Via Lattea, oggetti di Messier e costellazioni), con direzione, altezza, ora migliore per una foto, attrezzatura necessaria e consigli per le foto; funziona anche con la fotocamera: il bersaglio appare sull'immagine reale del cielo. Per i bersagli difficili, la modalità "fermati e respira" fa una pausa da 15 a 20 secondi su schermo quasi nero, solo con il nome e l'altezza
- **Mappa del cielo completa** — carta celeste disegnata e dal vivo, solo linee sottili che collegano le stelle ed etichette, senza figure né foto di sfondo; stelle, costellazioni, oggetti di Messier, pianeti, Luna e nucleo della Via Lattea, con −1 h / ora / +1 h; Luna e Sole più grandi; e la Modalità Orbita: entrando nell'orbita di un pianeta, la carta diventa una mappa dell'orbita, con le lune a distanze vicine a quelle reali
- **Calendario degli eventi astronomici** — eclissi, piogge di meteore, opposizioni e congiunzioni di pianeti, elongazioni di Mercurio e Venere e passaggi della ISS in un solo posto, con promemoria
- **Comete luminose** — anche le comete deboli compaiono nella ricerca, segnate come solo per telescopio, con magnitudine; quando c'è una cometa visibile, dove si trova, magnitudine e ora migliore (elementi orbitali del JPL Small-Body Database)
- **Catalogo Messier completo** — i 110 oggetti con ricerca e filtro per tipo (nebulosa, ammasso, galassia), magnitudine, dimensione, costellazione e periodo migliore; le galassie mostrano il tipo: spirale, spirale barrata, ellittica, lenticolare, irregolare; toccando un oggetto si va al suo puntatore guidato
- **Ricerca di oggetti** — cercare qualsiasi stella, pianeta, oggetto di Messier o costellazione e andarci direttamente, nel puntatore guidato o nella mappa del cielo
- **Simulatore di campo visivo** — lunghezza focale e apertura del telescopio e sensore della fotocamera, per vedere l'inquadratura di ogni bersaglio e pianificare la foto; con una breve spiegazione e un esempio d'uso
- **ISS dal vivo sulla mappa** — posizione della stazione in tempo reale sulla mappa, con la traiettoria, la linea giorno/notte e i prossimi passaggi
- **Nuvole ora per ora della notte** — grafico della nuvolosità lungo la notte astronomica, per pianificare l'uscita
- **Sorgere e tramonto della Luna** — orari del sorgere e del tramonto della Luna e percentuale illuminata, accanto al calendario lunare
- **Diario di osservazione** — registrare ciò che si è visto, con data, luogo e note, salvato solo sul dispositivo, senza account né cloud; con registrazione "quasi" (c'ero quasi, ma si è annuvolato) ed esportazione e importazione del diario in un file locale
- **Previsione del seeing** — stabilità dell'aria per l'astrofotografia stanotte, da nuvolosità, vento e umidità
- **Passaggi di satelliti** — ISS, Tiangong e Hubble, con ora, direzione ed elevazione (TLE di CelesTrak)
- **Pianificatore di foto** — notte e ora migliori nei prossimi 30 giorni per Via Lattea, Luna o un pianeta
- **Avviso di rugiada** — avvisa quando la rugiada può appannare l'obiettivo
- **Modalità notturna rossa** — preserva la visione notturna

## Widget

Sette widget astronomici nella schermata iniziale: osservazione delle stelle, Luna, Via Lattea,
arco del Sole, pianeti, ISS e satelliti, e Umbral & Lume (Sole/Luna). Un tocco su un widget
apre la sezione corrispondente nell'app.

## Avvisi e notifiche

Tutto opzionale, in **Impostazioni → Avvisi e notifiche**. Ogni avviso ha una sua
schermata, con impostazioni, spiegazione del funzionamento e pulsante di prova.

| Avviso | Che cosa fa |
|---|---|
| **ISS** | Avvisa quando un passaggio visibile della ISS, di Tiangong o di Hubble inizia entro la prossima ora |
| **Pioggia di meteore** | Avvisa nel giorno del picco di una pioggia di meteore |
| **Eclissi** | Avvisa la vigilia e il giorno di un'eclissi visibile dal Brasile |
| **Aurora** | Veglia quando il Kp raggiunge la soglia della tua latitudine |
| **Via Lattea** | Avvisa quando c'è una finestra della Via Lattea stanotte |
| **Osservazione delle stelle** | Avvisa quando la notte raggiunge il punteggio di osservazione che hai scelto |
| **Rugiada** | Avvisa quando la rugiada può appannare l'obiettivo (al massimo 1 volta per notte) |

## Aspetto

Aspetto moderno e professionale, con i componenti del
Material 3 Expressive: tema Sistema / Chiaro / Scuro, Nero OLED, colori dallo sfondo
(Material You) o personalizzati, angoli arrotondati, schede piene.
Tre caratteri: **Predefinito** (Google Sans Flex), **Spaziale** (Space Grotesk) e **Dislessia** (OpenDyslexic, con maggiore spaziatura tra lettere e righe). In Aspetto, l'**Aspetto della scheda** può essere Pieno o Traslucido.

## Privacy

- **Senza account, senza pubblicità, senza analisi, senza tracciamento.**
- La posizione serve solo a calcolare il cielo e a ottenere il nome del luogo.
- **Senza Google Play Services**: la posizione usa il `LocationManager` di Android, e l'app funziona su ROM senza Google (GrapheneOS, LineageOS, CalyxOS, /e/OS).
- L'app si connette solo a:
  - [Open-Meteo](https://open-meteo.com) — previsioni, qualità dell'aria e ricerca di luoghi (CC BY 4.0)
  - [OpenStreetMap Nominatim](https://nominatim.openstreetmap.org) — nome del luogo
  - [NOAA SWPC](https://services.swpc.noaa.gov) — indice Kp (dominio pubblico, governo degli USA)
  - [CelesTrak](https://celestrak.org) — elementi orbitali (TLE) dei satelliti
  - [GitHub](https://github.com/aetheria-by/aetheria/releases) — verifica degli aggiornamenti (può essere disattivata)

## Installare

1. Apri l'**[elenco delle release](https://github.com/aetheria-by/aetheria/releases)** sul telefono, scegli la versione e scarica il file `app-release.apk`.
2. Apri il file scaricato. Se Android chiede, consenti al browser o al gestore di file di **installare app sconosciute**.
3. Tocca **Installa**.

### Aggiornamenti

L'app verifica le **Release** di questo repository all'apertura (al massimo ogni 6 ore)
e offre le nuove versioni in una finestra. Tocca **Aggiorna** e Android chiede di
confermare l'installazione. È possibile disattivare la verifica o farla manualmente in
*Impostazioni → Aggiornamenti*. La verifica è una singola richiesta anonima all'API pubblica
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
[Android Studio](https://developer.android.com/studio) o gli strumenti a riga
di comando una volta e punta `ANDROID_HOME` (o `sdk.dir` in `local.properties`) verso
di esso. Gradle scarica da solo la versione della piattaforma necessaria.

<details>
<summary><b>Firmare le proprie build di release</b></summary>

Senza chiave, le build di release sono firmate con la chiave di debug, il che va bene
per i test. Per firmare con la propria chiave, crea `keystore.properties` nella radice
del progetto (il file è ignorato da git):

```properties
storeFile=app/release.jks
storePassword=tua-password-del-keystore
keyAlias=tuo-alias
keyPassword=tua-password-della-chiave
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
├── alerts/     motore degli avvisi, notifiche, pianificazione (WorkManager + sveglie esatte)
├── data/       client Open-Meteo, modelli, astronomia (pianeti, meteore, eclissi,
│               satelliti, puntatore del cielo, pianificatore di foto), preferenze, cache
├── ui/         schermate in Jetpack Compose: principale, Umbral, Lume, avvisi, impostazioni
│   ├── components/   grafici, schede, icone, bussola, effetti del sensore, righe di configurazione
│   ├── detail/       schermate di dettaglio del Sole, della Luna e degli indici
│   └── theme/        colore, tipografia
└── widget/     widget in Jetpack Glance, aggiornamento in background, arte dei widget
```

Fatta con Kotlin, Jetpack Compose, Material 3 Expressive, Jetpack Glance e
WorkManager. L'unica altra libreria è
[material-color-utilities](https://github.com/jordond/MaterialKolor) per gli schemi
di colore.

</details>

## Segnalare un bug

Apri un [issue in questo repository](https://github.com/aetheria-by/aetheria/issues).
I bug si segnalano qui, non nel repository originale.

## Crediti

- Questa app è basata su **Expressive Weather by visiuun** —
  [repository originale](https://github.com/visiuun/expressive-weather) — ed è
  stata modificata da Aetheria.
- Previsioni e qualità dell'aria di **[Open-Meteo.com](https://open-meteo.com)**, licenza
  [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), a partire da servizi
  meteorologici nazionali e dal Copernicus CAMS.
- Nomi di luoghi e mappe © **[OpenStreetMap](https://www.openstreetmap.org/copyright)**
  collaboratori, ODbL.
- Meteo spaziale: **[NOAA Space Weather Prediction Center](https://www.swpc.noaa.gov)**.
  Elementi orbitali: **[CelesTrak](https://celestrak.org)**. Eclissi: catalogo di
  Fred Espenak / NASA GSFC. Piogge di meteore: Organizzazione Internazionale delle Meteore (IMO).
  Comete: elementi orbitali del **[JPL Small-Body Database](https://ssd.jpl.nasa.gov/sbdb.cgi)**.
  Catalogo Messier: **[SEDS](https://messier.obspm.fr)**.
- Caratteri: **Google Sans Flex** e **Space Grotesk** (SIL Open Font License),
  **OpenDyslexic** (SIL OFL).
- Mappa del cielo: foto reali di nebulose e galassie dei
  **[DESI Legacy Imaging Surveys](https://www.legacysurvey.org)**; foto di M87* della
  **[Event Horizon Telescope Collaboration](https://eventhorizontelescope.org)**; texture
  del Sole della **[NASA Solar Dynamics Observatory (SDO)](https://sdo.gsfc.nasa.gov)**;
  pianeti confermati del **[NASA Exoplanet Archive](https://exoplanetarchive.ipac.caltech.edu)**.
- Disegno, movimento e colore del **Material 3 Expressive** (Google).

## Licenza

Il codice ha due parti, con licenze diverse — vedi il file `NOTICE` nella radice:

- **Codice nuovo di Aetheria** (funzioni di astronomia e tutte le modifiche):
  libero da usare, modificare e condividere per fini **non commerciali**. Aetheria non richiede alcun credito per nulla.
- **Codice originale**: **[CC BY-NC 4.0](LICENSE)** —
  libero da usare, modificare e condividere per fini **non commerciali**, purché
  si indichi che cosa è stato cambiato. Il credito all'autore originale è in
  Crediti, sopra.

> Non c'è padrone, non c'è licenza da chiedere. Ciò che è stato fatto, è stato fatto per essere usato.

© 2026 Aetheria
