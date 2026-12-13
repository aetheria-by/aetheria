package dev.aetheria.ui
import dev.aetheria.ui.effects.touchPhysics
import androidx.compose.runtime.produceState

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.MediaRecorder
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import dev.aetheria.R
import dev.aetheria.data.Diary
import dev.aetheria.data.DiaryExport
import dev.aetheria.data.Forecast
import dev.aetheria.data.ForecastRepo
import dev.aetheria.data.Prefs
import dev.aetheria.data.SkyMemory
import dev.aetheria.ui.components.AppCard
import dev.aetheria.ui.components.glassBorderColor
import dev.aetheria.ui.components.glassBorderOr
import dev.aetheria.ui.components.glassBorderStroke
import dev.aetheria.ui.components.glassOr
import dev.aetheria.ui.components.liquidGlassActive
import dev.aetheria.ui.detail.Gap
import dev.aetheria.ui.components.TopCircleButtonSize
import dev.aetheria.ui.components.TopCircleIconSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * MediaRecorder/MediaPlayer holder for one diary entry. Every call is
 * failure-safe: a denied mic, a busy recorder or a broken file just does
 * nothing, never crashes.
 *
 * Recording goes to a ".tmp" file first and is only moved to the entry's
 * audio file when stopped, so a failed re-record keeps the old audio.
 */
private class DiaryAudio {
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var recordTarget: File? = null
    private var recordTemp: File? = null

    @Suppress("DEPRECATION") // MediaRecorder(context) needs API 31; the app supports API 24.
    fun startRecording(file: File): Boolean = runCatching {
        stopPlaying()
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, file.name + ".tmp")
        recorder = MediaRecorder().apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setOutputFile(tmp.absolutePath)
            prepare()
            start()
        }
        recordTarget = file
        recordTemp = tmp
        true
    }.getOrDefault(false)

    /** Stop recording; true when a usable audio file was produced. */
    fun stopRecording(): Boolean {
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        val tmp = recordTemp
        val target = recordTarget
        recordTemp = null
        recordTarget = null
        if (tmp != null && tmp.exists() && tmp.length() > 0 && target != null) {
            target.delete()
            tmp.renameTo(target)
            return true
        }
        tmp?.delete()
        return false
    }

    fun startPlaying(file: File, onDone: () -> Unit): Boolean = runCatching {
        stopPlaying()
        player = MediaPlayer().apply {
            setDataSource(file.absolutePath)
            setOnCompletionListener { onDone() }
            prepare()
            start()
        }
        true
    }.getOrDefault(false)

    fun stopPlaying() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
    }

    fun release() {
        stopRecording()
        stopPlaying()
    }
}

/** Decode a diary photo file downsampled to about [targetPx] on its long side. */
private fun decodeDiaryBitmap(file: File, targetPx: Int): ImageBitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > targetPx || bounds.outHeight / sample > targetPx) sample *= 2
    BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
        ?.asImageBitmap()
}.getOrNull()


/**
 * A diary photo decoded off the main thread: decoding in remember ran
 * on the UI thread for every thumbnail that scrolled into view (and
 * for the 1600 px viewer), which is exactly where the list stutters.
 * The first value says whether decoding has finished, so a photo that
 * is still loading shows the plain placeholder instead of flashing
 * the broken-image icon.
 */
@Composable
private fun rememberDiaryBitmap(file: File, targetPx: Int): Pair<Boolean, ImageBitmap?> {
    val state by produceState<Pair<Boolean, ImageBitmap?>>(
        initialValue = false to null,
        file.absolutePath, file.lastModified(), targetPx,
    ) {
        value = true to withContext(Dispatchers.IO) { decodeDiaryBitmap(file, targetPx) }
    }
    return state
}

