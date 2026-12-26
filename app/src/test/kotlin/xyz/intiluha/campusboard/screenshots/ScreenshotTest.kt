package xyz.intiluha.campusboard.screenshots

import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.input.TextFieldValue
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import xyz.intiluha.campusboard.data.Entry
import xyz.intiluha.campusboard.model.Best
import xyz.intiluha.campusboard.ui.BestPicture
import xyz.intiluha.campusboard.ui.BestScreen
import xyz.intiluha.campusboard.ui.BoardScreen
import xyz.intiluha.campusboard.ui.CampusBoardTheme
import xyz.intiluha.campusboard.ui.HistoryScreen
import java.io.File

/**
 * Renders the README screenshots (`docs/screenshots/`) from the real screens.
 * Not part of the normal test run: `just screenshots`.
 *
 * A phone of 360x740 dp, saved 540 px wide.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h740dp-night-xxhdpi")
class ScreenshotTest {
    /** The compose rule starts a bare activity, which the app's manifest does not declare. */
    @get:Rule(order = 0)
    val activity = object : ExternalResource() {
        override fun before() {
            val app = RuntimeEnvironment.getApplication()
            shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app.packageName, ComponentActivity::class.java.name))
        }
    }

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun show(content: @Composable () -> Unit) = compose.setContent { CampusBoardTheme(content) }

    private fun save(name: String) {
        compose.waitForIdle()
        compose.onRoot().captureRoboImage(
            File("../docs/screenshots/$name.png"),
            RoborazziOptions(recordOptions = RoborazziOptions.RecordOptions(resizeScale = 0.5)),
        )
    }

    private fun board(code: String, rest: String, justLogged: Boolean = false) =
        show { BoardScreen(TextFieldValue(code), {}, {}, {}, {}, justLogged, rest, {}, {}) }

    /** 1-3-5 on slopers, right hand first. */
    @Test
    fun board() {
        board("SR35", "1:42")
        save("board")
    }

    /** A ladder up and down on balls: several labels on one hold. */
    @Test
    fun repeats() {
        board("BL23432", "0:07")
        save("repeats")
    }

    /** The second after Log: the text is cleared, the button is a tick and the rest timer has restarted. Not in the README. */
    @Test
    fun logged() {
        board("", "0:00", justLogged = true)
        save("logged")
    }

    /** The two seconds after a log that made it into the Best tables. Not in the README. */
    @Test
    fun bestPopup() {
        show {
            BoardScreen(TextFieldValue(""), {}, {}, {}, {}, true, "0:00", {}, {})
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { BestPicture() }
        }
        save("best-popup")
    }

    private val sample = """
        2026-12-09T18:31:12+01:00 JL3579B
        2026-12-09T18:35:40+01:00 JR3579B
        2026-12-09T18:40:02+01:00 JL4
        2026-12-09T18:44:26+01:00 JR4
        2026-12-09T18:49:51+01:00 CL355311
        2026-12-09T18:55:03+01:00 CR355311
        2026-12-09T18:59:37+01:00 CL45
        2026-12-12T17:02:30+01:00 SL2321
        2026-12-12T17:05:14+01:00 SR2321
        2026-12-12T17:09:47+01:00 SR35
        2026-12-12T17:13:20+01:00 SR35
        2026-12-12T17:17:05+01:00 SL35
        2026-12-12T17:21:58+01:00 SR36
        2026-12-12T17:27:33+01:00 BL23432
    """.trimIndent().lines().mapNotNull(Entry::parse)

    @Test
    fun history() {
        show { HistoryScreen(sample, {}, {}, {}, {}, {}) }
        save("history")
    }

    /** Balls have nothing right first, and crimps right first nothing from 1-4. */
    @Test
    fun best() {
        show { BestScreen(Best.of(sample.map { it.attempt })) {} }
        save("best")
    }
}
