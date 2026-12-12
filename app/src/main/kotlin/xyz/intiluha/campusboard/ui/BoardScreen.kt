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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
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
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.intiluha.campusboard.R
import xyz.intiluha.campusboard.model.Attempt
import xyz.intiluha.campusboard.model.Board
import xyz.intiluha.campusboard.model.Spot

/** The photo is laid out as if it were always this wide, so everything on it keeps its place and proportion. */
private const val PHOTO_WIDTH_DP = 360f
/** Where the text line starts on the photo, and where the room it needs ends (its 48 dp buttons, and a little air). */
private const val TEXT_LINE_TOP_DP = 458f
private const val TEXT_LINE_BOTTOM_DP = TEXT_LINE_TOP_DP + 56f
private val scrim = Color.Black.copy(alpha = 0.6f)
private val loggedGreen = Color(0xFF2E7D32)

/**
 * The main screen: the board photo, with the attempt being entered shown twice, as the code in
 * the text field below the holds and as numbered circles on the holds. Both are views of [text].
 *
 * The photo keeps its proportions and sits at the top of the screen, so that what is left of the
 * screen is below it, where the keyboard opens. It does not change size for the keyboard. Only
 * if the keyboard would still cover the text line (a short screen, a tall keyboard) does the
 * photo slide up, by just as much as it takes to keep the line in view.
 *
 * While [justLogged], the Log button is a white tick on green and takes no presses: the
 * confirmation that the attempt was saved, and a guard against a double tap saving it twice.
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
) {
    val attempt = remember(text.text) { Attempt.parse(text.text) }
    val tap by rememberUpdatedState(onTap)
    val density = LocalDensity.current
    // How far the keyboard reaches above the navigation bar, which the padding below already keeps clear.
    val keyboard = (WindowInsets.ime.getBottom(density) - WindowInsets.navigationBars.getBottom(density)).coerceAtLeast(0)
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Color.Black).windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout)),
        contentAlignment = Alignment.TopCenter,
    ) {
        val available = constraints.maxHeight
        // The photo is as wide as the screen unless that makes it too tall.
        val photoWidth = minOf(constraints.maxWidth.toFloat(), available * Board.WIDTH / Board.HEIGHT)
        val lineBottom = (TEXT_LINE_BOTTOM_DP / PHOTO_WIDTH_DP * photoWidth).toInt()
        val slide = (keyboard - (available - lineBottom)).coerceAtLeast(0)
        BoxWithConstraints(Modifier.aspectRatio(Board.WIDTH / Board.HEIGHT).offset { IntOffset(0, -slide) }) {
            CompositionLocalProvider(LocalDensity provides Density(constraints.maxWidth / PHOTO_WIDTH_DP, 1f)) {
                Box(
                    Modifier.fillMaxSize().testTag("board").pointerInput(Unit) {
                        detectTapGestures { at ->
                            Board.hit(at.x * Board.WIDTH / size.width, at.y * Board.HEIGHT / size.height)?.let { tap(it) }
                        }
                    },
                ) {
                    Image(painterResource(R.drawable.board), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                    MoveLabels(attempt)
                    // The upper right corner of the photo is bare plywood.
                    Column(
                        Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 15.dp).width(76.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            rest,
                            Modifier.fillMaxWidth().background(scrim, RoundedCornerShape(8.dp)).padding(vertical = 5.dp),
                            color = Color.White,
                            style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 18.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                        )
                        FilledTonalButton(onHistory, Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
                            Text("History", fontSize = 13.sp)
                        }
                    }
                    // Below the holds: the lower third of the photo.
                    Row(
                        Modifier.align(Alignment.TopStart).padding(top = TEXT_LINE_TOP_DP.dp, start = 12.dp, end = 12.dp).fillMaxWidth(),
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
