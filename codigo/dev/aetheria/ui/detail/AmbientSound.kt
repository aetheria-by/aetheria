package dev.aetheria.ui.detail

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread
import kotlin.random.Random

/**
 * Música ambiente da exploração do céu (13.8.115): faixas do Pixabay Music
 * em ordem aleatória com peso, em loop contínuo, enquanto o usuário
 * explora o céu — carta do céu, detalhes dos objetos, busca e
 * realidade aumentada. O
 * mini-chart da Início não usa isto, e na Início a música nunca toca.
 *
 * O player vive em [dev.aetheria.ui.WeatherApp], acima das telas, e
 * não na carta: assim a música não reinicia nem para ao navegar entre
 * carta, detalhes, busca e realidade aumentada, e só para (e liberta
 * tudo) ao sair da área
 * de exploração. Ao voltar, [start] recomeça com uma nova ordem
 * sorteada. Só [dev.aetheria.ui.SkyChartScreen] mostra o botão de
 * mudo, no cabeçalho da carta; a busca e os detalhes não têm botão
 * próprio — o mudo da carta basta.
 *
 * NADA é embutido no APK: no lançamento do app, as 9 faixas são
 * baixadas UMA VEZ SÓ ([prefetch]) dos assets da release 13.8.115 no
 * GitHub ([MUSIC_BASE_URL] + nome do arquivo) e guardadas no
 * armazenamento interno do app (`filesDir/music/`), para quando o
 * usuário abrir a exploração a música já estar guardada e começar
 * logo. Nas aberturas seguintes toca a partir dos arquivos locais,
 * inclusive offline. Cada faixa só é considerada pronta se o arquivo
 * existir com o tamanho exato do asset da release e o cabeçalho Ogg
 * (`OggS`); um arquivo truncado ou uma página de erro guardada por
 * engano não conta como pronto — e um arquivo que falhar ao preparar
 * é descartado e baixado de novo. O download usa um arquivo
 * temporário próprio por thread (`.part-<id>`) e só depois renomeia,
 * para um download interrompido nunca parecer pronto. Sem rede, nada
 * toca; uma falha transitória não bloqueia novas tentativas no mesmo
 * processo — [retryPrefetch] recomeça o pré-download e [start]
 * retenta quando ainda não há nada a tocar.
 *
 * As faixas (todas Opus 64k, `.ogg`, licença Pixabay, sem atribuição
 * obrigatória; 12,9 MB, 25:19 no total):
 * - espaciais, peso 3: "Space Ambient" (ApalonBeats, Leberch,
 *   SolarFlex), "Cinematic Space" (Leberch), "Calm Space Music"
 *   (Clavier-Music), "Interstellar" (Leberch), "Space Discovery"
 *   (The Mountain);
 * - piano calmo, peso 1: "Calm Piano" e "Calm Piano 2" (ApalonBeats).
 * A cada escolha a próxima faixa é sorteada com probabilidade
 * proporcional ao peso (7 espaciais × 3 + 2 pianos × 1 = 23: ~91% das
 * vezes toca uma espacial, ~9% um piano), nunca repetindo a mesma
 * faixa duas vezes seguidas — salvo quando só há uma faixa guardada:
 * aí ela repete em loop em vez de 10 s de silêncio (ver
 * [drawNextIndex]). A ordem é sorteada de novo a cada [start].
 *
 * O volume é o de mídia do aparelho, como está — o app não reduz nem
 * fixa volume nenhum (sem `setVolume`): o usuário controla pelas teclas
 * de volume. O MediaPlayer usa atributos de áudio explícitos
 * (`USAGE_MEDIA`, conteúdo de música) e pede foco de áudio: se outro
 * app começar a tocar ou chegar uma chamada, a música pausa e retoma
 * quando o foco voltar. Numa perda definitiva de foco, só retoma com
 * uma ação do usuário (desligar o mudo, voltar ao app) ou um ciclo
 * novo — retentar sozinha seria roubar o foco do outro app. A
 * transição entre faixas usa `setNextMediaPlayer`, então não há gap
 * longo: a próxima já está preparada quando a atual termina. A
 * preparação é assíncrona (`prepareAsync`), para a thread principal
 * nunca bloquear a preparar áudio.
 *
 * Ciclo de vida: [start] ao entrar na exploração, [stop] (libera tudo)
 * ao sair; [onBackground]/[onForeground] pausam e retomam quando o app
 * vai para segundo plano e volta. [setMuted] pausa sem perder a
 * posição. Qualquer falha de áudio ou de rede é engolida com log — a
 * carta segue sem som, nunca com crash.
 */
