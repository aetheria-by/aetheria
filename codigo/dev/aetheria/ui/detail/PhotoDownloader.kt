package dev.aetheria.ui.detail

import android.content.Context
import android.util.Log
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import dev.aetheria.BuildConfig
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread
import org.json.JSONArray

/**
 * URL base única dos downloads das fotos.
 *
 * Decisão de hospedagem (2026-12-10): igual à música — as fotos são
 * assets da release 13.8.115 existente (onde a música já está), sem
 * criar release nova; o app baixa cada foto uma vez na primeira
 * abertura e guarda-a no aparelho. Se a base mudar, basta pôr aqui a
 * nova URL — com barra no fim — sem mais nenhuma alteração de código.
 *
 * O formato esperado é o mesmo da música ([AmbientSoundPlayer.MUSIC_BASE_URL]):
 * um ficheiro por foto, com o nome exacto do manifesto
 * (`assets/photos/manifest.json`, campo `file`), servido por HTTP
 * directo — por exemplo, os assets de uma release no GitHub.
 */
internal const val PHOTOS_BASE_URL = "https://github.com/aetheria-by/aetheria/releases/download/13.8.115/"

/** Pasta das fotos guardadas, dentro do armazenamento interno do app. */
internal const val PHOTOS_DIR = "photos"

/**
 * Estado partilhado do download das fotos, legível pela UI (ver
 * [dev.aetheria.ui.SkyChartScreen]): a versão muda sempre que uma foto
 * é guardada (ou o manifesto é lido), para as fichas abertas
 * voltarem a tentar carregar a foto; [complete] diz se o pacote está
 * todo guardado. Escrito só pelo [PhotoDownloader], em segundo plano.
 */
internal object PhotoDownloads {
    private val _version = mutableStateOf(0)
    val version: State<Int> get() = _version

    /**
     * Atomically advances [version]. Bumps arrive from the parallel
     * download pool: a plain `_version.value++` is a read-modify-write
     * two threads can interleave, losing an increment — and a lost
     * bump is a photo that arrived without open details re-checking.
     * The lock also keeps the published values monotonic (an
     * AtomicInteger alone could still publish out of order).
     */
    internal fun bumpVersion() {
        synchronized(this) { _version.value++ }
    }

    private val _complete = mutableStateOf(false)
    val complete: State<Boolean> get() = _complete
    internal fun setComplete(value: Boolean) {
        _complete.value = value
    }

    /** Manifesto (`file` → `sizeBytes`), lido de `assets/photos/manifest.json`. */
    @Volatile
    private var manifestSizes: Map<String, Long>? = null

    internal fun setManifestSizes(map: Map<String, Long>) {
        manifestSizes = map
    }

    /** Tamanho esperado de [fileName] no manifesto, ou null quando o manifesto ainda não foi lido. */
    internal fun expectedSize(fileName: String): Long? = manifestSizes?.get(fileName)

    /**
     * A cópia guardada de [fileName] em `filesDir/photos/`, ou null
     * quando não há nenhuma — ou quando a que há tem o tamanho errado
     * (ficheiro truncado ou trocado: não conta como guardada e o
     * próximo pré-download volta a baixá-la). Sem manifesto carregado
     * só se verifica a existência e o tamanho maior que zero.
     */
    fun downloadedFile(context: Context, fileName: String): File? {
        val file = File(File(context.applicationContext.filesDir, PHOTOS_DIR), fileName)
        if (!file.exists() || file.length() <= 0) return null
        val expected = expectedSize(fileName)
        if (expected != null && file.length() != expected) return null
        return file
    }

    /**
     * Verdadeiro quando [assetPath] é uma foto que o download devia
     * trazer mas que ainda não está guardada — o caso em que a ficha
     * mostra o espaço reservado em vez da foto. Falso quando não há
     * download configurado ([PHOTOS_BASE_URL], assets da 13.8.115), quando o
     * pacote já está completo, quando a foto já está guardada, ou
     * quando o caminho não é uma foto do manifesto (por exemplo, os
     * ficheiros que não fazem parte do pacote e ficam embutidos).
     */
    fun isPhotoPending(context: Context, assetPath: String): Boolean {
        if (PHOTOS_BASE_URL.isBlank()) return false
        if (complete.value) return false
        val fileName = assetPath.removePrefix("photos/")
        if (fileName == assetPath) return false
        if (expectedSize(fileName) == null) return false
        return downloadedFile(context, fileName) == null
    }
}