/** Square thumbnail of a diary photo; a broken-image placeholder when the file is gone. */
@Composable
private fun DiaryThumb(file: File, size: Dp, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val (decoded, bitmap) = rememberDiaryBitmap(file, (size.value * 3).toInt().coerceAtLeast(1))
    Box(
        modifier = modifier.size(size)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(bitmap, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else if (decoded) {
            Icon(Icons.Rounded.BrokenImage, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Observation diary: what the user saw, with date, place and notes.
 * Stored on the device only (SharedPreferences + private files), no account, no cloud.
 * Each entry can also hold one audio note (AAC .m4a, recorded in the app) and
 * photos from the camera or the gallery (copies in private storage).
 */
@Composable
fun DiaryScreen(forecast: Forecast, onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { Prefs(context) }
    val zone = forecast.zone
    // Fmt for the export message time (12/24 h setting). Keyed on the
    // settings VALUE (like every other screen's remember(settings, zone)):
    // keying on the Prefs object froze the format at first composition,
    // so toggling 12/24 h left the export message on the old format
    // until the screen was recreated. Collected as state, so a change
    // recomposes here too.
    val diarySettings by prefs.settings.collectAsState()
    val fmt = remember(diarySettings, zone) { Fmt(diarySettings, zone) }
    // "Hoje" for the form's date label, refreshed once a minute: the
    // label used LocalDate.now(zone) at composition time, so a form left
    // open across midnight kept showing yesterday while the save (which
    // reads the clock at tap time) stamped today. The save was already
    // right; only the label drifted.
    var today by remember(zone) { mutableStateOf(LocalDate.now(zone)) }
    LaunchedEffect(zone) {
        while (true) {
            delay(60_000)
            today = LocalDate.now(zone)
        }
    }
    var entries by remember { mutableStateOf(Diary.load(context)) }
    // The open form survives rotation (its fields below are already
    // rememberSaveable): without this, rotating with a draft open closed
    // the form, and reopening it wiped the draft.
    var showForm by rememberSaveable { mutableStateOf(false) }
    // Editing: the id of the saved entry being edited (null = new entry).
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var dateOffset by rememberSaveable { mutableIntStateOf(0) }
    var place by rememberSaveable { mutableStateOf(ForecastRepo.resolve(context, "auto")?.name ?: "") }
    var notes by rememberSaveable { mutableStateOf("") }
    // Media of the open form. formId is the id the entry will be saved with
    // (the entry id when editing, a fresh id when creating), so audio/photo
    // files are named after it before the entry is saved.
    var formId by rememberSaveable { mutableLongStateOf(0L) }
    var formAudio by rememberSaveable { mutableStateOf<String?>(null) }
    var formPhotos by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    // Media of the saved entry being edited, before this edit session
    // touched it — so cancelling the edit can tell added media (delete
    // it, it was never saved) from removed media (keep it, the saved
    // entry still references it).
    var editOrigPhotos by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    var editOrigAudio by rememberSaveable { mutableStateOf<String?>(null) }
    // Media of the saved entry removed during this edit: only deleted
    // from disk when the edit is saved, never on cancel.
    var pendingDeletePhotos by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    var pendingDeleteAudio by rememberSaveable { mutableStateOf<String?>(null) }
    // Re-recording over the saved audio would destroy it even if the edit
    // is then cancelled: the original is backed up to "<name>.bak" first.
    var audioBackup by rememberSaveable { mutableStateOf(false) }
    // 13.8.1 (G4): entry type, object, duration and cause of a "Quase".
    var formKind by rememberSaveable { mutableStateOf(Diary.KIND_OBSERVED) }
    var formObject by rememberSaveable { mutableStateOf("") }
    var formDuration by rememberSaveable { mutableStateOf("") }
    var formCause by rememberSaveable { mutableStateOf("") }
    // 13.8.1 (M1): export/import result shown under the header.
    var exportImportMessage by rememberSaveable { mutableStateOf<String?>(null) }
    // Overflow menu (export/import) open state.
    var showMenu by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    // Photo file name shown full-size in a dialog (null = no viewer open).
    var viewerPhoto by rememberSaveable { mutableStateOf<String?>(null) }
    val audio = remember { DiaryAudio() }
    // Export/import can base64-encode every photo and audio file: that is
    // disk + CPU work for the whole diary, so it runs off the main thread.
    val ioScope = rememberCoroutineScope()
    // Stop any playback/recording when leaving the screen.
    DisposableEffect(Unit) { onDispose { audio.release() } }
    // Orphaned "<id>.m4a.bak" backups (process died mid re-record, before
    // save/cancel) and "<id>.m4a.tmp" recording temps (process died
    // mid-recording) are deleted on opening the diary — but only when no
    // saved entry references that audio and it is not the entry being
    // edited; a .bak of a saved entry may be its only audio copy, and a
    // .tmp whose live file is missing may be the only audio copy left
    // (died between deleting the live file and renaming the .tmp over it).
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            Diary.deleteOrphanAudioBackups(context, editingId)
            Diary.deleteOrphanAudioTemps(context, editingId)
        }
    }

    fun reload() { entries = Diary.load(context) }

    // EH (2026-12-10): a failed stop (e.g. a tap too short for the recorder
    // to produce data — MediaRecorder.stop() throws) leaves the previous
    // audio file untouched on disk: stopRecording only deletes it on
    // success. Nulling the reference here silently lost the entry's saved
    // audio note on the next save, leaving the intact file orphaned (the
    // orphan sweep only cleans .bak/.tmp, never a live .m4a). Restore the
    // reference when the file is still there; clear it only when no audio
    // file exists at all (a failed first take). When the old audio was
    // already removed in this edit (pendingDeleteAudio), there is nothing
    // to restore — the file still on disk is deleted on save.
    fun restoreAudioAfterFailedStop() {
        formAudio = if (pendingDeleteAudio != null) null
        else {
            val file = Diary.audioFile(context, formId)
            if (file.exists()) file.name else null
        }
    }

    fun stopMedia() {
        if (isRecording) {
            if (!audio.stopRecording()) restoreAudioAfterFailedStop()
            isRecording = false
        }
        if (isPlaying) {
            audio.stopPlaying()
            isPlaying = false
        }
    }

    // A new entry's audio/photos are written to private storage as soon as
    // they are recorded/taken, before the entry is saved. Discarding the
    // form must delete them, or they stay on disk forever under a formId
    // that will never be saved. A saved entry being edited keeps its files:
    // they belong to the entry, not to the draft — so a cancelled edit
    // only deletes media added during the edit (never saved), keeps media
    // removed during the edit (the saved entry still references it), and
    // restores a re-recorded audio from its backup.
    fun discardUnsavedMedia() {
        if (editingId != null) {
            if (audioBackup) {
                val file = Diary.audioFile(context, formId)
                val bak = File(file.parentFile, file.name + ".bak")
                if (bak.exists()) {
                    file.delete()
                    bak.renameTo(file)
                }
                audioBackup = false
            }
            formPhotos.filter { it !in editOrigPhotos }
                .forEach { Diary.photoFileFor(context, it).delete() }
            val audio = formAudio
            if (audio != null && audio != editOrigAudio) {
                Diary.audioFileFor(context, audio).delete()
            }
            return
        }
        formAudio?.let { Diary.audioFileFor(context, it).delete() }
        formPhotos.forEach { Diary.photoFileFor(context, it).delete() }
    }

    fun closeForm() {
        stopMedia()
        discardUnsavedMedia()
        showForm = false
        editingId = null
        formAudio = null
        formPhotos = emptyList()
        formKind = Diary.KIND_OBSERVED
        formObject = ""
        formDuration = ""
        formCause = ""
        editOrigPhotos = emptyList()
        editOrigAudio = null
        pendingDeletePhotos = emptyList()
        pendingDeleteAudio = null
        audioBackup = false
    }

    // Back (system gesture/button or the header arrow — both bypass the
    // FAB "Cancelar") must close the form first, not leave the screen:
    // leaving with a draft open skipped discardUnsavedMedia, so photos
    // taken / gallery copies / a recording (promoted to a live .m4a by
    // the onDispose release) stayed on disk forever under a formId that
    // would never be saved — no sweep ever cleans live .m4a files or
    // orphan photos. With the form open, back closes the form (and
    // discards its media, exactly like "Cancelar"); with no form open
    // the handler is disabled and back leaves the screen as before.
    BackHandler(enabled = showForm) { closeForm() }

    // 13.8.1 (M1): the user chooses where the single diary file goes / comes from.
    // Building the export JSON reads and base64-encodes every audio/photo
    // file, and importing reads and decodes the whole file — both run on
    // Dispatchers.IO, so a diary with photos never blocks the UI thread.
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(DiaryExport.MIME_TYPE)) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        ioScope.launch {
            exportImportMessage = withContext(Dispatchers.IO) {
                runCatching {
                    val json = DiaryExport.buildJson(context)
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toString().toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("ficheiro")
                    val n = json.optJSONArray("entries")?.length() ?: 0
                    val a = json.optInt("audioCount", 0)
                    val p = json.optInt("photoCount", 0)
                    // The time follows the 12/24 h setting like everywhere
                    // else (Fmt.time), not a hardcoded 24 h pattern.
                    val exportedAt = json.optLong("exportedAt", 0L)
                    val dateText = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
                        .format(java.time.Instant.ofEpochMilli(exportedAt).atZone(zone))
                    val whenText = "$dateText ${fmt.time(exportedAt / 1000)}"
                    context.getString(R.string.a5diary_exported, n, a, p, whenText)
                }.getOrElse { context.getString(R.string.a5diary_export_failed) }
            }
            reload()
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        ioScope.launch {
            val report = withContext(Dispatchers.IO) { DiaryExport.importFrom(context, uri) }
            exportImportMessage = if (report.error != null) {
                context.getString(R.string.a5diary_import_failed, report.error)
            } else {
                buildString {
                    append(context.getString(R.string.a5diary_imported, report.imported))
                    if (report.skippedExisting > 0) append(context.getString(R.string.a5diary_imported_existing, report.skippedExisting))
                    if (report.skippedDamaged > 0) append(context.getString(R.string.a5diary_imported_damaged, report.skippedDamaged))
                    if (report.conflictsKeptDevice > 0) append(context.getString(R.string.a5diary_imported_conflicts, report.conflictsKeptDevice))
                    if (report.missingAttachments.isNotEmpty()) append(context.getString(R.string.a5diary_imported_missing, report.missingAttachments.joinToString(", ")))
                    if (report.imported == 0 && report.skippedExisting > 0) append(context.getString(R.string.a5diary_imported_none_new))
                }
            }
            reload()
        }
    }

    /** Open the form pre-filled with a saved entry, to edit it. */
    fun openForEdit(e: Diary.Entry) {
        // Tapping an entry while a new, unsaved form is open discards that
        // draft (and its media files); an entry being edited keeps its files.
        stopMedia()
        discardUnsavedMedia()
        val today = LocalDate.now(zone)
        val entryDate = Instant.ofEpochSecond(e.date).atZone(zone).toLocalDate()
        editingId = e.id
        dateOffset = java.time.temporal.ChronoUnit.DAYS.between(today, entryDate).toInt()
        place = e.place
        notes = e.notes
        formId = e.id
        formAudio = e.audio
        formPhotos = e.photos
        formKind = e.kind
        formObject = e.objectName
        formDuration = if (e.durationMin > 0) e.durationMin.toString() else ""
        formCause = e.cause
        editOrigPhotos = e.photos
        editOrigAudio = e.audio
        pendingDeletePhotos = emptyList()
        pendingDeleteAudio = null
        audioBackup = false
        showForm = true
    }

    /** Open a blank form for a new entry. */
    fun openForNew() {
        // Same as openForEdit: a new, unsaved form open underneath is
        // discarded, media files included, instead of orphaned on disk.
        stopMedia()
        discardUnsavedMedia()
        editingId = null
        dateOffset = 0
        // O lugar selecionado no app, não a posição do aparelho nem o
        // primeiro guardado.
        place = ForecastRepo.resolve(context, "auto")?.name ?: ""
        notes = ""
        formId = System.currentTimeMillis()
        formAudio = null
        formPhotos = emptyList()
        formKind = Diary.KIND_OBSERVED
        formObject = ""
        formDuration = ""
        formCause = ""
        editOrigPhotos = emptyList()
        editOrigAudio = null
        pendingDeletePhotos = emptyList()
        pendingDeleteAudio = null
        audioBackup = false
        showForm = true
    }

    fun startRecording() {
        if (isPlaying) {
            audio.stopPlaying()
            isPlaying = false
        }
        val file = Diary.audioFile(context, formId)
        // Re-recording over the saved audio of the entry being edited would
        // destroy it even if the edit is then cancelled: back it up first.
        // (For a new entry there is nothing saved to lose.)
        if (editingId != null && !audioBackup && file.exists()) {
            runCatching {
                file.copyTo(File(file.parentFile, file.name + ".bak"), overwrite = true)
            }.onSuccess { audioBackup = true }
        }
        if (audio.startRecording(file)) {
            formAudio = file.name
            // The new take replaces the old audio, so a pending deletion of
            // the old file no longer applies (the file now holds the new take).
            pendingDeleteAudio = null
            isRecording = true
        }
        // If recording fails (mic busy, ...), the entry just stays without audio.
    }

    // Microphone permission is asked only when the user taps record; denying
    // it just means no recording, never a crash.
    val audioPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startRecording()
    }

    fun toggleRecord() {
        if (isRecording) {
            if (!audio.stopRecording()) restoreAudioAfterFailedStop()
            isRecording = false
            return
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startRecording()
        } else {
            audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun togglePlay() {
        if (isPlaying) {
            audio.stopPlaying()
            isPlaying = false
            return
        }
        val name = formAudio ?: return
        val file = Diary.audioFileFor(context, name)
        if (!file.exists()) return
        if (isRecording) {
            if (!audio.stopRecording()) restoreAudioAfterFailedStop()
            isRecording = false
        }
        if (audio.startPlaying(file) { isPlaying = false }) isPlaying = true
    }

    fun removeAudio() {
        stopMedia()
        val name = formAudio
        if (name != null) {
            if (editingId != null && name == editOrigAudio) {
                // Saved audio of the entry being edited: only delete it on
                // save — cancelling the edit must keep it.
                pendingDeleteAudio = name
            } else {
                Diary.audioFileFor(context, name).delete()
            }
        }
        formAudio = null
    }

    fun removePhoto(name: String) {
        if (editingId != null && name in editOrigPhotos) {
            // Photo of the saved entry: only delete it on save — cancelling
            // the edit must keep it.
            pendingDeletePhotos = pendingDeletePhotos + name
        } else {
            Diary.photoFileFor(context, name).delete()
        }
        formPhotos = formPhotos - name
        if (viewerPhoto == name) viewerPhoto = null
    }

    // Camera: TakePicture writes straight into our private file, so no
    // CAMERA runtime permission is needed here (the camera app does the
    // capture). A failed/cancelled capture deletes the empty file.
    // rememberSaveable: the camera app can rotate the phone while open, and
    // losing the pending name would orphan the photo file and drop it
    // from the form when the result came back.
    var pendingPhotoName by rememberSaveable { mutableStateOf<String?>(null) }
    val takePictureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val name = pendingPhotoName
        pendingPhotoName = null
        if (ok && name != null) {
            formPhotos = formPhotos + name
        } else if (name != null) {
            Diary.photoFileFor(context, name).delete()
        }
    }

    // Gallery: PickVisualMedia needs no storage permission; the picked image
    // is copied into private storage so the entry keeps it even if the
    // original is deleted from the gallery.
    val pickPhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val name = "${formId}_${Diary.nextPhotoIndex(context, formId)}.jpg"
        val dest = Diary.photoFileFor(context, name)
        val copied = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } != null
        }.getOrDefault(false)
        if (copied) formPhotos = formPhotos + name else dest.delete()
    }

    fun takePhoto() {
        val name = "${formId}_${Diary.nextPhotoIndex(context, formId)}.jpg"
        val file = Diary.photoFileFor(context, name)
        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull() ?: return
        pendingPhotoName = name
        takePictureLauncher.launch(uri)
    }

    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(
                onClick = { if (showForm) closeForm() else onBack() },
                // 13.8.112: FilledTonalIconButton não tem parâmetro border
                // neste Material3 — a borda de vidro vai no Modifier.
                modifier = Modifier.size(TopCircleButtonSize).touchPhysics().then(if (liquidGlassActive()) Modifier.border(glassBorderStroke(), CircleShape) else Modifier),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
                ),
            ) { Icon(Icons.Rounded.ChevronLeft, stringResource(R.string.dt_back), modifier = Modifier.size(TopCircleIconSize)) }
            Spacer(Modifier.width(12.dp))
            Text(
                stringResource(R.string.a5diary_title),
                style = MaterialTheme.typography.headlineSmallEmphasized,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // Overflow menu: export/import live here, not as buttons.
            // Anchored in a Box with the button (2026-12-13, the user):
            // unanchored, the menu opened at the left edge, far from
            // the three dots on the right. Corners well rounded, in
            // the app's pattern.
            Box {
            IconButton(
                onClick = { showMenu = !showMenu },
                modifier = Modifier.size(TopCircleButtonSize).touchPhysics().then(
                    if (liquidGlassActive()) Modifier.background(glassOr(Color.Transparent), CircleShape)
                        .border(glassBorderStroke(), CircleShape)
                    else Modifier,
                ),
            ) {
                Icon(Icons.Rounded.MoreVert, contentDescription = null, modifier = Modifier.size(TopCircleIconSize))
            }
            }
        }
        exportImportMessage?.let { msg ->
            Text(
                msg,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = if (entries.isNotEmpty() || showForm) 96.dp else 24.dp),
        ) {
            if (showForm) {
                item {
                    AppCard(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                        Column(Modifier.padding(20.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FilledTonalButton(
                                    onClick = { dateOffset -= 1 },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
                                    ),
                                    border = glassBorderOr(null), contentPadding = PaddingValues(0.dp), modifier = Modifier.width(56.dp).height(40.dp).touchPhysics(),
                                ) { Text("−1", textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.getDefault())
                                        .format(today.plusDays(dateOffset.toLong())),
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(8.dp))
                                FilledTonalButton(
                                    onClick = { if (dateOffset < 0) dateOffset += 1 },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
                                    ),
                                    border = glassBorderOr(null), contentPadding = PaddingValues(0.dp), modifier = Modifier.width(56.dp).height(40.dp).touchPhysics(),
                                ) { Text("+1", textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
                            }
                            Gap(12.dp)
                            OutlinedTextField(
                                value = place,
                                onValueChange = { place = it },
                                label = { Text(stringResource(R.string.a5diary_place)) },
                                singleLine = true,
                                shape = RoundedCornerShape(50),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = glassOr(Color.Transparent),
                                    unfocusedContainerColor = glassOr(Color.Transparent),
                                    focusedBorderColor = glassBorderColor(MaterialTheme.colorScheme.primary),
                                    unfocusedBorderColor = glassBorderColor(MaterialTheme.colorScheme.outline),
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Gap(12.dp)
                            // Type: two equal halves, no heading competing
                            // with the fields (2026-12-13, the user: the
                            // form was polluted). Selected is the white
                            // capsule pair, unselected stays quiet.
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    Diary.KIND_OBSERVED to R.string.a5diary_kind_observed,
                                    Diary.KIND_QUASE to R.string.a5diary_kind_quase,
                                ).forEach { (kind, labelRes) ->
                                    val selectedKind = formKind == kind
                                    FilledTonalButton(
                                        onClick = { formKind = kind },
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = if (selectedKind) MaterialTheme.colorScheme.primary
                                                else glassOr(MaterialTheme.colorScheme.secondaryContainer),
                                            contentColor = if (selectedKind) MaterialTheme.colorScheme.onPrimary
                                                else MaterialTheme.colorScheme.onSurface,
                                        ),
                                        border = glassBorderOr(null),
                                        modifier = Modifier.weight(1f).height(48.dp).touchPhysics(),
                                    ) { Text(stringResource(labelRes), maxLines = 1) }
                                }
                            }
                            if (formKind == Diary.KIND_QUASE) {
                                Gap(12.dp)
                                OutlinedTextField(
                                    value = formObject,
                                    onValueChange = { formObject = it },
                                    label = { Text(stringResource(R.string.a5diary_object)) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Gap(12.dp)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = formDuration,
                                        onValueChange = { formDuration = it.filter { c -> c.isDigit() } },
                                        label = { Text(stringResource(R.string.a5diary_duration)) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    OutlinedTextField(
                                        value = formCause,
                                        onValueChange = { formCause = it },
                                        label = { Text(stringResource(R.string.a5diary_cause)) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            Gap(12.dp)
                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                label = { Text(stringResource(R.string.a5diary_notes)) },
                                placeholder = { Text(stringResource(R.string.a5diary_notes_hint)) },
                                minLines = 3,
                                shape = RoundedCornerShape(28.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Gap(16.dp)
                            // Media in one discreet row of three equal
                            // buttons (2026-12-13, the user): same width
                            // and height, short labels, no headings.
                            // "Escolher da galeria" used to come out
                            // wider and taller than "Tirar foto".
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(
                                    onClick = { toggleRecord() },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
                                        contentColor = if (isRecording) MaterialTheme.colorScheme.error
                                            else MaterialTheme.colorScheme.onSurface,
                                    ),
                                    border = glassBorderOr(null),
                                    contentPadding = PaddingValues(horizontal = 4.dp),
                                    modifier = Modifier.weight(1f).height(52.dp).touchPhysics(),
                                ) {
                                    Icon(
                                        if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (isRecording) stringResource(R.string.a5diary_stop)
                                        else stringResource(R.string.a5diary_audio),
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { takePhoto() },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
                                    ),
                                    border = glassBorderOr(null),
                                    contentPadding = PaddingValues(horizontal = 4.dp),
                                    modifier = Modifier.weight(1f).height(52.dp).touchPhysics(),
                                ) {
                                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        stringResource(R.string.a5diary_photo_camera),
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                FilledTonalButton(
                                    onClick = {
                                        pickPhotoLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
                                    ),
                                    border = glassBorderOr(null),
                                    contentPadding = PaddingValues(horizontal = 4.dp),
                                    modifier = Modifier.weight(1f).height(52.dp).touchPhysics(),
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        stringResource(R.string.a5diary_photos),
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (isRecording) {
                                Gap(8.dp)
                                Text(stringResource(R.string.a5diary_recording), color = MaterialTheme.colorScheme.error)
                            }
                            if (formAudio != null && !isRecording) {
                                Gap(8.dp)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    FilledTonalIconButton(
                                        onClick = { togglePlay() },
                                        modifier = Modifier.size(40.dp).touchPhysics().then(if (liquidGlassActive()) Modifier.border(glassBorderStroke(), CircleShape) else Modifier),
                                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
                                        ),
                                    ) {
                                        Icon(
                                            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = stringResource(
                                                if (isPlaying) R.string.a5diary_pause else R.string.a5diary_play,
                                            ),
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        stringResource(R.string.a5diary_rerecord),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = { removeAudio() },
                                        modifier = Modifier.touchPhysics().then(
                                            if (liquidGlassActive()) Modifier.background(glassOr(Color.Transparent), CircleShape)
                                                .border(glassBorderStroke(), CircleShape)
                                            else Modifier,
                                        ),
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.a5diary_audio_remove))
                                    }
                                }
                            }
                            if (formPhotos.isNotEmpty()) {
                                Gap(8.dp)
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    formPhotos.forEach { name ->
                                        Box {
                                            DiaryThumb(
                                                file = Diary.photoFileFor(context, name),
                                                size = 96.dp,
                                                onClick = { viewerPhoto = name },
                                            )
                                            IconButton(
                                                onClick = { removePhoto(name) },
                                                modifier = Modifier.align(Alignment.TopEnd)
                                                    .size(28.dp)
                                                    .touchPhysics().background(
                                                        glassOr(MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)),
                                                        CircleShape,
                                                    )
                                                    .then(
                                                        if (liquidGlassActive()) Modifier.border(glassBorderStroke(), CircleShape)
                                                        else Modifier,
                                                    ),
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Close,
                                                    contentDescription = stringResource(R.string.a5diary_photo_remove),
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Gap(20.dp)
                            FilledTonalButton(onClick = {
                                stopMedia()
                                // "Hoje" é o relógio do aparelho, não a hora
                                // corrente do modelo (até ~1 h velha e sem
                                // atualização à meia-noite): com a previsão
                                // buscada às 23:55, uma entrada guardada às
                                // 00:05 ficava datada de ontem — e o botão
                                // +1, que só anda para trás, não deixava
                                // corrigir. Mesmo conserto das frentes FA-1/FB-1.
                                val date = LocalDate.now(zone)
                                    .plusDays(dateOffset.toLong()).atStartOfDay(zone).toEpochSecond()
                                val entry = Diary.Entry(
                                    id = if (formId != 0L) formId else System.currentTimeMillis(),
                                    date = date,
                                    place = place.trim(),
                                    notes = notes.trim(),
                                    audio = formAudio,
                                    photos = formPhotos,
                                    kind = formKind,
                                    durationMin = formDuration.toIntOrNull() ?: 0,
                                    cause = formCause.trim(),
                                    objectName = formObject.trim(),
                                )
                                if (editingId != null) Diary.update(context, entry) else Diary.add(context, entry)
                                // Media removed during the edit is only deleted now
                                // that the edit is saved.
                                pendingDeletePhotos.forEach { Diary.photoFileFor(context, it).delete() }
                                pendingDeleteAudio?.let { Diary.audioFileFor(context, it).delete() }
                                // A re-recorded audio replaced the saved one: the
                                // backup is no longer needed.
                                if (audioBackup) {
                                    val audioFile = Diary.audioFile(context, formId)
                                    File(audioFile.parentFile, audioFile.name + ".bak").delete()
                                }
                                // 13.8.1 (G1): the night joins the local sky memory
                                // (a "Quase" counts as an attempt, not a success).
                                // On edit, keep the night's recorded conditions:
                                // the cloud cover is the observation night's, and
                                // re-saving with today's forecast would silently
                                // rewrite history (e.g. fixing a typo a week
                                // later replaced a clear night's 10% with
                                // today's 90%). Only a new entry takes the
                                // current forecast's cloud cover.
                                val prevNight = if (editingId != null) {
                                    SkyMemory.loadAll(context).find { it.entryId == entry.id }
                                } else null
                                // EH (2026-12-10): on edit, only refresh the night
                                // record when one already exists. Without a
                                // previous record (e.g. the sky memory for the
                                // place was deleted in Métricas) there is
                                // nothing to keep, and taking today's cloud
                                // cover would rewrite the observed night's
                                // history — the comment above says only a new
                                // entry takes the current forecast. Skipping
                                // the record also does not resurrect a
                                // deliberately deleted sky memory.
                                if (editingId == null || prevNight != null) {
                                    SkyMemory.record(context, SkyMemory.NightRecord(
                                        entryId = entry.id,
                                        place = entry.place,
                                        date = entry.date,
                                        outcome = if (entry.kind == Diary.KIND_QUASE) SkyMemory.Outcome.QUASE else SkyMemory.Outcome.OBSERVED,
                                        cloudCover = prevNight?.cloudCover ?: forecast.current.cloudCover,
                                        seeing = prevNight?.seeing,
                                        milkyWay = prevNight?.milkyWay ?: false,
                                        dewAlert = prevNight?.dewAlert ?: false,
                                    ))
                                }
                                notes = ""
                                dateOffset = 0
                                editingId = null
                                formAudio = null
                                formPhotos = emptyList()
                                formKind = Diary.KIND_OBSERVED
                                formObject = ""
                                formDuration = ""
                                formCause = ""
                                editOrigPhotos = emptyList()
                                editOrigAudio = null
                                pendingDeletePhotos = emptyList()
                                pendingDeleteAudio = null
                                audioBackup = false
                                showForm = false
                                reload()
                            },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                border = glassBorderOr(null),
                                modifier = Modifier.fillMaxWidth().height(52.dp).touchPhysics(),
                            ) { Text(stringResource(R.string.a5diary_save), style = MaterialTheme.typography.titleMedium) }
                        }
                    }
                }
            }
            // Hidden while the form is open: its "Nova entrada" button calls
            // openForNew(), which would wipe the draft being written.
            if (entries.isEmpty() && !showForm) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(top = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            stringResource(R.string.a5diary_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(16.dp))
                        FilledTonalButton(
                            onClick = { openForNew() },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
                            ),
                            border = glassBorderOr(null), modifier = Modifier.touchPhysics(),
                        ) { Text(stringResource(R.string.a5diary_add)) }
                    }
                }
            }
            items(entries, key = { it.id }) { e ->
                // Tapping a saved entry opens it for editing (date, place,
                // notes, audio, photos); the bin icon still deletes it.
                AppCard(Modifier.fillMaxWidth().padding(bottom = 8.dp), onClick = { openForEdit(e) }) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.getDefault())
                                    .format(Instant.ofEpochSecond(e.date).atZone(zone)),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            if (e.kind == Diary.KIND_QUASE) {
                                Text(
                                    stringResource(R.string.a5diary_kind_quase) + (e.objectName.takeIf { it.isNotBlank() }?.let { " — $it" } ?: "") +
                                        (if (e.durationMin > 0) " · ${e.durationMin} min" else "") +
                                        (e.cause.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                            if (e.place.isNotBlank()) {
                                Text(e.place, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (e.notes.isNotBlank()) {
                                Text(e.notes, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        if (e.photos.isNotEmpty()) {
                            DiaryThumb(
                                file = Diary.photoFileFor(context, e.photos.first()),
                                size = 56.dp,
                                modifier = Modifier.padding(end = 4.dp),
                            )
                        }
                        if (e.audio != null) {
                            Icon(
                                Icons.Rounded.Mic,
                                contentDescription = stringResource(R.string.a5diary_audio),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 16.dp, end = 4.dp),
                            )
                        }
                        // No delete button on the entry being edited:
                        // deleting it under the open form removed its
                        // media files, and saving the form then
                        // resurrected the entry (Diary.update re-adds
                        // the id) with audio/photo names pointing at
                        // files that no longer exist.
                        if (!(showForm && editingId == e.id)) {
                            IconButton(
                                onClick = { Diary.delete(context, e.id); reload() },
                                modifier = Modifier.touchPhysics().then(
                    if (liquidGlassActive()) Modifier.background(glassOr(Color.Transparent), CircleShape)
                        .border(glassBorderStroke(), CircleShape)
                    else Modifier,
                ),
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.a5diary_delete))
                            }
                        }
                    }
                }
            }
        }
    }
    // "Nova entrada" — one button: with entries it floats at the
    // bottom; empty, it sits in the empty state instead. While the form
    // is open it becomes "Cancelar", so the form can be closed —
    // otherwise there would be no way to cancel it on an empty diary.
    if (entries.isNotEmpty() || showForm) {
        // Pill in the app identity (2026-12-13, the user): the default
        // FAB was a grey rounded square, off-identity. Translucent
        // outline, white on black, spring on press.
        ExtendedFloatingActionButton(
            onClick = { if (showForm) closeForm() else openForNew() },
            icon = { Icon(if (showForm) Icons.Rounded.Close else Icons.Rounded.Add, contentDescription = null) },
            text = { Text(stringResource(if (showForm) R.string.s_cancel else R.string.a5diary_add)) },
            shape = CircleShape,
            containerColor = glassOr(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).touchPhysics(CircleShape)
                .then(if (liquidGlassActive()) Modifier.border(glassBorderStroke(), CircleShape) else Modifier),
        )
    }
    // Export/import menu as an in-layout glass card (2026-12-13, the
    // user: "não está translúcido"): the Material DropdownMenu is a
    // popup window with an opaque container, so no backdrop blur can
    // reach it. As a card in the layout it follows the app pattern —
    // frostedGlass blur where a backdrop is recorded, translucent
    // glass fill elsewhere, opaque only in Opaco mode.
    BackHandler(enabled = showMenu) { showMenu = false }
    if (showMenu) {
        Box(Modifier.fillMaxSize().clickable { showMenu = false })
    }
    Box(Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 56.dp, end = 8.dp)) {
    AnimatedVisibility(
        visible = showMenu,
        enter = fadeIn() + scaleIn(initialScale = 0.92f, transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0f)),
        exit = fadeOut() + scaleOut(targetScale = 0.92f, transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0f)),
    ) {
        AppCard(shape = RoundedCornerShape(24.dp), color = glassOr(MaterialTheme.colorScheme.surfaceContainerHigh)) {
            Column(Modifier.width(IntrinsicSize.Max).padding(vertical = 8.dp)) {
                Text(
                    stringResource(R.string.a5diary_export),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.fillMaxWidth().touchPhysics().clickable {
                        showMenu = false
                        val stamp = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.getDefault())
                            .format(java.time.Instant.ofEpochMilli(System.currentTimeMillis()).atZone(zone))
                        exportLauncher.launch("aetheria-diario-$stamp.json")
                    }.padding(horizontal = 20.dp, vertical = 14.dp),
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    thickness = 0.75.dp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                )
                Text(
                    stringResource(R.string.a5diary_import),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.fillMaxWidth().touchPhysics().clickable {
                        showMenu = false
                        importLauncher.launch(arrayOf(DiaryExport.MIME_TYPE, "application/octet-stream"))
                    }.padding(horizontal = 20.dp, vertical = 14.dp),
                )
            }
        }
    }
    }
    }

    // Full-size photo viewer: tap a photo in the form to see it large.
    if (viewerPhoto != null) {
        val file = Diary.photoFileFor(context, viewerPhoto!!)
        val (bigDecoded, big) = rememberDiaryBitmap(file, 1600)
        Dialog(onDismissRequest = { viewerPhoto = null }) {
            AppCard(Modifier.fillMaxWidth()) {
                Box(Modifier.padding(12.dp)) {
                    if (big != null) {
                        Image(
                            big,
                            contentDescription = null,
                            modifier = Modifier.fillMaxWidth(),
                            contentScale = ContentScale.FillWidth,
                        )
                    } else if (bigDecoded) {
                        Icon(
                            Icons.Rounded.BrokenImage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.Center).size(48.dp),
                        )
                    }
                    IconButton(
                        onClick = { viewerPhoto = null },
                        modifier = Modifier.align(Alignment.TopEnd)
                            .touchPhysics().background(
                                glassOr(MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)),
                                CircleShape,
                            )
                            .then(
                                if (liquidGlassActive()) Modifier.border(glassBorderStroke(), CircleShape)
                                else Modifier,
                            ),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null)
                    }
                }
            }
        }
    }
}
