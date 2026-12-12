package xyz.intiluha.campusboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import xyz.intiluha.campusboard.model.Attempt
import xyz.intiluha.campusboard.model.Hand.LEFT
import xyz.intiluha.campusboard.model.Hand.RIGHT
import xyz.intiluha.campusboard.model.HoldType.BALL
import xyz.intiluha.campusboard.model.HoldType.CRIMP
import xyz.intiluha.campusboard.model.HoldType.JUG
import xyz.intiluha.campusboard.model.HoldType.SLOPER
import xyz.intiluha.campusboard.model.Label

class AttemptTest {
    @Test
    fun codes() {
        assertEquals("JL4", Attempt(JUG, LEFT, listOf(4)).code)
        assertEquals("CR355311", Attempt(CRIMP, RIGHT, listOf(3, 5, 5, 3, 1, 1)).code)
        assertEquals("1-3-5-5-3-1-1", Attempt.parse("CR355311").sequence)
        assertEquals("SL9ABC", Attempt(SLOPER, LEFT, listOf(9, 10, 11, 12)).code)
        assertEquals(listOf(9, 10, 11, 12), Attempt.parse("SL9ABC").moves)
    }

    @Test
    fun typingIsCleanedUp() {
        assertEquals("CR35", Attempt.parse("cr35").code)
        assertEquals("S", Attempt.parse("xs").code)
        assertEquals("SL3", Attempt.parse("SJL0-3 ").code)
        // Balls have eight rungs.
        assertEquals("BL38", Attempt.parse("BL39A8").code)
        assertEquals("", Attempt.parse("").code)
    }

    @Test
    fun complete() {
        assertFalse(Attempt.parse("S").complete)
        assertFalse(Attempt.parse("SR").complete)
        assertTrue(Attempt.parse("SR3").complete)
    }

    /** The example from the brief. */
    @Test
    fun taps() {
        var attempt = Attempt().tap(SLOPER, RIGHT, 3)
        assertEquals("SR3", attempt.code)
        attempt = attempt.tap(SLOPER, LEFT, 5)
        assertEquals("SR35", attempt.code)
        attempt = attempt.tap(CRIMP, LEFT, 2)
        assertEquals("CL2", attempt.code)
        // A typed hold type without a hand: the tap's side still decides.
        assertEquals("BR4", Attempt.parse("B").tap(BALL, RIGHT, 4).code)
    }

    @Test
    fun labels() {
        assertEquals(emptyList<Label>(), Attempt().labels())
        val start = listOf(Label(1, LEFT, 0), Label(1, RIGHT, 0))
        assertEquals(start, Attempt.parse("S").labels())
        assertEquals(start, Attempt.parse("SR").labels())
        // 1-2-3-2-1, left first: the hands alternate, and a side can carry several labels.
        assertEquals(
            start + listOf(Label(2, LEFT, 1), Label(3, RIGHT, 2), Label(2, LEFT, 3), Label(1, RIGHT, 4)),
            Attempt.parse("SL2321").labels(),
        )
    }
}