/**
 * Fotos na primeira abertura (13.8.119): o mesmo desenho da música
 * ambiente ([AmbientSoundPlayer]) — nada embutido a descarregar, tudo
 * guardado no aparelho — aplicado às 218 fotos reais do app
 * (`assets/photos/`, 58,7 MB no total, listadas em `manifest.json`
 * com o tamanho exacto de cada ficheiro).
 *
 * NADA é embutido no APK a longo prazo: no lançamento do app, as
 * fotos são baixadas UMA VEZ SÓ ([prefetch]) de [PHOTOS_BASE_URL] +
 * nome do ficheiro e guardadas no armazenamento interno do app
 * (`filesDir/photos/`), para quando o usuário abrir uma ficha a foto
 * já estar guardada e aparecer logo. Nas aberturas seguintes as
 * fichas usam os ficheiros locais, inclusive offline. Cada foto só é
 * considerada pronta se o ficheiro existir com o tamanho exacto do
 * manifesto e o cabeçalho de imagem válido (JPEG ou PNG); um ficheiro
 * truncado ou uma página de erro guardada por engano não conta como
 * pronto. O download usa um ficheiro temporário próprio por thread
 * (`.part-<id>`) e só depois renomeia, para um download interrompido
 * nunca parecer pronto — e a próxima abertura retoma do ponto onde
 * ficou, baixando só as que faltam.
 *
 * Sem rede, nada é baixado; uma falha transitória não bloqueia novas
 * tentativas no mesmo processo — [retryPrefetch] recomeça o
 * pré-download e o próximo lançamento tenta de novo. O download nunca
 * bloqueia a abertura: corre numa thread própria e qualquer falha é
 * engolida com log — o app continua a funcionar sem as fotos.
 *
 * O manifesto (`assets/photos/manifest.json`, 69 KB) continua
 * embutido de propósito: é a lista do que baixar (ficheiro +
 * tamanho) e a fonte dos créditos das fotos — metadados, não fotos.
 * As fotos embutidas em `assets/photos/` ficam como reserva enquanto
 * a migração não estiver completa (ver `loadAssetPhotoBitmap`): o
 * carregamento procura primeiro o ficheiro guardado e só depois o
 * embutido. Só quando o download estiver confirmado a funcionar é
 * que as fotos embutidas podem sair do APK — e aí o APK encolhe dos
 * ~73 MB actuais para ~15 MB.
 */
internal class PhotoDownloader(context: Context) {

    private val appContext = context.applicationContext
    private val photosDir = File(appContext.filesDir, PHOTOS_DIR)

    /** Trava da guarda final do download: só a verificação final + renomeação correm com ela. */
    private val downloadLock = Any()

    /**
     * Pré-baixa as fotos em segundo plano, sem bloquear nada: chamado
     * uma vez no lançamento do app (ver WeatherApp), como o
     * pré-download da música. Uma só vez por processo enquanto a
     * tentativa anterior não falhar; sem rede, falha em silêncio com
     * log e a trava é libertada, para uma nova tentativa no mesmo
     * processo ([retryPrefetch]) ou no próximo lançamento. Nunca
     * bloqueia a UI: corre numa thread própria.
     */
    fun prefetch() {
        if (!prefetchStarted.compareAndSet(false, true)) return
        thread(start = true, isDaemon = true, name = "photo-prefetch") {
            val ok = runCatching { ensureAllReady() }.getOrDefault(false)
            if (ok) {
                Log.i(TAG, "pré-download das fotos concluído")
            } else {
                // Falha transitória (sem rede, manifesto ilegível):
                // liberta a trava para uma nova tentativa no mesmo
                // processo. Os downloads continuam seguros se duas
                // tentativas alguma vez se cruzarem (`.part` próprio
                // por thread + guarda final com trava).
                prefetchStarted.set(false)
                Log.w(TAG, "pré-download das fotos incompleto; tenta de novo com retryPrefetch() ou no próximo lançamento")
            }
        }
    }

