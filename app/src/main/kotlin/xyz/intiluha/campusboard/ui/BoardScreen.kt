package xyz.intiluha.campusboard.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.intiluha.campusboard.R
import xyz.intiluha.campusboard.model.Attempt
import xyz.intiluha.campusboard.model.Board
import xyz.intiluha.campusboard.model.Spot
import kotlin.math.roundToInt

/** Everything drawn on the photo is sized as if the part of it that is kept on screen were this wide. */
private const val KEEP_WIDTH_DP = 360f
private val scrim = Color.Black.copy(alpha = 0.6f)
private val loggedGreen = Color(0xFF2E7D32)

/** A length on the photo, given in its pixels. */
private val Float.onPhoto: Dp get() = (this * KEEP_WIDTH_DP / Board.KEEP.width).dp

/**
 * The main screen: the board photo, with the attempt being entered shown twice, as the code in
 * the text field below the holds and as numbered circles on the holds. Both are views of [text].
 *
 * The photo fills the whole screen, behind the system bars too. How much of it shows depends on
 * the screen's shape, but the panel with the holds and the text line is always in view and as
 * large as fits ([Board.fit]). The photo does not change size for the keyboard. Only if the
 * keyboard would cover the text line does the photo slide up, by just as much as it takes to
 * keep the line in view.
 *
 * While [justLogged], the Log button is a white tick on green and takes no presses: the
 * confirmation that the attempt was saved.
 */
@Composable
fun BoardScreen(
    text: TextFieldValue,
    onText: (TextFieldValue) -> Unit,
    onTap: (Spot) -> Unit,
    onClear: () -> Unit,
    onLog: () -> Unit,
    justLogged: Boolean,
    rest: String,
    onHistory: () -> Unit,
    onBest: () -> Unit,
) {
    val attempt = remember(text.text) { Attempt.parse(text.text) }
    val tap by rememberUpdatedState(onTap)
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val bars = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val keyboard = WindowInsets.ime.getBottom(density)
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black).clipToBounds()) {
        val screenHeight = constraints.maxHeight
        val fit = Board.fit(
            constraints.maxWidth.toFloat(), screenHeight.toFloat(),
            bars.getLeft(density, direction).toFloat(), bars.getTop(density).toFloat(),
            bars.getRight(density, direction).toFloat(), bars.getBottom(density).toFloat(),
        )
        val lineBottom = fit.y + Board.TEXT_LINE.bottom * fit.scale
        val slide = (lineBottom - (screenHeight - keyboard)).coerceAtLeast(0f)
        CompositionLocalProvider(LocalDensity provides Density(fit.scale * Board.KEEP.width / KEEP_WIDTH_DP, 1f)) {
            Box(
                // The whole photo, larger than the screen and placed so that the right part of it shows.
                Modifier.layout { measurable, _ ->
                    val photo = measurable.measure(
                        Constraints.fixed((Board.WIDTH * fit.scale).roundToInt(), (Board.HEIGHT * fit.scale).roundToInt()),
                    )
                    layout(constraints.maxWidth, screenHeight) { photo.place(fit.x.roundToInt(), (fit.y - slide).roundToInt()) }
                }.testTag("board").pointerInput(Unit) {
                    detectTapGestures { at ->
                        Board.hit(at.x * Board.WIDTH / size.width, at.y * Board.HEIGHT / size.height)?.let { tap(it) }
                    }
                },
            ) {
                Image(painterResource(R.drawable.board), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                MoveLabels(attempt)
                // The bare plywood above the balls.
                Column(
                    Modifier.offset(Board.CORNER_RIGHT.onPhoto - 76.dp, Board.CORNER_TOP.onPhoto).width(76.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    Text(
                        rest,
                        Modifier.fillMaxWidth().background(scrim, RoundedCornerShape(8.dp)).padding(vertical = 5.dp),
                        color = Color.White,
                        style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 18.sp, textAlign = TextAlign.Center),
                    )
                    FilledTonalButton(onHistory, Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
                        Text("History", fontSize = 13.sp)
                    }
                    FilledTonalButton(onBest, Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
                        Text("Best", fontSize = 13.sp)
                    }
                }
                // Below the holds.
                Row(
                    Modifier.offset(Board.TEXT_LINE.left.onPhoto, Board.TEXT_LINE.top.onPhoto).width(Board.TEXT_LINE.width.onPhoto),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CodeField(text, onText, onLog, Modifier.weight(1f))
                    FilledTonalButton(onClear, enabled = text.text.isNotEmpty(), contentPadding = PaddingValues(horizontal = 12.dp)) {
                        Text("Clear", fontSize = 14.sp)
                    }
                    Button(
                        onLog,
                        enabled = attempt.complete && !justLogged,
                        colors = if (justLogged) ButtonDefaults.buttonColors(disabledContainerColor = loggedGreen) else ButtonDefaults.buttonColors(),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) {
                        // The label stays in the layout, unseen, so the button keeps its size under the tick.
                        Box(contentAlignment = Alignment.Center) {
                            Text("Log", Modifier.alpha(if (justLogged) 0f else 1f), fontSize = 14.sp)
                            if (justLogged) Icon(Icons.Default.Check, "Logged", Modifier.size(22.dp), tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CodeField(text: TextFieldValue, onText: (TextFieldValue) -> Unit, onDone: () -> Unit, modifier: Modifier) {
    val style = TextStyle(color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 22.sp, letterSpacing = 1.sp)
    BasicTextField(
        value = text,
        onValueChange = onText,
        modifier = modifier.testTag("code"),
        textStyle = style,
        singleLine = true,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Ascii,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        decorationBox = { field ->
            Box(
                Modifier.height(42.dp).background(scrim, RoundedCornerShape(8.dp)).padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (text.text.isEmpty()) Text("tap holds or type", color = Color.White.copy(alpha = 0.55f), fontSize = 15.sp)
                field()
            }
        },
    )
}

/** The numbered white circles. Labels that share a hold's side sit next to each other, overlapping when there are many. */
@Composable
private fun MoveLabels(attempt: Attempt) {
    val hold = attempt.hold ?: return
    val measurer = rememberTextMeasurer()
    val style = TextStyle(color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    Canvas(Modifier.fillMaxSize()) {
        val scale = size.width / Board.WIDTH
        val radius = 8.5.dp.toPx()
        attempt.labels().groupBy { it.rung to it.side }.forEach { (spot, labels) ->
            val (x, y) = Board.center(Spot(hold, spot.second, spot.first))
            val step = minOf(radius * 2 + 1.dp.toPx(), Board.room(hold) * scale / labels.size)
            labels.forEachIndexed { i, label ->
                val center = Offset(x * scale + (i - (labels.size - 1) / 2f) * step, y * scale)
                drawCircle(Color.White, radius, center)
                drawCircle(Color.Black, radius, center, style = Stroke(1.dp.toPx()))
                val number = measurer.measure(label.number.toString(), style)
                drawText(number, topLeft = Offset(center.x - number.size.width / 2f, center.y - number.size.height / 2f))
            }
        }
    }
}

/** The rest timer's text: time since the last log, or dashes before the first one. */
fun restText(millis: Long?): String {
    if (millis == null) return "–:––"
    val seconds = millis.coerceAtLeast(0) / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
