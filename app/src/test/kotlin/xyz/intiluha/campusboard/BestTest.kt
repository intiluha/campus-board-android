package xyz.intiluha.campusboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import xyz.intiluha.campusboard.model.Attempt
import xyz.intiluha.campusboard.model.Best
import xyz.intiluha.campusboard.model.Hand.LEFT
import xyz.intiluha.campusboard.model.Hand.RIGHT
import xyz.intiluha.campusboard.model.HoldType.CRIMP
import xyz.intiluha.campusboard.model.HoldType.JUG
import xyz.intiluha.campusboard.model.HoldType.SLOPER

class BestTest {
    private fun attempts(vararg codes: String) = codes.map(Attempt::parse)

    @Test
    fun firstMove() {
        // The first move counts whatever follows it, and each hold type and hand has its own best.
        val best = Best.firstMove(attempts("JR3", "JR46", "JR4", "JL2", "SR5", "JR29"))
        assertEquals(mapOf((JUG to RIGHT) to 4, (JUG to LEFT) to 2, (SLOPER to RIGHT) to 5), best)
        assertEquals(emptyMap<Any, Any>(), Best.firstMove(emptyList()))
    }

    @Test
    fun improves() {
        val before = attempts("JR36", "JR4")
        // A repeat, a lesser attempt, and a longer one that starts like the best.
        assertFalse(Best.improves(before, Attempt.parse("JR36")))
        assertFalse(Best.improves(before, Attempt.parse("JR35")))
        assertFalse(Best.improves(before, Attempt.parse("JR368")))
        assertFalse(Best.improves(before, Attempt.parse("JR4")))
        // A bigger first move, a higher second one, another way to the same rung, a new cell.
        assertTrue(Best.improves(before, Attempt.parse("JR5")))
        assertTrue(Best.improves(before, Attempt.parse("JR37")))
        assertTrue(Best.improves(before, Attempt.parse("JR26")))
        assertTrue(Best.improves(before, Attempt.parse("JL2")))
        assertTrue(Best.improves(emptyList(), Attempt.parse("SL2")))
    }

    @Test
    fun twoMoves() {
        val best = Best.twoMoves(
            // Rung 6 twice by 1-3, once by 1-4; 1-5-5 is lower, and one move is not two.
            attempts("JR36", "JR46", "JR367", "JR55", "JR9", "CL35", "CL34", "SL4"),
        )
        assertEquals(mapOf((JUG to RIGHT) to listOf(4 to 6, 3 to 6), (CRIMP to LEFT) to listOf(3 to 5)), best)
    }
}
