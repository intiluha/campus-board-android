package xyz.intiluha.campusboard.model

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/** A hold's side on a rung: what a tap on the photo resolves to. */
data class Spot(val hold: HoldType, val side: Hand, val rung: Int)

/**
 * Where the holds are on the photo (`res/drawable-nodpi/board.jpg`), in its pixels. Measured by
 * eye off the image; the photo is slightly in perspective, so every position is interpolated
 * between the bottom rung and the top one.
 */
object Board {
    const val WIDTH = 2000f
    const val HEIGHT = 2656f

    /** A rectangle on the photo. */
    data class Area(val left: Float, val top: Float, val right: Float, val bottom: Float) {
        val width: Float get() = right - left
        val height: Float get() = bottom - top
    }

    /**
     * What has to stay on screen whatever the screen's shape: the panel with the holds, and the
     * strip of bare plywood under it where the text line goes. The rest of the photo is there to
     * fill the screen around this.
     */
    val KEEP = Area(516f, 558f, 1550f, 2056f)

    /** Where the text line with its buttons goes: its left and right ends and its top. */
    val TEXT_LINE = Area(566f, 1890f, 1500f, 2040f)

    /** The top right corner of the bare plywood above the balls, where the timer and the History button hang from. */
    const val CORNER_RIGHT = 1522f
    const val CORNER_TOP = 646f

    /** How the photo is laid on a screen: its pixels are scaled by [scale] and its top left corner is at ([x], [y]). */
    data class Fit(val scale: Float, val x: Float, val y: Float)

    /**
     * Lays the photo on a screen of [width] by [height] whose edges are taken by system bars
     * ([left], [top], [right], [bottom]). [KEEP] is made as large as fits between the bars, and
     * the photo is then moved so that it covers the whole screen, bars included, with [KEEP] as
     * near the top as that allows (the keyboard comes from below). On a screen so wide or so tall
     * that both cannot be had, [KEEP] stays in view and the photo does not reach every edge.
     */
    fun fit(width: Float, height: Float, left: Float = 0f, top: Float = 0f, right: Float = 0f, bottom: Float = 0f): Fit {
        val scale = minOf((width - left - right) / KEEP.width, (height - top - bottom) / KEEP.height)
        // Along one axis: start from the wanted position, pull the photo over both screen edges
        // if it is long enough, and last, with priority, pull KEEP between the bars.
        fun place(wanted: Float, screen: Float, photo: Float, barStart: Float, barEnd: Float, keepStart: Float, keepEnd: Float): Float {
            var at = wanted
            if (photo * scale >= screen) at = at.coerceIn(screen - photo * scale, 0f)
            // Not coerceIn: where KEEP fits exactly, rounding can put the two bounds a hair the wrong way round.
            return at.coerceAtMost(screen - barEnd - keepEnd * scale).coerceAtLeast(barStart - keepStart * scale)
        }
        val centred = left + (width - left - right - KEEP.width * scale) / 2 - KEEP.left * scale
        return Fit(
            scale,
            place(centred, width, WIDTH, left, right, KEEP.left, KEEP.right),
            place(top - KEEP.top * scale, height, HEIGHT, top, bottom, KEEP.top, KEEP.bottom),
        )
    }

    /** A column of rungs: the centre of the bottom rung and of the top one. */
    private class Column(val rungs: Int, val x1: Float, val y1: Float, val xTop: Float, val yTop: Float) {
        private fun t(rung: Int) = (rung - 1f) / (rungs - 1)
        fun x(rung: Int) = x1 + (xTop - x1) * t(rung)
        fun y(rung: Int) = y1 + (yTop - y1) * t(rung)

        /** The rung whose band [y] falls in, or null above the top rung or below the bottom one. */
        fun rungAt(y: Float): Int? = ((y1 - y) / (y1 - yTop) * (rungs - 1)).roundToInt().plus(1).takeIf { it in 1..rungs }
    }

    /** The three columns of bars, by their left and right ends. */
    private val bars: Map<HoldType, Pair<Column, Column>> = mapOf(
        HoldType.SLOPER to (Column(12, 528f, 1762f, 542f, 674f) to Column(12, 758f, 1762f, 768f, 674f)),
        HoldType.JUG to (Column(12, 780f, 1759f, 788f, 672f) to Column(12, 1008f, 1759f, 1012f, 672f)),
        HoldType.CRIMP to (Column(12, 1032f, 1754f, 1036f, 679f) to Column(12, 1258f, 1754f, 1256f, 679f)),
    )

    /** The outer columns of balls, one per hand. The middle column is not used. */
    private val balls: Map<Hand, Column> = mapOf(
        Hand.LEFT to Column(8, 1308f, 1762f, 1302f, 1063f),
        Hand.RIGHT to Column(8, 1493f, 1759f, 1486f, 1066f),
    )
    private const val BALL_RADIUS = 46f
    private const val BAR_MARGIN = 7f

    /** The point a label for this spot is centred on. */
    fun center(spot: Spot): Pair<Float, Float> = when (spot.hold) {
        HoldType.BALL -> balls.getValue(spot.side).let { it.x(spot.rung) to it.y(spot.rung) }
        else -> bars.getValue(spot.hold).let { (l, r) ->
            val at = if (spot.side == Hand.LEFT) 0.25f else 0.75f
            (l.x(spot.rung) + (r.x(spot.rung) - l.x(spot.rung)) * at) to l.y(spot.rung)
        }
    }

    /** How much width the labels of one spot may take up together. */
    fun room(hold: HoldType): Float = if (hold == HoldType.BALL) 84f else 108f

    /** What is at ([x], [y]) on the photo, if anything that can be tapped. */
    fun hit(x: Float, y: Float): Spot? {
        for ((hold, ends) in bars) {
            val (l, r) = ends
            val rung = l.rungAt(y) ?: continue
            if (x < l.x(rung) - BAR_MARGIN || x > r.x(rung) + BAR_MARGIN) continue
            return Spot(hold, if (x < (l.x(rung) + r.x(rung)) / 2) Hand.LEFT else Hand.RIGHT, rung)
        }
        for ((side, column) in balls) {
            val rung = column.rungAt(y) ?: continue
            if (abs(x - column.x(rung)) <= BALL_RADIUS && hypot(x - column.x(rung), y - column.y(rung)) <= BALL_RADIUS * 1.2f) {
                return Spot(HoldType.BALL, side, rung)
            }
        }
        return null
    }
}
