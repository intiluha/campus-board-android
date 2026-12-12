package xyz.intiluha.campusboard

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.coroutines.delay
import xyz.intiluha.campusboard.data.HistoryStore
import xyz.intiluha.campusboard.model.Attempt
import xyz.intiluha.campusboard.ui.BoardScreen
import xyz.intiluha.campusboard.ui.CampusBoardTheme
import xyz.intiluha.campusboard.ui.HistoryScreen
import xyz.intiluha.campusboard.ui.restText
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        val history = HistoryStore(File(filesDir, "history.txt"))
        setContent { CampusBoardTheme { App(history) } }
    }
}

@Composable
private fun App(history: HistoryStore) {
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var text by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    // The text is the attempt just logged. It stays, so that a repeat is one more press of Log,
    // but the next tap on a hold starts a new attempt instead of adding a move to it.
    var logged by rememberSaveable { mutableStateOf(false) }
    // Wall-clock time of the last log in this session, 0 before the first: what the rest timer counts from.
    var lastLog by rememberSaveable { mutableStateOf(0L) }

    fun setCode(code: String) {
        text = TextFieldValue(code, TextRange(code.length))
        logged = false
    }

    if (showHistory) {
        BackHandler { showHistory = false }
        val entries by history.entries.collectAsState()
        HistoryScreen(entries, onBack = { showHistory = false })
        return
    }

    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(200)
        }
    }
    BoardScreen(
        text = text,
        onText = { typed ->
            // Typing is cleaned up as it goes: upper case, and only what a code can hold.
            val code = Attempt.parse(typed.text).code
            if (code != text.text) logged = false
            text = if (code == typed.text) typed else TextFieldValue(code, TextRange(code.length))
        },
        onTap = { spot ->
            val current = if (logged) Attempt() else Attempt.parse(text.text)
            setCode(current.tap(spot.hold, spot.side, spot.rung).code)
        },
        onClear = { setCode("") },
        onLog = {
            val attempt = Attempt.parse(text.text)
            if (attempt.complete) {
                history.log(attempt)
                lastLog = System.currentTimeMillis()
                logged = true
            }
        },
        rest = restText(if (lastLog == 0L) null else now - lastLog),
        onHistory = { showHistory = true },
    )
}