internal class AmbientSoundPlayer(context: Context) {

    private val appContext = context.applicationContext
    private val musicDir = File(appContext.filesDir, MUSIC_DIR)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    /** Uma faixa: nome do arquivo baixado + peso do sorteio + tamanho exato do asset. */
    private data class Track(val fileName: String, val weight: Int, val sizeBytes: Long)

    // Tamanhos exatos dos assets da release 13.8.115 no GitHub (ver
    // MUSIC_BASE_URL): é contra eles que o download e o arquivo guardado
    // são validados — um tamanho diferente é arquivo truncado ou trocado.
    private val tracks = listOf(
        Track("apalonbeats-space-ambient-633758_7_mief.ogg", 3, 1_197_584),
        Track("leberch-space-ambient-509783_8_ac6n.ogg", 3, 1_801_853),
        Track("solarflex-space-ambient-569588_6_wp1x.ogg", 3, 1_680_655),
        Track("leberch-cinematic-space-510707_9_fbxx.ogg", 3, 1_957_193),
        Track("apalonbeats-calm-piano-633801_11_lhqv.ogg", 1, 1_131_056),
        Track("apalonbeats-calm-piano-2-633802_10_dhau.ogg", 1, 1_073_378),
        Track("clavier-music-calm-space-music-312291_12_bd8e.ogg", 3, 1_305_799),
        Track("leberch-interstellar-626785_13_pdpm.ogg", 3, 2_052_955),
        Track("the_mountain-space-discovery-179468_17_cjz7.ogg", 3, 713_803),
    )

    private var current: MediaPlayer? = null
    private var next: MediaPlayer? = null
    private var currentIndex = -1
    private var nextIndex = -1
    private var started = false
    private var muted = false
    private var inBackground = false

    /** Players cuja preparação assíncrona já concluiu; só esses aceitam start/pause. */
    private val preparedPlayers = mutableSetOf<MediaPlayer>()

