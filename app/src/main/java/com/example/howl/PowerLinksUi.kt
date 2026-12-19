package com.example.howl

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.*

@Composable fun PowerLinkButton(linked: Boolean, toggle: () -> Unit, label: String) {
    IconButton(onClick = toggle, modifier = Modifier.size(48.dp).semantics {
        contentDescription = if (linked) "Unlink $label" else "Link $label"
        stateDescription = if (linked) "Linked" else "Unlinked"
    }) { PhoneChannelChain(linked) }
}
private fun path(value: String) = PathParser().parsePathString(value).toPath()

@Composable fun PhoneChannelChain(linked: Boolean) {
    val broken = remember { path("M86 65 L89 61 L85 58 L88 55 C84 49 80 46.5 75 46.5 H51 C41.3 46.5 33.5 54.3 33.5 64 C33.5 73.7 41.3 81.5 51 81.5 H74 L85 87 L97 80 L92 78 L94 74 L89 75 L85 79 L76 74.5 H51 C45.2 74.5 40.5 69.8 40.5 64 C40.5 58.2 45.2 53.5 51 53.5 H75 C79.8 53.5 83.5 56.5 85 60 L83 62 Z") }
    val background = MaterialTheme.colorScheme.surface
    val tint = if (linked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(Modifier.size(22.dp)) {
        scale(size.width / 100, size.height / 100, pivot = Offset.Zero) {
            val stroke = Stroke(7f)
            if (linked) {
                drawRoundRect(tint, Offset(5f, 14f), Size(62f, 30f), CornerRadius(15f), style = stroke)
                drawRoundRect(background, Offset(32f, 35f), Size(62f, 30f), CornerRadius(15f), style = Stroke(14f))
                drawRoundRect(tint, Offset(32f, 35f), Size(62f, 30f), CornerRadius(15f), style = stroke)
                drawArc(background, 14f, 20f, false, Offset(37f, 14f), Size(30f, 30f), style = Stroke(14f, cap = StrokeCap.Round))
                drawArc(tint, -20f, 115f, false, Offset(37f, 14f), Size(30f, 30f), style = Stroke(7f, cap = StrokeCap.Round))
            } else {
                drawRoundRect(tint, Offset(10f, 10f), Size(54f, 28f), CornerRadius(14f), style = stroke)
                withTransform({ translate(130.5f, 0f); scale(-1f, 1f, Offset.Zero) }) { drawPath(broken, tint) }
            }
        }
    }
}
