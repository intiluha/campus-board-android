package xyz.intiluha.campusboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import xyz.intiluha.campusboard.model.Attempt
import xyz.intiluha.campusboard.model.Best
import xyz.intiluha.campusboard.model.Best.Row
import xyz.intiluha.campusboard.model.Best.Table
import xyz.intiluha.campusboard.model.Hand.LEFT
import xyz.intiluha.campusboard.model.Hand.RIGHT
import xyz.intiluha.campusboard.model.HoldType.BALL
import xyz.intiluha.campusboard.model.HoldType.CRIMP
import xyz.intiluha.campusboard.model.HoldType.JUG

class BestTest {
    private fun best(vararg codes: String) = Best.of(codes.map(Attempt::parse))

    @Test
    fun tables() {
        // Jugs both hands, with 1-3 and 1-5 followed up by the right one only; crimps left hand only; no slopers or balls.
        // Only the second move counts in a "from" row, whatever follows it.
        val tables = best("CL35", "CL34", "JR36", "JR46", "JR3579", "JR55", "JR9", "JL4", "JL45").tables()
        assertEquals(
            listOf(
                Table(
                    JUG,
                    listOf(
                        Row(null, mapOf(LEFT to 4, RIGHT to 9)),
                        Row(3, mapOf(RIGHT to 6)),
                        Row(4, mapOf(LEFT to 5, RIGHT to 6)),
                        Row(5, mapOf(RIGHT to 5)),
                    ),
                ),
                Table(CRIMP, listOf(Row(null, mapOf(LEFT to 3)), Row(3, mapOf(LEFT to 5)))),
            ),
            tables,
        )
        assertEquals(emptyList<Table>(), Best().tables())
    }

    @Test
    fun improvedBy() {
        val before = best("JR36", "JR4")
        // A repeat, a lesser attempt, and a longer one that starts like the best.
        assertFalse(before.improvedBy(Attempt.parse("JR36")))
        assertFalse(before.improvedBy(Attempt.parse("JR35")))
        assertFalse(before.improvedBy(Attempt.parse("JR368")))
        assertFalse(before.improvedBy(Attempt.parse("JR4")))
        // A bigger first move, a higher second one, a first second move from 1-2, a new hand.
        assertTrue(before.improvedBy(Attempt.parse("JR5")))
        assertTrue(before.improvedBy(Attempt.parse("JR37")))
        assertTrue(before.improvedBy(Attempt.parse("JR25")))
        assertTrue(before.improvedBy(Attempt.parse("JL2")))
        assertTrue(Best().improvedBy(Attempt.parse("SL2")))
    }

    @Test
    fun tryNext() {
        fun next(vararg codes: String) = best(*codes).tryNext(JUG, LEFT)
        assertEquals(listOf(listOf(2)), next())
        assertEquals(listOf(listOf(3), listOf(2, 2)), next("JL2"))
        assertEquals(listOf(listOf(3)), next("JL2", "JL23"))
        // 1-2-4 left first is harder than 1-3 right first, which is no record after JR5.
        assertEquals(listOf(listOf(3), listOf(2, 4)), next("JL23", "JR5", "CL6"))
        // 1-3-3 is harder than 1-2-2.
        assertEquals(listOf(listOf(4), listOf(2, 2)), next("JL3"))
        // After 1-2-2, 1-2-3 left first is harder than 1-2 right first; 1-3-3 is next.
        assertEquals(listOf(listOf(4), listOf(3, 3)), next("JL3", "JL22"))
        // CR25 is harder than CR2 and than CL4, which is still a record; with the same hand first only, it would be next.
        val crimps = best("CL3", "CR4", "CR24")
        assertEquals(listOf(listOf(5), listOf(3, 3)), crimps.tryNext(CRIMP, RIGHT))
        assertEquals(listOf(listOf(4), listOf(2, 2)), crimps.tryNext(CRIMP, LEFT))
        // Nothing beyond the top rung, rung 8 on the balls.
        assertEquals(listOf(listOf(2, 2)), best("BL8").tryNext(BALL, LEFT))
        assertEquals(listOf(listOf(3, 3)), best("BL8", "BL28").tryNext(BALL, LEFT))
        assertEquals(emptyList<List<Int>>(), best(*(2..8).map { "BL${it}8" }.toTypedArray()).tryNext(BALL, LEFT))
    }

    @Test
    fun addingOneByOne() {
        val codes = listOf("JR36", "JR4", "JR35", "CL2", "JR37", "JL5", "CL29")
        assertEquals(best(*codes.toTypedArray()), codes.map(Attempt::parse).fold(Best(), Best::plus))
    }
}
