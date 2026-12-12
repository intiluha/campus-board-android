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
    const val WIDTH = 734f
    const val HEIGHT = 1280f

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
        HoldType.SLOPER to (Column(12, 11f, 822f, 10f, 45f) to Column(12, 180f, 822f, 176f, 45f)),
        HoldType.JUG to (Column(12, 193f, 822f, 188f, 42f) to Column(12, 358f, 822f, 352f, 42f)),
        HoldType.CRIMP to (Column(12, 376f, 819f, 366f, 46f) to Column(12, 540f, 819f, 525f, 46f)),
    )

    /** The outer columns of balls, one per hand. The middle column is not used. */
    private val balls: Map<Hand, Column> = mapOf(
        Hand.LEFT to Column(8, 575f, 819f, 564f, 321f),
        Hand.RIGHT to Column(8, 709f, 816f, 692f, 319f),
    )
    private const val BALL_RADIUS = 34f
    private const val BAR_MARGIN = 5f

    /** The point a label for this spot is centred on. */
    fun center(spot: Spot): Pair<Float, Float> = when (spot.hold) {
        HoldType.BALL -> balls.getValue(spot.side).let { it.x(spot.rung) to it.y(spot.rung) }
        else -> bars.getValue(spot.hold).let { (l, r) ->
            val at = if (spot.side == Hand.LEFT) 0.25f else 0.75f
            (l.x(spot.rung) + (r.x(spot.rung) - l.x(spot.rung)) * at) to l.y(spot.rung)
        }
    }

    /** How much width the labels of one spot may take up together. */
    fun room(hold: HoldType): Float = if (hold == HoldType.BALL) 58f else 78f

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
