package xyz.intiluha.campusboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import xyz.intiluha.campusboard.model.Board
import xyz.intiluha.campusboard.model.Hand
import xyz.intiluha.campusboard.model.Hand.LEFT
import xyz.intiluha.campusboard.model.Hand.RIGHT
import xyz.intiluha.campusboard.model.HoldType
import xyz.intiluha.campusboard.model.HoldType.BALL
import xyz.intiluha.campusboard.model.HoldType.CRIMP
import xyz.intiluha.campusboard.model.HoldType.JUG
import xyz.intiluha.campusboard.model.HoldType.SLOPER
import xyz.intiluha.campusboard.model.Spot

class BoardTest {
    /** Points picked off the photo. */
    @Test
    fun hits() {
        assertEquals(Spot(SLOPER, LEFT, 12), Board.hit(40f, 45f))
        assertEquals(Spot(SLOPER, RIGHT, 3), Board.hit(140f, 677f))
        assertEquals(Spot(JUG, LEFT, 1), Board.hit(220f, 822f))
        assertEquals(Spot(JUG, RIGHT, 8), Board.hit(330f, 322f))
        assertEquals(Spot(CRIMP, LEFT, 2), Board.hit(400f, 746f))
        assertEquals(Spot(CRIMP, RIGHT, 9), Board.hit(500f, 253f))
        assertEquals(Spot(BALL, LEFT, 8), Board.hit(564f, 322f))
        assertEquals(Spot(BALL, RIGHT, 1), Board.hit(709f, 816f))
    }

    @Test
    fun misses() {
        // The middle column of balls, top and bottom.
        assertNull(Board.hit(628f, 353f))
        assertNull(Board.hit(642f, 778f))
        // Bare plywood: the upper right corner, and below the holds.
        assertNull(Board.hit(620f, 120f))
        assertNull(Board.hit(100f, 900f))
        assertNull(Board.hit(600f, 1000f))
    }

    /** Every spot's label sits where a tap resolves to that spot. */
    @Test
    fun centersHitTheirSpot() {
        for (hold in HoldType.entries) for (side in Hand.entries) for (rung in 1..hold.rungs) {
            val spot = Spot(hold, side, rung)
            val (x, y) = Board.center(spot)
            assertEquals(spot, Board.hit(x, y))
        }
    }
}
