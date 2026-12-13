package dev.aetheria.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Observation diary: what the user saw, with date, place and notes.
 *
 * Stored on the device only — a JSON array in SharedPreferences ("diary"),
 * no account, no cloud. Entries are newest first. Fields are plain text;
 * org.json does the escaping, so notes can contain anything.
 *
 * Audio and photos are also on-device only: private files under
 * filesDir/diary/audio (one AAC .m4a per entry) and filesDir/diary/photos
 * (one .jpg per photo). The JSON stores only the file *names* (relative to
 * those folders), never absolute paths. Entries saved before audio/photos
 * existed simply have no "audio"/"photos" keys and still load fine.
 */
object Diary {
    /** 13.8.1 (G4): entry type — "Observei" or "Quase". */
    const val KIND_OBSERVED = "Observei"
    const val KIND_QUASE = "Quase"

    data class Entry(
        /** Stable id (creation time, epoch millis). */
        val id: Long,
        /** Observation date, epoch seconds (local day). */
        val date: Long,
        val place: String,
        val notes: String,
        /** Audio file name inside filesDir/diary/audio, e.g. "123456789.m4a". Null = no audio. */
        val audio: String? = null,
        /** Photo file names inside filesDir/diary/photos, e.g. "123456789_0.jpg". */
        val photos: List<String> = emptyList(),
        /** G4: "Observei" (default, old entries) or "Quase". */
        val kind: String = KIND_OBSERVED,
        /** G4: how long the "quase" lasted, minutes (0 = not given). */
        val durationMin: Int = 0,
        /** G4: what interrupted it (cloud, disappeared, corner of the eye...). */
        val cause: String = "",
        /** G4: the object that was almost seen. */
        val objectName: String = "",
    )

    private const val PREFS = "diary"
    private const val KEY = "entries"

    /** Newest first; same-day entries newest first too (by creation id).
     * sortedByDescending { date } alone is stable, so two entries on the
     * same day kept insertion order — the older one on top. */
    private val newestFirst = compareByDescending<Entry> { it.date }.thenByDescending { it.id }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Private folder for diary audio files (created on first use). */
    fun audioDir(context: Context): File =
        File(context.filesDir, "diary/audio").apply { mkdirs() }

    /** Private folder for diary photo files (created on first use). */
    fun photoDir(context: Context): File =
        File(context.filesDir, "diary/photos").apply { mkdirs() }

    /** The audio file of an entry (one per entry, named after its id). */
    fun audioFile(context: Context, entryId: Long): File =
        File(audioDir(context), "$entryId.m4a")

    // Media names stored in the diary JSON come from the app itself — but
    // the import file is untrusted input, and a hand-edited JSON could
    // carry a name with separators ("../x.m4a"). File(dir, name) would
    // then escape the diary folder. Keep only the last path segment, so
    // every media access stays inside its own folder; all names the app
    // ever generates ("<id>.m4a", "<id>_<n>.jpg") have no separator.
    fun audioFileFor(context: Context, name: String): File =
        File(audioDir(context), File(name).name)

    /** The photo file for an entry at a given index. */
    fun photoFile(context: Context, entryId: Long, index: Int): File =
        File(photoDir(context), "${entryId}_$index.jpg")

    fun photoFileFor(context: Context, name: String): File =
        File(photoDir(context), File(name).name)

    /** Next free photo index for an entry, so a new photo never overwrites one. */
    fun nextPhotoIndex(context: Context, entryId: Long): Int {
        val prefix = "${entryId}_"
        var max = -1
        photoDir(context).listFiles()?.forEach { f ->
            if (f.name.startsWith(prefix) && f.name.endsWith(".jpg")) {
                f.name.removePrefix(prefix).removeSuffix(".jpg").toIntOrNull()?.let { if (it > max) max = it }
            }
        }
        return max + 1
    }

    /** Delete the audio and photo files that belong to an entry (if any). */
    fun deleteFiles(context: Context, entry: Entry) {
        entry.audio?.let { audioFileFor(context, it).delete() }
        entry.photos.forEach { photoFileFor(context, it).delete() }
    }

    /**
     * Delete orphaned audio backups ("<id>.m4a.bak") in filesDir/diary/audio.
     *
     * A .bak is created only by DiaryScreen.startRecording, when re-recording
     * over the saved audio of the entry being edited; saving deletes it and
     * cancelling restores from it. If the process dies in between, the .bak
     * is left on disk forever. It is safe to delete only when it cannot be
     * the sole copy of a saved audio and cannot belong to the edit in
     * progress, so a .bak is deleted only when BOTH hold:
     * - its base name ("<id>.m4a") is not referenced by any saved entry —
     *   a .bak of a saved entry is left alone, because the live file may
     *   already hold an unsaved re-take and the .bak may be the only copy
     *   of the saved audio (process died after stop, before save);
     * - it is not the entry being edited right now ([activeEntryId]).
     * A .bak whose entry is gone (entry deleted after a crash — deleteFiles
     * does not remove it) has no saved audio to protect and is deleted.
     * The live "<id>.m4a" files are never touched here.
     * Returns how many .bak files were deleted. Never throws.
     */
    fun deleteOrphanAudioBackups(context: Context, activeEntryId: Long?): Int = runCatching {
        val referenced = load(context).mapNotNull { it.audio }.toSet()
        val dir = audioDir(context)
        var deleted = 0
        dir.listFiles()?.forEach { f ->
            if (!f.isFile || !f.name.endsWith(".m4a.bak")) return@forEach
            val base = f.name.removeSuffix(".bak")
            if (activeEntryId != null && base == "$activeEntryId.m4a") return@forEach
            if (base in referenced) return@forEach
            if (f.delete()) deleted++
        }
        deleted
    }.getOrDefault(0)

