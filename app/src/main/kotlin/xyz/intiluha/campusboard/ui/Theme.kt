package xyz.intiluha.campusboard.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Always dark: the board photo is the light part of the screen. The accent is its plywood. */
private val colors = darkColorScheme(
    primary = Color(0xFFE8CBA0),
    onPrimary = Color(0xFF3B2A12),
    secondaryContainer = Color(0xFF4A3F33),
    onSecondaryContainer = Color(0xFFF2E3CF),
    background = Color.Black,
    surface = Color(0xFF14110E),
)

@Composable
fun CampusBoardTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = colors, content = content)
