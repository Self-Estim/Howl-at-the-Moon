package com.example.howl
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
private fun path(value: String) = PathParser().parsePathString(value).toPath()

/** Kept as a reusable shortcut; all instances edit the same phone-owned selection. */
@Composable fun PhonePrivacyToolbar() = PhonePrivacyButton()

@Composable fun PhonePrivacyButton() {
    val visible = phoneNamesVisible()
    val mode = WatchDisplay.status().mode
    IconButton(onClick = {
        when (mode) {
            dev.control.contract.DisplayMode.ALWAYS -> PhonePrivacy.set(PhonePrivacyMode.DISCREET)
            dev.control.contract.DisplayMode.TEMPORARY -> PhonePrivacy.set(PhonePrivacyMode.ALWAYS)
            else -> PhonePrivacy.reveal()
        }
    }, modifier = Modifier.size(48.dp).semantics {
        contentDescription = when (mode) {
            dev.control.contract.DisplayMode.ALWAYS -> "Phone names always shown. Hide names"
            dev.control.contract.DisplayMode.TEMPORARY -> "Phone names temporarily shown. Always show names"
            else -> "Phone names hidden. Show names temporarily"
        }
    }) { PhonePrivacyEye(visible, mode == dev.control.contract.DisplayMode.ALWAYS) }
}

@Composable private fun PhonePrivacyEye(visible: Boolean, locked: Boolean) {
    val eye = remember { path("M12 48 C32 19 68 19 88 48 C68 77 32 77 12 48 Z") }
    val shackle = remember { path("M64 79 V59 A10 10 0 0 1 84 59 V79") }
    val crossing = remember { path("M88 48 C84 53.8 79.36 58.44 74.336 61.92") }
    val color = if (!visible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error
    val backdrop = MaterialTheme.colorScheme.surface
    Canvas(Modifier.size(24.dp)) {
        scale(size.width / 100, size.height / 100, pivot = Offset.Zero) {
            val stroke = Stroke(5.5f, cap = StrokeCap.Round)
            drawPath(eye, color, style = stroke)
            drawCircle(color, 11f, Offset(50f, 48f), style = stroke)
            if (!visible) {
                drawLine(backdrop, Offset(17f, 17f), Offset(83f, 79f), 12f, StrokeCap.Round)
                drawLine(color, Offset(17f, 17f), Offset(83f, 79f), 5.5f, StrokeCap.Round)
            }
            if (locked) {
                drawPath(shackle, backdrop, style = Stroke(12f, cap = StrokeCap.Round))
                drawPath(shackle, color, style = stroke)
                drawLine(backdrop, Offset(85f, 52f), Offset(81f, 57f), 12f, StrokeCap.Round)
                drawPath(crossing, color, style = stroke)
                drawRect(backdrop, Offset(59f, 79f), Size(30f, 20f))
                drawRect(color, Offset(59f, 79f), Size(30f, 20f), style = stroke)
                drawLine(color, Offset(74f, 87f), Offset(74f, 92f), 5.5f, StrokeCap.Round)
            }
        }
    }
}
