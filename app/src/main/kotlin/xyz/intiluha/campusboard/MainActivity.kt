package xyz.intiluha.campusboard

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.coroutines.delay
import xyz.intiluha.campusboard.data.HistoryStore
import xyz.intiluha.campusboard.model.Attempt
import xyz.intiluha.campusboard.model.Best
import xyz.intiluha.campusboard.ui.BestPopup
import xyz.intiluha.campusboard.ui.BestScreen
import xyz.intiluha.campusboard.ui.BoardScreen
import xyz.intiluha.campusboard.ui.CampusBoardTheme
import xyz.intiluha.campusboard.ui.HistoryScreen
import xyz.intiluha.campusboard.ui.restText
import java.io.File
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val history = HistoryStore(File(filesDir, "history.txt"))
        setContent { CampusBoardTheme { App(history) } }
    }
}

private enum class Screen { BOARD, HISTORY, BEST }

@Composable
private fun App(history: HistoryStore) {
    var screen by rememberSaveable { mutableStateOf(Screen.BOARD) }
    var text by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    // Wall-clock time of the last log in this session, 0 before the first: what the rest timer counts from.
    var lastLog by rememberSaveable { mutableStateOf(0L) }

    fun setCode(code: String) {
        text = TextFieldValue(code, TextRange(code.length))
    }

    // The photo runs under the system bars and is light there; the other screens are dark.
    val activity = LocalContext.current as? ComponentActivity
    LaunchedEffect(screen) {
        val bars = if (screen != Screen.BOARD) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        activity?.enableEdgeToEdge(bars, bars)
    }

    if (screen != Screen.BOARD) {
        val back = { screen = Screen.BOARD }
        BackHandler(onBack = back)
        if (screen == Screen.HISTORY) HistoryPage(history, back) else BestScreen(history.entries.collectAsState().value, back)
        return
    }

    // Counts the logs made while this screen is up; each one shows the tick on the Log button for a second.
    var logs by remember { mutableIntStateOf(0) }
    var justLogged by remember { mutableStateOf(false) }
    LaunchedEffect(logs) {
        if (logs == 0) return@LaunchedEffect
        justLogged = true
        try {
            delay(1000)
        } finally {
            justLogged = false
        }
    }
    // Likewise for the logs that made it into the Best tables: each shows the cheer for two seconds.
    var bests by remember { mutableIntStateOf(0) }
    var cheer by remember { mutableStateOf(false) }
    LaunchedEffect(bests) {
        if (bests == 0) return@LaunchedEffect
        cheer = true
        try {
            delay(2000)
        } finally {
            cheer = false
        }
    }
    val view = LocalView.current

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
            text = if (code == typed.text) typed else TextFieldValue(code, TextRange(code.length))
        },
        onTap = { spot ->
            setCode(Attempt.parse(text.text).tap(spot.hold, spot.side, spot.rung).code)
        },
        onClear = { setCode("") },
        onLog = {
            val attempt = Attempt.parse(text.text)
            // Not while the tick is up: the keyboard's Done key gets here too.
            if (attempt.complete && !justLogged) {
                if (Best.improves(history.entries.value.map { it.attempt }, attempt)) bests++
                history.log(attempt)
                lastLog = System.currentTimeMillis()
                // The line is cleared for the next attempt.
                setCode("")
                logs++
                // A tick to feel, for when the eyes are elsewhere. Needs no permission.
                view.performHapticFeedback(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS,
                )
            }
        },
        justLogged = justLogged,
        rest = restText(if (lastLog == 0L) null else now - lastLog),
        onHistory = { screen = Screen.HISTORY },
        onBest = { screen = Screen.BEST },
    )
    BestPopup(cheer)
}

/**
 * The history screen with its file actions. Export and import go through the system's file
 * picker, which hands the app the one file the user chose: no storage permission is involved.
 */
@Composable
private fun HistoryPage(history: HistoryStore, onBack: () -> Unit) {
    val context = LocalContext.current
    val entries by history.entries.collectAsState()
    fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            // "wt": truncate, in case the picker was pointed at an existing, longer file.
            context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(history.exportCsv().toByteArray()) }
        }.fold({ toast("Exported ${attempts(entries.size)}") }, { toast("Export failed: ${it.message}") })
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            history.importCsv(context.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() })
        }.fold({ toast(if (it == 0) "Nothing new in that file" else "Imported ${attempts(it)}") }, { toast("Import failed: ${it.message}") })
    }
    HistoryScreen(
        entries,
        onBack = onBack,
        // Any type: file managers disagree on what a .csv is.
        onImport = { import.launch(arrayOf("*/*")) },
        onExport = { export.launch("campus-board-${LocalDate.now()}.csv") },
        onErase = { runCatching { history.erase() }.onFailure { toast("Erase failed: ${it.message}") } },
        onDelete = { entry -> runCatching { history.delete(entry) }.onFailure { toast("Delete failed: ${it.message}") } },
    )
}

private fun attempts(n: Int) = if (n == 1) "1 attempt" else "$n attempts"
