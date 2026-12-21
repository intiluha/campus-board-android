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
import xyz.intiluha.campusboard.model.Best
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

    @Test
    fun csvRoundTrip() {
        val a = HistoryStore(File(tmp.root, "a.txt"))
        a.log(Attempt.parse("SR35"), OffsetDateTime.parse("2026-12-12T18:00:00+01:00"))
        a.log(Attempt.parse("JL4"), OffsetDateTime.parse("2026-12-11T19:30:00+01:00"))
        val csv = a.exportCsv()
        assertEquals("time,attempt\n2026-12-11T19:30:00+01:00,JL4\n2026-12-12T18:00:00+01:00,SR35\n", csv)

        val file = File(tmp.root, "b.txt")
        val b = HistoryStore(file)
        b.log(Attempt.parse("SR35"), OffsetDateTime.parse("2026-12-12T18:00:00+01:00"))
        b.log(Attempt.parse("BL2"), OffsetDateTime.parse("2026-12-12T18:05:00+01:00"))
        // One entry is new; the other is there already, and the header and junk are skipped.
        assertEquals(1, b.importCsv(csv + "junk\r\n"))
        assertEquals(0, b.importCsv(csv))
        assertEquals(listOf("JL4", "SR35", "BL2"), b.entries.value.map { it.attempt.code })
        assertEquals(b.entries.value, HistoryStore(file).entries.value)
        // A copy of the history file itself imports too, also with Windows line ends.
        assertEquals(1, b.importCsv("2026-12-13T10:00:00+01:00 CR3\r\n"))
    }

    @Test
    fun delete() {
        val file = File(tmp.root, "history.txt")
        val store = HistoryStore(file)
        val time = OffsetDateTime.parse("2026-12-12T18:00:00+01:00")
        store.log(Attempt.parse("JL4"), time)
        val twin = store.log(Attempt.parse("SR35"), time.plusMinutes(3))
        store.log(Attempt.parse("SR35"), time.plusMinutes(3))
        store.log(Attempt.parse("BL2"), time.plusMinutes(6))
        store.delete(twin)
        assertEquals(listOf("JL4", "SR35", "BL2"), store.entries.value.map { it.attempt.code })
        assertEquals(store.entries.value, HistoryStore(file).entries.value)
        store.delete(twin)
        store.delete(twin)
        assertEquals(listOf("JL4", "BL2"), HistoryStore(file).entries.value.map { it.attempt.code })
    }

    @Test
    fun erase() {
        val file = File(tmp.root, "history.txt")
        val store = HistoryStore(file)
        store.log(Attempt.parse("JL4"))
        store.erase()
        assertEquals(emptyList<Entry>(), store.entries.value)
        assertEquals(emptyList<Entry>(), HistoryStore(file).entries.value)
        store.log(Attempt.parse("JL4"))
        assertEquals(1, HistoryStore(file).entries.value.size)
    }

    /** The bests follow the history through every way it changes. */
    @Test
    fun best() {
        fun best(vararg codes: String) = Best.of(codes.map(Attempt::parse))
        val file = File(tmp.root, "history.txt")
        val store = HistoryStore(file)
        store.log(Attempt.parse("JL4"))
        val top = store.log(Attempt.parse("JL57"))
        assertEquals(best("JL4", "JL57"), store.best.value)
        assertEquals(store.best.value, HistoryStore(file).best.value)
        store.delete(top)
        assertEquals(best("JL4"), store.best.value)
        store.importCsv("2026-12-13T10:00:00+01:00,CR3")
        assertEquals(best("JL4", "CR3"), store.best.value)
        store.erase()
        assertEquals(Best(), store.best.value)
    }
}
