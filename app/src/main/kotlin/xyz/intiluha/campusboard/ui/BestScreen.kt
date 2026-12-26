package xyz.intiluha.campusboard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.intiluha.campusboard.model.Best
import xyz.intiluha.campusboard.model.Hand

/**
 * The best of the history, a table per hold type: first hands across; down, the biggest first move
 * and then the biggest second move after each first one. Hold types without an attempt are left
 * out; both hands have a column, for what to try next.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BestScreen(best: Best, onBack: () -> Unit) {
    val tables = remember(best) { best.tables() }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Best") },
                navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            tables.forEach { BestTable(it, best) }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun BestTable(table: Best.Table, best: Best) {
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
    Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(table.hold.label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Cells { hand -> Text(hand.code.toString(), color = dim) }
    }
    table.rows.forEach { row ->
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(row.from?.let { "From 1-$it-" } ?: "First move", Modifier.weight(1f), color = dim)
            Cells { hand ->
                val rung = row.best[hand]
                if (rung == null) Text("–", color = dim)
                else Text(listOfNotNull(1, row.from, rung).joinToString("-"), fontSize = 18.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
    // What to try next stands apart, in yellow: not a record but a goal.
    Row(
        Modifier.fillMaxWidth().background(TRY_NEXT.copy(alpha = 0.12f), RoundedCornerShape(8.dp)).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Try next", Modifier.weight(1f).padding(start = 8.dp), color = TRY_NEXT)
        Cells { hand ->
            val goals = best.tryNext(table.hold, hand)
            Column {
                if (goals.isEmpty()) Text("–", color = TRY_NEXT)
                goals.forEach { Text((listOf(1) + it).joinToString("-"), color = TRY_NEXT, fontSize = 18.sp, fontWeight = FontWeight.Medium) }
            }
        }
    }
}

private val TRY_NEXT = Color(0xFFFFD54F)

/** A cell per hand. */
@Composable
private fun RowScope.Cells(cell: @Composable (Hand) -> Unit) {
    Hand.entries.forEach { hand -> Box(Modifier.weight(1f)) { cell(hand) } }
}
