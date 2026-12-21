package xyz.intiluha.campusboard.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import xyz.intiluha.campusboard.model.Attempt
import xyz.intiluha.campusboard.model.Best
import java.io.File
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * A logged attempt. In the history file it is one line: an RFC 3339 timestamp, a space, the
 * attempt's code. In an exported CSV the two are separated by a comma instead.
 */
data class Entry(val time: OffsetDateTime, val attempt: Attempt) {
    private val stamp: String get() = time.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
    val line: String get() = "$stamp ${attempt.code}"
    val csv: String get() = "$stamp,${attempt.code}"

    companion object {
        const val CSV_HEADER = "time,attempt"

        /** Reads a line of the history file or of a CSV. Null for a line that is not an entry, the CSV header included. */
        fun parse(line: String): Entry? {
            val (stamp, code) = line.trim().split(' ', ',', limit = 2).takeIf { it.size == 2 } ?: return null
            val time = runCatching { OffsetDateTime.parse(stamp) }.getOrNull() ?: return null
            val attempt = Attempt.parse(code).takeIf { it.complete && it.code == code } ?: return null
            return Entry(time, attempt)
        }
    }
}

/**
 * The history: a plain text file, a line per attempt, appended to on every log. It is a few dozen
 * bytes per attempt, so it is read whole at start and written on the caller's thread.
 */
class HistoryStore(private val file: File) {
    private val _entries = MutableStateFlow(if (file.exists()) file.readLines().mapNotNull(Entry::parse) else emptyList())
    val entries: StateFlow<List<Entry>> = _entries

    /** The bests of [entries]: a log adds to them, and only a rewrite of the history goes through all of it again. */
    private val _best = MutableStateFlow(bestOf(_entries.value))
    val best: StateFlow<Best> = _best

    fun log(attempt: Attempt, time: OffsetDateTime = OffsetDateTime.now()): Entry {
        val entry = Entry(time.truncatedTo(ChronoUnit.SECONDS), attempt)
        file.appendText(entry.line + "\n")
        _entries.value += entry
        _best.value += attempt
        return entry
    }

    /** The whole history as CSV: a header, then a `time,attempt` line per entry, oldest first. */
    fun exportCsv(): String =
        (listOf(Entry.CSV_HEADER) + _entries.value.sortedBy { it.time.toInstant() }.map { it.csv }).joinToString("\n", postfix = "\n")

    /**
     * Adds the entries of a CSV (or of a copy of the history file) to the history. Entries already
     * there, same time and same attempt, are not added twice, so importing a file again changes
     * nothing. Lines that are not entries are skipped. Returns how many entries were added.
     */
    fun importCsv(text: String): Int {
        val known = _entries.value.toSet()
        val added = text.lineSequence().mapNotNull(Entry::parse).distinct().filter { it !in known }.toList()
        if (added.isNotEmpty()) replace((_entries.value + added).sortedBy { it.time.toInstant() })
        return added.size
    }

    fun erase() = replace(emptyList())

    /** Removes one entry (one only, should two be identical). */
    fun delete(entry: Entry) {
        val at = _entries.value.indexOf(entry)
        if (at >= 0) replace(_entries.value.toMutableList().apply { removeAt(at) })
    }

    /** Rewrites the file through a temporary one, so a crash midway leaves the old history. */
    private fun replace(entries: List<Entry>) {
        val tmp = File(file.path + ".tmp")
        tmp.writeText(entries.joinToString("") { it.line + "\n" })
        if (!tmp.renameTo(file)) error("Could not replace ${file.name}")
        _entries.value = entries
        _best.value = bestOf(entries)
    }

    private fun bestOf(entries: List<Entry>) = Best.of(entries.map { it.attempt })
}

/** The entries by day, latest day first and latest attempt first within it. */
fun List<Entry>.byDay(): List<Pair<LocalDate, List<Entry>>> =
    sortedByDescending { it.time.toInstant() }.groupBy { it.time.toLocalDate() }.toList()
