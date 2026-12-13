package dev.aetheria
import android.app.Application
import android.content.Context
import java.util.Locale
import androidx.annotation.StringRes
import androidx.annotation.PluralsRes
// Application entry point: bind the string provider, then arm event reminders.
// The provider must be bound before any background work can read a string.
class WeatherApplication : Application() {
    // The platform requires super first; everything else follows it.
    override fun onCreate() {
        // super.onCreate() must run before any app work, including string binding.
        super.onCreate()
        // Bind the string provider before any background work can read it.
        L.init(this)
        // Event reminders are (re)scheduled from MainActivity off the main
        // thread: enqueueing here paid WorkManager init on every process
        // start, including widget/worker processes that never show UI.
    }
    // No other lifecycle work happens here; strings and reminders are set up above.
}
// Holds the application context and answers every string lookup from it, so
// lookups always follow the system or per-app language in force at call time.
// Kept separate from L so L stays a thin, testable-looking front door: L owns
// only the "is it bound yet?" question, this class owns the Resources calls.
private class StringsProvider(source: Context) {
    private val appContext: Context = source.applicationContext
    private val res get() = appContext.resources
    fun plain(@StringRes id: Int): String = appContext.getString(id)
    fun plain(@StringRes id: Int, args: Array<out Any?>): String =
        if (args.isEmpty()) appContext.getString(id) else appContext.getString(id, *args)
    fun plural(@PluralsRes id: Int, count: Int, args: Array<out Any?>): String =
        if (args.isEmpty()) res.getQuantityString(id, count, count) else res.getQuantityString(id, count, *args)
}
// Localised strings for code with no Context or Composable scope (data, alerts,
// enums, formatting). In @Composable code prefer stringResource / pluralStringResource.
object L {
    private var provider: StringsProvider? = null
    // True once init has run; false before Application.onCreate, e.g. in a unit test.
    val isReady: Boolean get() = provider != null
    fun init(context: Context) {
        provider = StringsProvider(context.applicationContext)
    }
    // Fail loudly and early with a clear message instead of an obscure
    // uninitialised-access crash from a random call site when init was skipped.
    private fun current(): StringsProvider =
        provider ?: error("L.init(context) has not run yet; WeatherApplication.onCreate calls it first")
    fun s(@StringRes id: Int): String = current().plain(id)
    fun s(@StringRes id: Int, vararg args: Any?): String = current().plain(id, args)
    fun p(@PluralsRes id: Int, count: Int, vararg args: Any?): String = current().plural(id, count, args)
    // Same lookup, but null instead of an exception when the provider is not
    // bound yet or the id is missing; for best-effort diagnostics and logs.
    fun sOrNull(@StringRes id: Int): String? = runCatching { current().plain(id) }.getOrNull()
    // Plural without format arguments, spelled out for call sites that only
    // need the count: L.quantity(R.plurals.x_days, days) reads better than p.
    fun quantity(@PluralsRes id: Int, count: Int): String = current().plural(id, count, emptyArray())
    // Apply a template string, then format its placeholders for a locale. The
    // template itself still comes from Resources, so translations keep working.
    fun formatted(@StringRes id: Int, locale: Locale, vararg args: Any?): String =
        String.format(locale, current().plain(id), *args)
}
// Languages whose nouns stay capitalised mid-sentence keep the original text.
private fun keepsSentenceCapitals(locale: Locale): Boolean =
    locale.language == "de" || locale.language == "lb"
// A label used in the middle of a sentence ("High" -> "high"). Each word is
// decided on its own, so a label mixing a normal word and an acronym keeps
// the acronym ("UV index" -> "UV index", not "uv index").
fun String.inSentence(): String {
    val locale = Locale.getDefault()
    if (keepsSentenceCapitals(locale)) return this
    val words = split(' ')
    val lowered = buildString(length) {
        words.forEachIndexed { index, word ->
            if (index > 0) append(' ')
            append(word.midSentenceForm(locale))
        }
    }
    return lowered
}
// Lowercase one word unless it is an acronym (two or more capital letters
// and nothing else that is a letter), which keeps its capitals: UV, AQI.
private fun String.midSentenceForm(locale: Locale): String {
    val lettersOnly = filter(Char::isLetter)
    val shouted = lettersOnly.length > 1 && lettersOnly.all(Char::isUpperCase)
    return if (shouted) this else lowercase(locale)
}
// Lowercase only the first letter, leaving the rest untouched. Acronyms keep
// their capitals, and an already-lowercase or empty string comes back as-is.
fun String.lowerFirstUnlessAcronym(locale: Locale = Locale.getDefault()): String {
    if (isEmpty()) return this
    val lettersOnly = filter(Char::isLetter)
    if (lettersOnly.length > 1 && lettersOnly.all(Char::isUpperCase)) return this
    return take(1).lowercase(locale) + substring(1)
}
// Capitalise the first letter for the start of a sentence; the rest is left
// exactly as the caller wrote it, so acronyms inside the word survive.
fun String.withFirstCapital(locale: Locale = Locale.getDefault()): String {
    if (isEmpty()) return this
    return take(1).uppercase(locale) + substring(1)
}
