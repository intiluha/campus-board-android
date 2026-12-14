package xyz.intiluha.campusboard.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.intiluha.campusboard.data.Entry
import xyz.intiluha.campusboard.model.Best
import xyz.intiluha.campusboard.model.Hand
import xyz.intiluha.campusboard.model.HoldType

/**
 * The best of the history, as two tables of hold type by first hand: the biggest first move, and
 * the biggest two moves. A cell of the second table lists every way the top rung was reached,
 * which is usually one.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BestScreen(entries: List<Entry>, onBack: () -> Unit) {
    val attempts = remember(entries) { entries.map { it.attempt } }
    val first = remember(attempts) { Best.firstMove(attempts) }
    val two = remember(attempts) { Best.twoMoves(attempts) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Best") },
                navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Table("Biggest first move") { cell -> listOfNotNull(first[cell]?.let { "1-$it" }) }
            Table("Biggest two moves") { cell -> two[cell].orEmpty().map { (x, y) -> "1-$x-$y" } }
        }
    }
}

/** A table of hold types down and first hands across; [lines] gives what a cell shows, nothing for an empty one. */
@Composable
private fun Table(title: String, lines: (Pair<HoldType, Hand>) -> List<String>) {
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
    Text(title, Modifier.padding(top = 20.dp, bottom = 8.dp), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text("", Modifier.weight(1f))
        Hand.entries.forEach { hand ->
            Text(hand.label.replaceFirstChar { it.uppercase() } + " first", Modifier.weight(1f), color = dim, fontSize = 14.sp)
        }
    }
    HoldType.entries.forEach { hold ->
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(hold.label, Modifier.weight(1f), color = dim)
            Hand.entries.forEach { hand ->
                val cell = lines(hold to hand)
                Column(Modifier.weight(1f)) {
                    if (cell.isEmpty()) Text("–", color = dim)
                    cell.forEach { Text(it, fontSize = 18.sp, fontWeight = FontWeight.Medium) }
                }
            }
        }
    }
}
