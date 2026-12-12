package xyz.intiluha.campusboard.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import xyz.intiluha.campusboard.model.Attempt
import java.io.File
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** A logged attempt. In the file it is one line: an RFC 3339 timestamp, a space, the attempt's code. */
data class Entry(val time: OffsetDateTime, val attempt: Attempt) {
    val line: String get() = "${time.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)} ${attempt.code}"

    companion object {
        /** Null for a line that is not an entry. */
        fun parse(line: String): Entry? {
            val (stamp, code) = line.trim().split(' ', limit = 2).takeIf { it.size == 2 } ?: return null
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

    fun log(attempt: Attempt, time: OffsetDateTime = OffsetDateTime.now()): Entry {
        val entry = Entry(time.truncatedTo(ChronoUnit.SECONDS), attempt)
        file.appendText(entry.line + "\n")
        _entries.value += entry
        return entry
    }
}

/** The entries by day, latest day first and latest attempt first within it. */
fun List<Entry>.byDay(): List<Pair<LocalDate, List<Entry>>> =
    sortedByDescending { it.time.toInstant() }.groupBy { it.time.toLocalDate() }.toList()
