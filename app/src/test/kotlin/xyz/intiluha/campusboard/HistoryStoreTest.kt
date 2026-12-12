package xyz.intiluha.campusboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import xyz.intiluha.campusboard.data.Entry
import xyz.intiluha.campusboard.data.HistoryStore
import xyz.intiluha.campusboard.data.byDay
import xyz.intiluha.campusboard.model.Attempt
import java.io.File
import java.time.LocalDate
import java.time.OffsetDateTime

class HistoryStoreTest {
    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun lines() {
        val entry = Entry(OffsetDateTime.parse("2026-12-12T18:04:09+01:00"), Attempt.parse("CR355311"))
        assertEquals("2026-12-12T18:04:09+01:00 CR355311", entry.line)
        assertEquals(entry, Entry.parse(entry.line))
        assertEquals("JL4", Entry.parse("2026-12-12T17:00:00Z JL4")!!.attempt.code)
        assertNull(Entry.parse(""))
        assertNull(Entry.parse("yesterday JL4"))
        assertNull(Entry.parse("2026-12-12T17:00:00Z JL"))
        assertNull(Entry.parse("2026-12-12T17:00:00Z jl4"))
    }

    @Test
    fun logsAppendAndAreReadBack() {
        val file = File(tmp.root, "history.txt")
        val store = HistoryStore(file)
        assertEquals(emptyList<Entry>(), store.entries.value)
        store.log(Attempt.parse("JL4"), OffsetDateTime.parse("2026-12-11T19:30:00.123+01:00"))
        store.log(Attempt.parse("SR35"), OffsetDateTime.parse("2026-12-12T18:00:00+01:00"))
        store.log(Attempt.parse("SR35"), OffsetDateTime.parse("2026-12-12T18:03:00+01:00"))
        assertEquals(
            "2026-12-11T19:30:00+01:00 JL4\n2026-12-12T18:00:00+01:00 SR35\n2026-12-12T18:03:00+01:00 SR35\n",
            file.readText(),
        )
        val reread = HistoryStore(file).entries.value
        assertEquals(store.entries.value, reread)

        val days = reread.byDay()
        assertEquals(listOf(LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 11)), days.map { it.first })
        assertEquals(listOf("18:03", "18:00"), days[0].second.map { it.time.toLocalTime().toString() })
    }
}
