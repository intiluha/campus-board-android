package xyz.intiluha.campusboard.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Text
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.intiluha.campusboard.R

/**
 * The cheer for an attempt that made it into the Best tables: a title and a picture in the
 * middle of the screen, over whatever is there. It takes no touches, so the board under it
 * stays usable.
 */
@Composable
fun BestPopup(visible: Boolean) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AnimatedVisibility(visible, enter = fadeIn() + scaleIn(initialScale = 0.8f), exit = fadeOut()) { BestPicture() }
    }
}

@Composable
fun BestPicture() {
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "Best!",
            style = TextStyle(
                color = Color.White,
                fontSize = 56.sp,
                fontWeight = FontWeight.Black,
                shadow = Shadow(Color.Black, Offset(0f, 3f), blurRadius = 16f),
            ),
        )
        Image(painterResource(R.drawable.best), null, Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth)
    }
}
