package dev.control.watch
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.*
@Composable fun WatchStartingFrame(message: String) {
    Box(Modifier.fillMaxSize().background(Color.Black).testTag("watch-starting"), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(painterResource(R.drawable.watch_starting), "Starting Control", Modifier.size(48.dp), tint = Color(0xFFBBBBBB))
            Text(if (message == "Phone unavailable" || message == "Wear services unavailable") message else "Starting Control…", color = Color(0xFFDDDDDD), fontSize = 12.sp)
        }
    }
}