    /** Pedido de foco de áudio ativo (API 26+); null nas versões antigas. */
    private var audioFocusRequest: AudioFocusRequest? = null
    private var hasAudioFocus = false
    private var focusRequestActive = false
    /**
     * Perda definitiva de foco: a música só volta a pedir o foco com
     * uma ação do usuário (desligar o mudo, voltar ao app) ou um ciclo
     * novo ([start]) — retentar sozinha roubaria o foco do outro app.
     */
    private var suppressFocusRequest = false

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasAudioFocus = true
                applyAudibility()
            }
            AudioManager.AUDIOFOCUS_LOSS -> {
                // Outro app ficou com o foco para ficar: pausa e
                // abandona o pedido — sem ele não há GAIN depois, e
                // retentar aqui seria roubar o foco de volta.
                hasAudioFocus = false
                suppressFocusRequest = true
                abandonAudioFocus()
                runCatching { if (current?.isPlaying == true) current?.pause() }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                // Perda temporária (chamada, notificação): o pedido
                // continua ativo e o GAIN retoma sozinho.
                hasAudioFocus = false
                applyAudibility()
            }
        }
    }

    /**
     * Trava da guarda final do download: só a verificação final +
     * renomeação correm com ela. O download em si corre fora da trava,
     * para um `.part` próprio por thread (ver [downloadTrack]) — sem
     * ela, dois downloads da mesma faixa guardariam ao mesmo tempo e
     * o arquivo final ficaria corrompido.
     */
    private val downloadLock = Any()

    /**
     * Geração do ciclo atual: [stop] incrementa-a, e o download em
     * segundo plano desiste se ela mudar — um download antigo nunca
     * começa a tocar depois que o usuário já saiu da exploração.
     */
    @Volatile
    private var downloadGen = 0

    val isMuted: Boolean get() = muted

    /**
     * Pré-baixa as 9 faixas em segundo plano, sem tocar nada: chamado
     * uma vez no lançamento do app (ver WeatherApp), para a música já
     * estar guardada quando o usuário abrir a exploração. Não inicia
     * reprodução nem mexe no estado de playback (`started`, `current`,
     * mudo): só garante os arquivos em `filesDir/music/`. Uma só vez
     * por processo enquanto a tentativa anterior não falhar; sem rede,
     * falha em silêncio com log e a trava é libertada, para uma nova
     * tentativa no mesmo processo ([retryPrefetch]) ou quando [start]
     * precisar das faixas, que baixa as que faltarem. Nunca bloqueia
     * a UI: corre numa thread própria.
     */
    fun prefetch() {
        if (!prefetchStarted.compareAndSet(false, true)) return
        thread(start = true, isDaemon = true, name = "ambient-music-prefetch") {
            val ok = ensureAllReady(null)
            if (ok) {
                Log.i(TAG, "pré-download das 9 faixas concluído")
            } else {
                // Falha transitória (sem rede): liberta a trava para
                // uma nova tentativa no mesmo processo. Os downloads
                // continuam seguros se duas tentativas alguma vez se
                // cruzarem (`.part` próprio por thread + guarda final
                // com trava).
                prefetchStarted.set(false)
                Log.w(TAG, "pré-download incompleto; tenta de novo com retryPrefetch() ou no próximo lançamento")
            }
        }
    }

    /**
     * Tenta o pré-download de novo no mesmo processo — para chamar
     * quando a rede voltar, depois de uma falha transitória no
     * lançamento. Sem efeito se um pré-download já estiver a correr
     * (ou já tiver concluído): é só [prefetch], cujo CAS barra a
     * segunda tentativa. O `prefetchStarted.set(false)` que aqui estava
     * derrotava essa guarda e punha dois pré-downloads a baixar as
     * mesmas faixas em paralelo (o onAvailable do callback dispara ao
     * registar, com rede, e corre contra o prefetch do lançamento).
     * Chamado pelo NetworkCallback em WeatherApp quando a rede volta.
     */
    fun retryPrefetch() {
        prefetch()
    }

    /**
     * Começa a tocar (do sorteio inicial); sem efeito se já estava a
     * tocar. O pré-download do lançamento do app (ver [prefetch]) já
     * costuma ter guardado as faixas; as que faltarem são baixadas em
     * segundo plano e a música começa assim que a PRIMEIRA faixa está
     * guardada — não espera pelas 9 (esperar por todas é o que fazia
     * a música parecer que só começava ao abrir a carta). Sem rede,
     * segue sem som e tenta de novo na próxima abertura. Se um ciclo
     * anterior marcou `started` mas nunca chegou a tocar nada (os
     * downloads falharam e as tentativas se esgotaram), uma nova
     * chamada retenta o download em vez de só aplicar a audibilidade.
     */
    fun start() {
        if (started) {
            if (current == null) {
                resumeAttempts = 0
                launchDownload(++downloadGen)
            } else {
                applyAudibility()
            }
            return
        }
        started = true
        inBackground = false
        suppressFocusRequest = false
        resumeAttempts = 0
        launchDownload(++downloadGen)
    }

    /**
     * Baixa as faixas em falta por ordem, em segundo plano, e começa
     * a tocar assim que a primeira está guardada; as restantes
     * continuam a baixar atrás da música em vez de a segurar.
     */
    private fun launchDownload(gen: Int) {
        thread(start = true, isDaemon = true, name = "ambient-music-download") {
            var anyReady = false
            for (index in tracks.indices) {
                if (gen != downloadGen) return@thread
                if (!isTrackReady(index)) {
                    if (!downloadTrack(index, gen)) continue
                }
                anyReady = true
                mainHandler.post { beginPlayback(gen) }
            }
            if (!anyReady) {
                // Nada guardado (sem rede ou falhou tudo): sem som
                // desta vez; a próxima abertura tenta de novo. Só
                // desmarca `started` se este ainda for o ciclo atual.
                mainHandler.post { if (gen == downloadGen) started = false }
            }
        }
    }

    /** Mudo: pausa sem perder a posição; desligar o mudo retoma. */
    fun setMuted(value: Boolean) {
        muted = value
        if (!value) suppressFocusRequest = false
        applyAudibility()
    }

    /** O app foi para segundo plano: pausa. */
    fun onBackground() {
        inBackground = true
        applyAudibility()
    }

    /** O app voltou: retoma, salvo se o usuário silenciou. */
    fun onForeground() {
        inBackground = false
        suppressFocusRequest = false
        applyAudibility()
    }

    /** Para tudo e liberta os players. */
    fun stop() {
        downloadGen++
        started = false
        resumeAttempts = 0
        // Cancela as tentativas adiadas de beginPlayback: sem isto
        // ficavam na fila até 10 s (só a checagem de geração as
        // neutralizava).
        mainHandler.removeCallbacksAndMessages(null)
        abandonAudioFocus()
        suppressFocusRequest = false
        releasePlayer(current)
        releasePlayer(next)
        current = null
        next = null
        currentIndex = -1
        nextIndex = -1
    }

    private fun releasePlayer(player: MediaPlayer?) {
        if (player == null) return
        preparedPlayers.remove(player)
        runCatching { player.release() }
    }

    private fun shouldBeAudible() = started && !muted && !inBackground && hasAudioFocus

    private fun applyAudibility() {
        val player = current ?: return
        // O player ainda está a preparar (prepareAsync): o
        // onPlayerPrepared aplica o estado quando estiver pronto.
        if (player !in preparedPlayers) return
        runCatching {
            if (started && !muted && !inBackground) {
                if (!hasAudioFocus && !focusRequestActive && !suppressFocusRequest) {
                    requestAudioFocus()
                }
                if (hasAudioFocus) {
                    if (!player.isPlaying) player.start()
                } else if (player.isPlaying) {
                    player.pause()
                }
            } else {
                if (player.isPlaying) player.pause()
            }
        }.onFailure { Log.w(TAG, "não consegui aplicar o estado do som", it) }
    }

    private fun mediaAudioAttributes() = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private fun requestAudioFocus() {
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(mediaAudioAttributes())
                .setOnAudioFocusChangeListener(audioFocusListener)
                .build()
            audioFocusRequest = request
            audioManager.requestAudioFocus(request)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                audioFocusListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN,
            )
        }
        hasAudioFocus = granted == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        focusRequestActive = hasAudioFocus
        if (!hasAudioFocus) Log.w(TAG, "foco de áudio negado; música fica em silêncio")
    }

    private fun abandonAudioFocus() {
        if (!focusRequestActive && audioFocusRequest == null) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            audioFocusRequest = null
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(audioFocusListener)
        }
        hasAudioFocus = false
        focusRequestActive = false
    }

    /**
     * Whether the track's file is already stored, intact: exact
     * release size and a valid Ogg header. A truncated download or
     * an error page saved by mistake never counts as ready.
     */
    private fun isTrackReady(index: Int): Boolean {
        val track = tracks[index]
        val file = File(musicDir, track.fileName)
        if (!file.exists() || file.length() != track.sizeBytes) return false
        return hasOggHeader(file)
    }

    /** Os 4 primeiros bytes de um Ogg são "OggS"; uma página de erro guardada não é. */
    private fun hasOggHeader(file: File): Boolean = runCatching {
        FileInputStream(file).use { input ->
            val header = ByteArray(OGG_HEADER.size)
            input.read(header) == OGG_HEADER.size && header.contentEquals(OGG_HEADER)
        }
    }.getOrDefault(false)

    /**
     * Descarta o arquivo da faixa [index] (corrompido ou ilegível) e
     * baixa-o de novo em segundo plano, para a próxima tentativa já
     * o encontrar pronto. Sem isto, o arquivo envenenado ficava no
     * sorteio para sempre, falhando em todas as sessões.
     */
    private fun invalidateTrack(index: Int) {
        val track = tracks[index]
        runCatching { File(musicDir, track.fileName).delete() }
        Log.w(TAG, "faixa ${track.fileName} descartada (arquivo corrompido); a baixar de novo")
        val gen = downloadGen
        thread(start = true, isDaemon = true, name = "ambient-music-redownload") {
            downloadTrack(index, gen)
        }
    }

    /**
     * Draws the next track among the ones already stored, weighted,
     * excluding [exclude]; -1 when none is stored yet (the download is
     * still on the first tracks). Only stored tracks are ever picked,
     * so playback never waits on a track that is still downloading.
     */
    private fun drawReadyIndex(exclude: Int): Int {
        var total = 0
        for ((i, track) in tracks.withIndex()) {
            if (i != exclude && isTrackReady(i)) total += track.weight
        }
        if (total <= 0) return -1
        var roll = Random.nextInt(total)
        for ((i, track) in tracks.withIndex()) {
            if (i == exclude || !isTrackReady(i)) continue
            roll -= track.weight
            if (roll < 0) return i
        }
        return -1
    }

    /**
     * Próxima faixa para depois de [exclude]: o sorteio de
     * [drawReadyIndex] e, se ele não devolver nada, a própria faixa
     * excluída quando ela é a única guardada. Sem isto, com uma só
     * faixa guardada (instalação nova sem rede, cache parcial), a
     * música calava 10 s no fim de cada faixa — [prepareNext] não
     * encadeava nada e [onTrackCompleted] só voltava a tentar pelo
     * [scheduleResume] — em vez de a repetir em loop contínuo.
     */
    private fun drawNextIndex(exclude: Int): Int {
        val drawn = drawReadyIndex(exclude)
        if (drawn >= 0) return drawn
        if (exclude >= 0 && isTrackReady(exclude)) return exclude
        return -1
    }

    /** Delayed retries of [beginPlayback] while a track is still downloading (capped). */
    private var resumeAttempts = 0
    private fun scheduleResume(gen: Int) {
        if (!started || resumeAttempts >= 6) return
        resumeAttempts++
        mainHandler.postDelayed({ beginPlayback(gen) }, 10_000)
    }

    /**
     * Starts the stored track [index] as the current one; false if it
     * cannot be created. A preparação é assíncrona (ver [makePlayer]):
     * o player começa a tocar no [onPlayerPrepared], quando estiver
     * pronto — por isso "começa assim que a primeira faixa está
     * guardada" continua a valer.
     */
    private fun playIndex(index: Int): Boolean {
        currentIndex = index
        val player = makePlayer(index)
        if (player == null) {
            // Ficheiro ilegível/corrompido: descarta-o para o sorteio
            // não o escolher outra vez; o download é refeito em
            // segundo plano (ver invalidateTrack).
            invalidateTrack(index)
            currentIndex = -1
            return false
        }
        current = player
        return true
    }

    /** Começa a reprodução (na thread principal) com uma faixa já guardada. */
    private fun beginPlayback(gen: Int) {
        if (gen != downloadGen || !started || current != null) return
        // A faixa sorteada pode não se conseguir preparar (ficheiro
        // danificado): tenta outra guardada antes de desistir.
        var exclude = -1
        repeat(3) {
            val index = drawReadyIndex(exclude)
            if (index < 0) {
                // Nada guardado ainda (o download ainda vai na primeira
                // faixa): tenta de novo daqui a pouco em vez de ficar
                // em silêncio.
                scheduleResume(gen)
                return
            }
            resumeAttempts = 0
            if (playIndex(index)) return
            exclude = index
        }
        scheduleResume(gen)
    }

    /**
     * Garante as 9 faixas guardadas em [musicDir]: as que já estão lá
     * (tamanho exato do asset + cabeçalho Ogg) são reaproveitadas; as
     * que faltam são baixadas. Uma falha não interrompe as outras — o
     * progresso acumula para a próxima tentativa. Devolve `false` se
     * ao fim alguma faixa continuar a faltar. Com `gen == null`
     * (pré-download de [prefetch]) o trabalho nunca é invalidado; com
     * uma geração, desiste se [stop] (ou outro ciclo) a mudar.
     */
    private fun ensureAllReady(gen: Int?): Boolean {
        runCatching { if (!musicDir.exists()) musicDir.mkdirs() }
        deleteStalePartFiles()
        var ok = true
        for (index in tracks.indices) {
            if (gen != null && gen != downloadGen) return false
            if (isTrackReady(index)) continue
            if (!downloadTrack(index, gen)) ok = false
        }
        return ok && (gen == null || gen == downloadGen)
    }

    /**
     * Apaga os `.part-<id>` órfãos — restos de downloads mortos
     * quando o processo foi fechado a meio (o app fechado, o sistema
     * a matar o processo): sem isto ficavam em `filesDir/music/` para
     * sempre, sem nunca serem reutilizados nem limpos. Só apaga o
     * `.part` cujo id é de uma thread que já não existe — o de um
     * download a correr neste momento (pré-download e download do
     * [start] em paralelo) nunca é tocado, porque o id da thread
     * dele está vivo.
     */
    private fun deleteStalePartFiles() {
        val dir = musicDir
        if (!dir.exists()) return
        val liveIds = Thread.getAllStackTraces().keys.map { it.id }.toSet()
        runCatching {
            dir.listFiles()?.forEach { file ->
                val name = file.name
                if (!name.contains(".part-")) return@forEach
                val id = name.substringAfterLast(".part-", "").toLongOrNull() ?: return@forEach
                if (id !in liveIds) runCatching { file.delete() }
            }
        }
    }

    /**
     * Baixa uma faixa para um arquivo temporário próprio desta thread
     * e só a renomeia para o nome final se o download terminar
     * completo: tamanho igual ao do asset da release (e ao
     * Content-Length, quando vier) e cabeçalho Ogg válido. Devolve
     * `false` em qualquer falha (rede, HTTP, arquivo vazio, truncado
     * ou sem cabeçalho Ogg).
     *
     * A rede corre fora da trava [downloadLock]: o pré-download e o
     * download do [start] já não se bloqueiam um ao outro — cada um
     * escreve o seu `.part-<id>` e só a verificação final +
     * renomeação corre com a trava, para dois downloads da mesma
     * faixa não guardarem ao mesmo tempo.
     */
    private fun downloadTrack(index: Int, gen: Int?): Boolean {
        val track = tracks[index]
        val target = File(musicDir, track.fileName)
        if (isTrackReady(index)) return true
        // A pasta pode ainda não existir: só [ensureAllReady] a
        // criava, mas o download do [start] (ver [launchDownload])
        // chama isto direto — sem isto, numa instalação nova, se o
        // usuário abrisse a exploração antes de a thread do
        // pré-download criar a pasta, os 9 downloads falhavam com
        // FileNotFoundException mesmo com rede.
        runCatching { if (!musicDir.exists()) musicDir.mkdirs() }
        val tmp = File(musicDir, track.fileName + ".part-" + Thread.currentThread().id)
        var contentLength = -1L
        val downloaded = runCatching {
            // Redirects followed by hand, every hop validated
            // against the GitHub allowlist (same as photos/updater):
            // instanceFollowRedirects would leave the allowed hosts.
            var url = MUSIC_BASE_URL + track.fileName
            var hops = 0
            var done = false
            while (!done) {
                if (!isAllowedMusicUrl(url)) {
                    Log.w(TAG, "download ${track.fileName}: URL fora da lista permitida")
                    return@runCatching false
                }
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    instanceFollowRedirects = false
                }
                try {
                    conn.connect()
                    when {
                        conn.responseCode in 300..399 -> {
                            val location = conn.getHeaderField("Location")
                            if (location.isNullOrBlank() || ++hops > 5) {
                                Log.w(TAG, "download ${track.fileName}: redirecionamento inválido")
                                return@runCatching false
                            }
                            url = URL(URL(url), location).toString()
                        }
                        conn.responseCode == HttpURLConnection.HTTP_OK -> {
                            contentLength = conn.contentLengthLong
                            conn.inputStream.use { input ->
                                FileOutputStream(tmp).use { output ->
                                    val buffer = ByteArray(16 * 1024)
                                    var copied = 0L
                                    while (true) {
                                        val read = input.read(buffer)
                                        if (read < 0) break
                                        copied += read
                                        if (copied > track.sizeBytes) throw java.io.IOException("track larger than expected")
                                        output.write(buffer, 0, read)
                                    }
                                }
                            }
                            done = true
                        }
                        else -> {
                            Log.w(TAG, "download ${track.fileName}: HTTP ${conn.responseCode}")
                            return@runCatching false
                        }
                    }
                } finally {
                    conn.disconnect()
                }
            }
            true
        }.onFailure { Log.w(TAG, "não consegui baixar ${track.fileName}", it) }.getOrDefault(false)
        if (!downloaded) {
            runCatching { tmp.delete() }
            return false
        }
        synchronized(downloadLock) {
            // A outra thread pode já ter guardado esta faixa enquanto
            // esta descarregava.
            if (isTrackReady(index)) {
                runCatching { tmp.delete() }
                return true
            }
            // `gen == null` é o pré-download: nunca é invalidado.
            if (gen != null && gen != downloadGen) {
                runCatching { tmp.delete() }
                return false
            }
            if (contentLength > 0 && tmp.length() != contentLength) {
                Log.w(TAG, "download ${track.fileName}: incompleto (${tmp.length()} de $contentLength bytes)")
                runCatching { tmp.delete() }
                return false
            }
            if (tmp.length() != track.sizeBytes) {
                Log.w(TAG, "download ${track.fileName}: tamanho inesperado (${tmp.length()} bytes, esperava ${track.sizeBytes})")
                runCatching { tmp.delete() }
                return false
            }
            if (!hasOggHeader(tmp)) {
                Log.w(TAG, "download ${track.fileName}: sem cabeçalho Ogg (não é áudio)")
                runCatching { tmp.delete() }
                return false
            }
            if (!tmp.renameTo(target)) {
                Log.w(TAG, "download ${track.fileName}: não consegui guardar o arquivo")
                runCatching { tmp.delete() }
                return false
            }
            Log.i(TAG, "baixado ${track.fileName} (${target.length()} bytes)")
            return true
        }
    }

    /**
     * Um player a preparar para a faixa [index], ou null se falhar a
     * construção. A preparação é assíncrona ([MediaPlayer.prepareAsync],
     * para não bloquear a thread principal): [onPlayerPrepared] corre
     * quando estiver pronto, ou [onPlayerError] se a preparação
     * falhar. Atributos de áudio explícitos (`USAGE_MEDIA`): o
     * `MediaPlayer.create()` prepara logo e já não deixaria trocá-los
     * (a documentação exige os atributos antes do `prepare()`).
     */
    private fun makePlayer(index: Int): MediaPlayer? = runCatching {
        MediaPlayer().apply {
            setAudioAttributes(mediaAudioAttributes())
            setDataSource(appContext, Uri.fromFile(File(musicDir, tracks[index].fileName)))
            setOnCompletionListener { onTrackCompleted(this) }
            setOnPreparedListener { onPlayerPrepared(it) }
            setOnErrorListener { player, what, extra -> onPlayerError(player, what, extra) }
            prepareAsync()
        }
    }.onFailure { Log.w(TAG, "não consegui preparar a faixa $index", it) }.getOrNull()

    /**
     * O player ficou pronto: se é a faixa atual, encadeia a próxima
     * e aplica a audibilidade (começa a tocar, salvo mudo/segundo
     * plano/sem foco); se é a próxima, encadeia-a na atual.
     */
    private fun onPlayerPrepared(player: MediaPlayer) {
        preparedPlayers.add(player)
        if (player === current) {
            prepareNext()
            applyAudibility()
            if (!shouldBeAudible()) {
                Log.i(TAG, "faixas prontas mas sem tocar (muted=$muted, inBackground=$inBackground, hasAudioFocus=$hasAudioFocus)")
            }
        } else if (player === next) {
            chainNext()
        }
    }

    /**
     * Erro de preparação ou de reprodução: liberta o player, descarta
     * o arquivo (corrompido) e tenta outra faixa guardada. Devolve
     * `true` (erro tratado, sem passar ao estado de erro do sistema).
     */
    private fun onPlayerError(player: MediaPlayer, what: Int, extra: Int): Boolean {
        Log.w(TAG, "erro no player (what=$what, extra=$extra)")
        preparedPlayers.remove(player)
        runCatching { player.release() }
        when {
            player === current -> {
                val index = currentIndex
                current = null
                currentIndex = -1
                if (index >= 0) invalidateTrack(index)
                mainHandler.post { beginPlayback(downloadGen) }
            }
            player === next -> {
                val index = nextIndex
                next = null
                nextIndex = -1
                if (index >= 0) invalidateTrack(index)
            }
        }
        return true
    }

    /**
     * Prepara a próxima faixa sorteada e encadeia-a na atual, para a
     * transição não ter gap longo. O encadeamento só acontece quando
     * a próxima estiver pronta (ver [onPlayerPrepared] → [chainNext]):
     * `setNextMediaPlayer` exige o próximo preparado. Se a preparação
     * falhar, a atual continua e [onTrackCompleted] sorteia outra
     * quando ela terminar.
     */
    private fun prepareNext() {
        if (current == null) return
        if (next != null) return
        nextIndex = drawNextIndex(currentIndex)
        if (nextIndex < 0) {
            // Nada guardado ainda — a próxima faixa é escolhida
            // quando a atual terminar (ver onTrackCompleted).
            next = null
            return
        }
        val upcoming = makePlayer(nextIndex) ?: run {
            invalidateTrack(nextIndex)
            nextIndex = -1
            return
        }
        next = upcoming
    }

    /** Encadeia a próxima faixa já preparada na atual. */
    private fun chainNext() {
        val player = current ?: return
        val upcoming = next ?: return
        if (upcoming !in preparedPlayers) return
        runCatching { player.setNextMediaPlayer(upcoming) }
            .onFailure {
                Log.w(TAG, "não consegui encadear a próxima faixa", it)
                releasePlayer(upcoming)
                next = null
                nextIndex = -1
            }
    }

    /**
     * A faixa atual terminou: a próxima (encadeada) já começou sozinha.
     * Assume-a como atual e prepara a seguinte. Se não havia próxima
     * encadeada, sorteia outra e começa-a.
     */
    private fun onTrackCompleted(finished: MediaPlayer) {
        if (finished !== current) {
            releasePlayer(finished)
            return
        }
        val upcoming = next
        val finishedIndex = currentIndex
        next = null
        releasePlayer(finished)
        if (upcoming == null) {
            // Nenhuma faixa seguinte encadeada (nenhuma guardada quando
            // a atual começou): escolhe uma guardada agora — ou a
            // própria, se for a única — ou espera pelo download.
            current = null
            val index = drawNextIndex(finishedIndex)
            if (index < 0) {
                currentIndex = -1
                scheduleResume(downloadGen)
                applyAudibility()
                return
            }
            if (!playIndex(index)) scheduleResume(downloadGen)
            // A preparação é assíncrona e o onPlayerPrepared aplica a
            // audibilidade quando estiver pronta; reavaliar aqui cobre
            // o caso de a faixa já estar pronta no instante da troca.
            applyAudibility()
            return
        }
        current = upcoming
        currentIndex = nextIndex
        nextIndex = -1
        prepareNext()
        // A próxima já começou sozinha via setNextMediaPlayer (ou
        // começa no onPlayerPrepared, se ainda estava a preparar):
        // reavaliar o estado — sem isto, um mudo/segundo plano
        // chegado durante a transição deixava a faixa nova a tocar.
        applyAudibility()
    }

    private companion object {
        const val TAG = "AmbientSound"

        /** Hosts a track (and every redirect hop) may come from — the updater's list. */
        private val ALLOWED_HOSTS = setOf(
            "github.com",
            "api.github.com",
            "objects.githubusercontent.com",
            "release-assets.githubusercontent.com",
        )

        private fun isAllowedMusicUrl(url: String): Boolean {
            val parsed = runCatching { URL(url) }.getOrNull() ?: return false
            return parsed.protocol == "https" &&
                parsed.host.lowercase() in ALLOWED_HOSTS &&
                parsed.userInfo == null &&
                (parsed.port == -1 || parsed.port == 443)
        }

        /** Primeiros 4 bytes de qualquer ficheiro Ogg. */
        private val OGG_HEADER = "OggS".toByteArray(Charsets.US_ASCII)

        /**
         * URL base única dos downloads: os 9 arquivos `.ogg` são os
         * assets da release 13.8.115 no GitHub. Para trocar a fonte
         * (outra release, outro servidor), basta trocar esta constante.
         * Fica na 13.8.115 de propósito: a música vive nessa release e
         * não existe release 13.8.116 com os assets — apontar para a
         * versão atual daria 404 nas 9 faixas e quebraria a música.
         */
        const val MUSIC_BASE_URL = "https://github.com/aetheria-by/aetheria/releases/download/13.8.115/"

        /** Pasta do cache dentro do armazenamento interno do app. */
        private const val MUSIC_DIR = "music"

        /** Prefetch já disparado neste processo (uma só vez por lançamento). */
        private val prefetchStarted = AtomicBoolean(false)
    }
}