    /**
     * Tenta o pré-download de novo no mesmo processo — para chamar
     * quando a rede voltar, depois de uma falha transitória no
     * lançamento. Chamado pelo NetworkCallback em WeatherApp quando a
     * rede volta. É só [prefetch]: a trava já foi libertada pela
     * tentativa falhada, e se um pré-download estiver a correr (ou já
     * tiver concluído) o CAS em [prefetch] barra a segunda tentativa.
     * O `prefetchStarted.set(false)` que aqui estava derrotava essa
     * guarda: o onAvailable do callback dispara ao registar, com rede,
     * e corria contra o prefetch do lançamento — dois pré-downloads a
     * baixar as mesmas fotos em paralelo, a dobrar os dados gastos.
     */
    fun retryPrefetch() {
        prefetch()
    }

    /**
     * Garante as fotos do manifesto guardadas em [photosDir]: as que
     * já estão lá (tamanho exacto do manifesto + cabeçalho de imagem)
     * são reaproveitadas; as que faltam são baixadas. Uma falha não
     * interrompe as outras — o progresso acumula para a próxima
     * tentativa. Devolve `false` se ao fim alguma foto continuar a
     * faltar. Com a URL base por decidir não há nada para baixar e
     * devolve `true` (não é falha; as fotos continuam embutidas).
     */
    private fun ensureAllReady(): Boolean {
        if (PHOTOS_BASE_URL.isBlank()) {
            Log.i(TAG, "URL base das fotos por definir (pendente de decisão); fotos continuam embutidas no APK")
            return true
        }
        val entries = loadManifest() ?: run {
            Log.w(TAG, "não consegui ler o manifesto das fotos (assets/photos/manifest.json)")
            return false
        }
        PhotoDownloads.setManifestSizes(entries)
        // As fichas abertas passam a saber que há fotos para baixar.
        PhotoDownloads.bumpVersion()
        runCatching { if (!photosDir.exists()) photosDir.mkdirs() }
        // Restos de downloads interrompidos (o processo morreu a meio):
        // um `.part-*` com mais de uma hora já não é de um download
        // activo — um download a correr escreve no seu `.part` com a
        // data actual, e dois pré-downloads em paralelo usam `.part`
        // diferentes — e nada apagava estes restos de outra forma. Sem
        // isto, cada morte a meio do download deixava lixo em
        // `filesDir/photos/` para sempre.
        runCatching {
            val staleBefore = System.currentTimeMillis() - STALE_PART_MAX_AGE_MS
            photosDir.listFiles()?.forEach { file ->
                if (file.name.contains(".part-") && file.lastModified() < staleBefore) {
                    runCatching { file.delete() }
                }
            }
        }
        // Espaço em disco: sem espaço para as fotos em falta, nem
        // vale a pena começar — cada download falhava a meio, gastava
        // dados e enchia o disco com o `.part` até falhar. O estado
        // continua consistente sem isto (o `.part` é apagado e a foto
        // volta a ser tentada), mas o pré-download desiste logo e
        // tenta de novo no próximo lançamento ou quando a rede voltar
        // — e, espera-se, houver espaço. `usableSpace` a zero é espaço
        // desconhecido, não falta de espaço: nesse caso tenta na mesma
        // e cada falha é tratada como antes.
        val missingBytes = entries.entries.sumOf { (fileName, sizeBytes) ->
            if (isPhotoReady(fileName, sizeBytes)) 0L else sizeBytes
        }
        if (missingBytes > 0) {
            val usable = runCatching { photosDir.usableSpace }.getOrDefault(0L)
            if (usable > 0 && usable <= missingBytes + DISK_SPACE_MARGIN_BYTES) {
                Log.w(TAG, "sem espaço em disco para as fotos em falta ($missingBytes bytes, $usable livres); tenta de novo mais tarde")
                return false
            }
        }
        // As fotos em falta baixam em paralelo (várias ligações ao
        // mesmo tempo): uma a uma, numa só thread, as 217 fotos
        // demoravam tanto que o usuário abria uma ficha e a foto ainda
        // não estava lá ("A baixar a foto…" parado). Em paralelo o
        // pacote completo chega depressa na primeira abertura.
        val missing = entries.filter { (fileName, sizeBytes) -> !isPhotoReady(fileName, sizeBytes) }
        if (missing.isEmpty()) {
            PhotoDownloads.setComplete(true)
            return true
        }
        val allOk = AtomicBoolean(true)
        val pool = Executors.newFixedThreadPool(PARALLEL_DOWNLOADS)
        try {
            val futures = missing.map { (fileName, sizeBytes) ->
                pool.submit {
                    if (!downloadPhoto(fileName, sizeBytes)) {
                        allOk.set(false)
                    } else {
                        // A foto chegou: as fichas abertas voltam a tentar
                        // carregá-la e passam a mostrá-la (ver rememberAssetPhoto).
                        PhotoDownloads.bumpVersion()
                    }
                }
            }
            futures.forEach { runCatching { it.get() } }
        } finally {
            pool.shutdown()
        }
        val ok = allOk.get()
        PhotoDownloads.setComplete(ok)
        return ok
    }

