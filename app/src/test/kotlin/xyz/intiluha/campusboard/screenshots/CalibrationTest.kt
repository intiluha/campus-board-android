package xyz.intiluha.campusboard.screenshots

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import xyz.intiluha.campusboard.R
import xyz.intiluha.campusboard.model.Board
import xyz.intiluha.campusboard.model.Hand
import xyz.intiluha.campusboard.model.HoldType
import xyz.intiluha.campusboard.model.Spot
import java.io.File

/**
 * For fitting the numbers in [Board] to a new photo: `just calibrate` writes
 * `app/build/calibration.png`, the photo at its own size with what the app believes about it
 * drawn on. Every pixel a tap would resolve is tinted (left sides blue, right sides red, odd and
 * even rungs in two shades) and every label position is marked with its rung number. The green
 * frame is the part kept on screen, the magenta ones the text line and the corner the timer
 * hangs from. When the tints cover the holds and the marks sit on them, the numbers are right.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class CalibrationTest {
    @Test
    fun calibration() {
        val photo = BitmapFactory.decodeResource(
            RuntimeEnvironment.getApplication().resources, R.drawable.board,
            BitmapFactory.Options().apply { inScaled = false },
        )
        assertEquals("Board.WIDTH is the photo's width", Board.WIDTH.toInt(), photo.width)
        assertEquals("Board.HEIGHT is the photo's height", Board.HEIGHT.toInt(), photo.height)

        val out = photo.copy(Bitmap.Config.ARGB_8888, true)
        for (y in 0 until out.height) for (x in 0 until out.width) {
            val spot = Board.hit(x.toFloat(), y.toFloat()) ?: continue
            val strength = if (spot.rung % 2 == 0) 0.25f else 0.45f
            val tint = if (spot.side == Hand.LEFT) Color.BLUE else Color.RED
            out.setPixel(x, y, blend(out.getPixel(x, y), tint, strength))
        }
        val canvas = Canvas(out)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; style = Paint.Style.STROKE; strokeWidth = 3f }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 30f; textAlign = Paint.Align.CENTER; isFakeBoldText = true }
        for (hold in HoldType.entries) for (side in Hand.entries) for (rung in 1..hold.rungs) {
            val (x, y) = Board.center(Spot(hold, side, rung))
            canvas.drawCircle(x, y, 24f, fill)
            canvas.drawCircle(x, y, 24f, edge)
            canvas.drawText(rung.toString(), x, y + 10f, text)
        }
        // The frame that is kept on screen, and where the text line and the timer's corner are.
        val frame = Paint().apply { color = Color.GREEN; style = Paint.Style.STROKE; strokeWidth = 4f }
        Board.KEEP.let { canvas.drawRect(it.left, it.top, it.right, it.bottom, frame) }
        frame.color = Color.MAGENTA
        Board.TEXT_LINE.let { canvas.drawRect(it.left, it.top, it.right, it.bottom, frame) }
        canvas.drawLine(Board.CORNER_RIGHT - 220f, Board.CORNER_TOP, Board.CORNER_RIGHT, Board.CORNER_TOP, frame)
        canvas.drawLine(Board.CORNER_RIGHT, Board.CORNER_TOP, Board.CORNER_RIGHT, Board.CORNER_TOP + 220f, frame)
        File("build/calibration.png").apply { parentFile!!.mkdirs() }.outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun blend(base: Int, tint: Int, t: Float): Int = Color.rgb(
        (Color.red(base) * (1 - t) + Color.red(tint) * t).toInt(),
        (Color.green(base) * (1 - t) + Color.green(tint) * t).toInt(),
        (Color.blue(base) * (1 - t) + Color.blue(tint) * t).toInt(),
    )
}
