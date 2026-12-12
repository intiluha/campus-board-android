package xyz.intiluha.campusboard.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.intiluha.campusboard.data.Entry
import xyz.intiluha.campusboard.data.byDay
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayFormat = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)
private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

/** Every logged attempt as a table, a section per day, latest first. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HistoryScreen(
    entries: List<Entry>,
    onBack: () -> Unit,
    onImport: () -> Unit,
    onExport: () -> Unit,
    onErase: () -> Unit,
    onDelete: (Entry) -> Unit,
) {
    val days = remember(entries) { entries.byDay() }
    var confirmErase by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf<Entry?>(null) }
    confirmDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete this attempt?") },
            text = { Text("${entry.attempt.code}, logged ${entry.time.format(dayFormat)} at ${entry.time.format(timeFormat)}.") },
            confirmButton = {
                TextButton({ confirmDelete = null; onDelete(entry) }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton({ confirmDelete = null }) { Text("Cancel") } },
        )
    }
    if (confirmErase) {
        AlertDialog(
            onDismissRequest = { confirmErase = false },
            title = { Text("Erase the history?") },
            text = { Text("All ${entries.size} logged attempts will be deleted from this phone. Export first to keep a copy.") },
            confirmButton = {
                TextButton({ confirmErase = false; onErase() }) { Text("Erase", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton({ confirmErase = false }) { Text("Cancel") } },
        )
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("History") },
                navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = {
                    TextButton(onImport) { Text("Import") }
                    TextButton(onExport, enabled = entries.isNotEmpty()) { Text("Export") }
                    TextButton({ confirmErase = true }, enabled = entries.isNotEmpty()) { Text("Erase") }
                },
            )
        },
    ) { padding ->
        if (days.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Nothing logged yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return@Scaffold
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = padding) {
            days.forEach { (day, attempts) ->
                stickyHeader(key = day.toString()) {
                    Row(
                        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Text(day.format(dayFormat), Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        Text(attempts.size.toString(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                items(attempts) { entry ->
                    val attempt = entry.attempt
                    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 3.dp, bottom = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(entry.time.format(timeFormat), Modifier.width(52.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 15.sp)
                        // The end padding keeps a long code, which wraps, clear of the next column.
                        Text(attempt.code, Modifier.weight(1f).padding(end = 10.dp), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                        Text(attempt.hold!!.label, Modifier.width(58.dp), fontSize = 15.sp)
                        Text(attempt.first!!.code.toString(), Modifier.width(22.dp), fontSize = 15.sp)
                        Text(attempt.sequence, Modifier.weight(1.2f), fontSize = 15.sp)
                        IconButton({ confirmDelete = entry }, Modifier.size(40.dp)) {
                            Icon(Icons.Default.Delete, "Delete", Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