    /**
     * Lê o manifesto embutido (`assets/photos/manifest.json`): o nome
     * de cada foto e o seu tamanho exacto em bytes. Null quando o
     * manifesto não pode ser lido ou analisado.
     */
    private fun loadManifest(): Map<String, Long>? = runCatching {
        val json = appContext.assets.open("photos/manifest.json").bufferedReader().readText()
        val map = mutableMapOf<String, Long>()
        val arr = JSONArray(json)
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            // Plain file names only: a manifest entry with a path
            // separator or ".." must never write outside photosDir.
            val file = obj.optString("file").takeIf {
                it.isNotEmpty() && '/' !in it && '\\' !in it && ".." !in it
            } ?: continue
            val size = obj.optLong("sizeBytes", -1)
            if (size > 0) map[file] = size
        }
        map.takeIf { it.isNotEmpty() }
    }.onFailure { Log.w(TAG, "não consegui ler o manifesto das fotos", it) }.getOrNull()

    /**
     * Se a foto já está guardada e intacta: tamanho exacto do
     * manifesto e cabeçalho de imagem válido. Um download truncado ou
     * uma página de erro guardada por engano nunca conta como pronta.
     */
    private fun isPhotoReady(fileName: String, sizeBytes: Long): Boolean {
        val file = File(photosDir, fileName)
        if (!file.exists() || file.length() != sizeBytes) return false
        return hasImageHeader(file)
    }

    /** Os primeiros bytes de um JPEG (`FF D8 FF`) ou de um PNG (`89 50 4E 47`); uma página de erro guardada não é nenhum dos dois. */
    private fun hasImageHeader(file: File): Boolean = runCatching {
        FileInputStream(file).use { input ->
            val header = ByteArray(4)
            if (input.read(header) != header.size) return@runCatching false
            val isJpeg = header[0] == 0xFF.toByte() && header[1] == 0xD8.toByte() && header[2] == 0xFF.toByte()
            val isPng = header[0] == 0x89.toByte() && header[1] == 0x50.toByte() &&
                header[2] == 0x4E.toByte() && header[3] == 0x47.toByte()
            isJpeg || isPng
        }
    }.getOrDefault(false)

    /**
     * Baixa uma foto para um ficheiro temporário próprio desta thread
     * e só a renomeia para o nome final se o download terminar
     * completo: tamanho igual ao do manifesto (e ao Content-Length,
     * quando vier) e cabeçalho de imagem válido. Devolve `false` em
     * qualquer falha (rede, HTTP, ficheiro vazio, truncado ou sem
     * cabeçalho de imagem).
     *
     * A rede corre fora da trava [downloadLock]: dois pré-downloads em
     * paralelo já não se bloqueiam um ao outro — cada um escreve o
     * seu `.part-<id>` e só a verificação final + renomeação corre
     * com a trava, para dois downloads da mesma foto não guardarem ao
     * mesmo tempo.
     */
    private fun downloadPhoto(fileName: String, sizeBytes: Long): Boolean {
        val target = File(photosDir, fileName)
        if (isPhotoReady(fileName, sizeBytes)) return true
        val tmp = File(photosDir, fileName + ".part-" + Thread.currentThread().id)
        var contentLength = -1L
        val downloaded = runCatching {
            // Redirects are followed by hand, validating every hop
            // against the same GitHub allowlist as the updater:
            // instanceFollowRedirects would happily leave the allowed
            // hosts for wherever a Location header pointed.
            var url = PHOTOS_BASE_URL + fileName
            var hops = 0
            var done = false
            while (!done) {
                if (!isAllowedPhotoUrl(url)) {
                    Log.w(TAG, "download $fileName: URL fora da lista permitida")
                    return@runCatching false
                }
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    instanceFollowRedirects = false
                    setRequestProperty("User-Agent", "Aetheria/${BuildConfig.VERSION_NAME}")
                }
                try {
                    conn.connect()
                    when {
                        conn.responseCode in 300..399 -> {
                            val location = conn.getHeaderField("Location")
                            if (location.isNullOrBlank() || ++hops > 5) {
                                Log.w(TAG, "download $fileName: redirecionamento inválido")
                                return@runCatching false
                            }
                            url = URL(URL(url), location).toString()
                        }
                        conn.responseCode == HttpURLConnection.HTTP_OK -> {
                            contentLength = conn.contentLengthLong
                            conn.inputStream.use { input ->
                                FileOutputStream(tmp).use { output ->
                                    // Stop at the manifest size: a body that keeps
                                    // coming past it is not this photo, and writing
                                    // it all only filled the disk before the size
                                    // check below could reject it.
                                    val buffer = ByteArray(16 * 1024)
                                    var copied = 0L
                                    while (true) {
                                        val read = input.read(buffer)
                                        if (read < 0) break
                                        copied += read
                                        if (copied > sizeBytes) throw java.io.IOException("photo larger than manifest")
                                        output.write(buffer, 0, read)
                                    }
                                }
                            }
                            done = true
                        }
                        else -> {
                            Log.w(TAG, "download $fileName: HTTP ${conn.responseCode}")
                            return@runCatching false
                        }
                    }
                } finally {
                    conn.disconnect()
                }
            }
            true
        }.onFailure { Log.w(TAG, "não consegui baixar $fileName", it) }.getOrDefault(false)
        if (!downloaded) {
            runCatching { tmp.delete() }
            return false
        }
        synchronized(downloadLock) {
            // A outra thread pode já ter guardado esta foto enquanto
            // esta descarregava.
            if (isPhotoReady(fileName, sizeBytes)) {
                runCatching { tmp.delete() }
                return true
            }
            if (contentLength > 0 && tmp.length() != contentLength) {
                Log.w(TAG, "download $fileName: incompleto (${tmp.length()} de $contentLength bytes)")
                runCatching { tmp.delete() }
                return false
            }
            if (tmp.length() != sizeBytes) {
                Log.w(TAG, "download $fileName: tamanho inesperado (${tmp.length()} bytes, esperava $sizeBytes)")
                runCatching { tmp.delete() }
                return false
            }
            if (!hasImageHeader(tmp)) {
                Log.w(TAG, "download $fileName: sem cabeçalho de imagem (não é foto)")
                runCatching { tmp.delete() }
                return false
            }
            if (!tmp.renameTo(target)) {
                Log.w(TAG, "download $fileName: não consegui guardar o ficheiro")
                runCatching { tmp.delete() }
                return false
            }
            Log.i(TAG, "baixada $fileName (${target.length()} bytes)")
            return true
        }
    }

    private companion object {
        const val TAG = "PhotoDownloads"

        /** Hosts a photo (and every redirect hop) may come from — the updater's list. */
        private val ALLOWED_HOSTS = setOf(
            "github.com",
            "api.github.com",
            "objects.githubusercontent.com",
            "release-assets.githubusercontent.com",
        )

        /** True only for an https URL on an allowed GitHub host, with no userinfo and no odd port. */
        private fun isAllowedPhotoUrl(url: String): Boolean {
            val parsed = runCatching { URL(url) }.getOrNull() ?: return false
            return parsed.protocol == "https" &&
                parsed.host.lowercase() in ALLOWED_HOSTS &&
                parsed.userInfo == null &&
                (parsed.port == -1 || parsed.port == 443)
        }

        /** Prefetch já disparado neste processo (uma só vez por lançamento). */
        private val prefetchStarted = AtomicBoolean(false)

        /** Downloads em paralelo no pré-download: uma só ligação era lenta demais para as 217 fotos. */
        private const val PARALLEL_DOWNLOADS = 6

        /** Margem de segurança da verificação de espaço em disco (1 MB). */
        private const val DISK_SPACE_MARGIN_BYTES = 1_048_576L

        /** Um `.part-*` mais velho do que isto (1 h) é resto de um download morto, não um download activo. */
        private const val STALE_PART_MAX_AGE_MS = 3_600_000L
    }
}
