package xyz.intiluha.campusboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
        assertEquals(Spot(SLOPER, LEFT, 12), Board.hit(600f, 674f))
        assertEquals(Spot(SLOPER, RIGHT, 3), Board.hit(700f, 1564f))
        assertEquals(Spot(JUG, LEFT, 1), Board.hit(840f, 1759f))
        assertEquals(Spot(JUG, RIGHT, 8), Board.hit(960f, 1067f))
        assertEquals(Spot(CRIMP, LEFT, 2), Board.hit(1090f, 1656f))
        assertEquals(Spot(CRIMP, RIGHT, 9), Board.hit(1200f, 972f))
        assertEquals(Spot(BALL, LEFT, 8), Board.hit(1302f, 1063f))
        assertEquals(Spot(BALL, RIGHT, 1), Board.hit(1493f, 1759f))
    }

    @Test
    fun misses() {
        // The middle column of balls, top and bottom.
        assertNull(Board.hit(1393f, 1113f))
        assertNull(Board.hit(1402f, 1708f))
        // Bare plywood above the balls and below the holds, and the wall.
        assertNull(Board.hit(1400f, 700f))
        assertNull(Board.hit(900f, 1950f))
        assertNull(Board.hit(1700f, 1500f))
        assertNull(Board.hit(300f, 1200f))
    }

    /**
     * On phones from 16:9 to 21:9, small and large, and on tablets, with ordinary system bars:
     * the photo covers the whole screen and the kept part lies between the bars.
     */
    @Test
    fun fitsScreens() {
        val screens = listOf(360 to 640, 360 to 720, 360 to 800, 384 to 854, 393 to 873, 412 to 915, 360 to 840, 320 to 568, 600 to 960, 800 to 1280, 768 to 1024, 673 to 841)
        for ((w, h) in screens) for ((top, bottom) in listOf(24f to 48f, 48f to 24f, 0f to 0f)) {
            val fit = Board.fit(w.toFloat(), h.toFloat(), top = top, bottom = bottom)
            val at = "$w x $h, bars $top/$bottom"
            assertTrue("$at: left edge", fit.x <= 0f)
            assertTrue("$at: top edge", fit.y <= 0f)
            assertTrue("$at: right edge", fit.x + Board.WIDTH * fit.scale >= w)
            assertTrue("$at: bottom edge", fit.y + Board.HEIGHT * fit.scale >= h)
            assertTrue("$at: keep left", fit.x + Board.KEEP.left * fit.scale >= -0.01f)
            assertTrue("$at: keep right", fit.x + Board.KEEP.right * fit.scale <= w + 0.01f)
            assertTrue("$at: keep top", fit.y + Board.KEEP.top * fit.scale >= top - 0.01f)
            assertTrue("$at: keep bottom", fit.y + Board.KEEP.bottom * fit.scale <= h - bottom + 0.01f)
        }
    }

    /** On a screen no photo of this shape can cover, a very long one, the holds still come first. */
    @Test
    fun holdsBeforeCover() {
        val fit = Board.fit(300f, 1000f)
        assertTrue(fit.x + Board.KEEP.left * fit.scale >= -0.01f)
        assertTrue(fit.x + Board.KEEP.right * fit.scale <= 300.01f)
        assertTrue(fit.y + Board.KEEP.top * fit.scale >= -0.01f)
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