    /**
     * Delete orphaned recording temps ("<id>.m4a.tmp") in filesDir/diary/audio.
     *
     * A .tmp is created only by DiaryAudio.startRecording and is promoted to
     * the entry's "<id>.m4a" only by stopRecording, which deletes the live
     * file first and then renames the .tmp over it; a failed stop deletes
     * the .tmp. If the process dies mid-recording, the .tmp is left on disk
     * forever — the saved audio (if any) is still intact in the live file,
     * because stopRecording never ran. Leaving the screen normally never
     * orphans one: DisposableEffect releases the recorder, which promotes
     * or deletes the .tmp.
     *
     * A .tmp is never the saved audio: the JSON references only "<id>.m4a",
     * never the .tmp, and no code ever reads a .tmp back. It is safe to
     * delete except in two cases, so a .tmp is deleted only when BOTH hold:
     * - it is not the entry being edited right now ([activeEntryId]);
     * - either its base name ("<id>.m4a") is not referenced by any saved
     *   entry — a new entry never saved, or an entry deleted after a crash
     *   (deleteFiles does not remove the .tmp) — or the live file still
     *   exists, so the saved audio is intact and the .tmp is only an
     *   unsaved re-take.
     * A .tmp whose base IS referenced but whose live file is MISSING is
     * left alone: the process may have died in stopRecording between
     * deleting the live file and renaming the .tmp over it (or the rename
     * failed), so the .tmp may be the only remaining copy of audio for
     * that entry. The live "<id>.m4a" files are never touched here.
     * Only names matching "<digits>.m4a.tmp" are considered. Returns how
     * many .tmp files were deleted. Never throws.
     */
    fun deleteOrphanAudioTemps(context: Context, activeEntryId: Long?): Int = runCatching {
        val referenced = load(context).mapNotNull { it.audio }.toSet()
        val dir = audioDir(context)
        var deleted = 0
        dir.listFiles()?.forEach { f ->
            if (!f.isFile || !f.name.endsWith(".m4a.tmp")) return@forEach
            val base = f.name.removeSuffix(".tmp")
            if (!base.endsWith(".m4a")) return@forEach
            if (base.removeSuffix(".m4a").toLongOrNull() == null) return@forEach
            if (activeEntryId != null && base == "$activeEntryId.m4a") return@forEach
            if (base in referenced && !File(dir, base).exists()) return@forEach
            if (f.delete()) deleted++
        }
        deleted
    }.getOrDefault(0)

    fun load(context: Context): List<Entry> {
        val raw = prefs(context).safeString(KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val photos = o.optJSONArray("photos")?.let { pa ->
                    (0 until pa.length()).mapNotNull { pa.optString(it).takeIf { s -> s.isNotEmpty() } }
                } ?: emptyList()
                Entry(
                    id = o.optLong("id", 0L),
                    date = o.optLong("date", 0L),
                    place = o.optString("place", ""),
                    notes = o.optString("notes", ""),
                    // Old entries have no "audio"/"photos" keys: they load as no media.
                    audio = o.optString("audio", null)?.takeIf { it.isNotEmpty() },
                    photos = photos,
                    // 13.8.1 (G4): old entries have no kind — they are observations.
                    kind = o.optString("kind", KIND_OBSERVED).takeIf { it.isNotEmpty() } ?: KIND_OBSERVED,
                    durationMin = o.optInt("durationMin", 0),
                    cause = o.optString("cause", ""),
                    objectName = o.optString("objectName", ""),
                )
            }.filter { it.id != 0L }.sortedWith(newestFirst)
        }.getOrDefault(emptyList())
    }

    private fun save(context: Context, entries: List<Entry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            val o = JSONObject()
                .put("id", e.id)
                .put("date", e.date)
                .put("place", e.place)
                .put("notes", e.notes)
            if (e.audio != null) o.put("audio", e.audio)
            if (e.photos.isNotEmpty()) {
                val pa = JSONArray()
                e.photos.forEach { pa.put(it) }
                o.put("photos", pa)
            }
            // 13.8.1 (G4): kind/duration/cause/object, so a "Quase" survives a round trip.
            o.put("kind", e.kind)
            if (e.durationMin > 0) o.put("durationMin", e.durationMin)
            if (e.cause.isNotEmpty()) o.put("cause", e.cause)
            if (e.objectName.isNotEmpty()) o.put("objectName", e.objectName)
            arr.put(o)
        }
        prefs(context).edit().putString(KEY, arr.toString()).apply()
    }

    fun add(context: Context, entry: Entry) {
        save(context, (load(context) + entry).sortedWith(newestFirst))
    }

    /** Replace the entry with the same id (edit); keeps the id and the sort order. */
    fun update(context: Context, entry: Entry) {
        save(context, (load(context).filter { it.id != entry.id } + entry).sortedWith(newestFirst))
    }

    /** Delete the entry and its audio/photo files. */
    fun delete(context: Context, id: Long) {
        val entries = load(context)
        entries.find { it.id == id }?.let { deleteFiles(context, it) }
        save(context, entries.filter { it.id != id })
        // 13.8.1 (G1): the night's sky-memory record goes with the entry.
        SkyMemory.removeForEntry(context, id)
    }
}
