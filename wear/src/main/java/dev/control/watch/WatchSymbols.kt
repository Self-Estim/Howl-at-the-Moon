package dev.control.watch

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
import dev.control.contract.DisplayMode

private fun path(value: String) = PathParser().parsePathString(value).toPath()

@Composable fun ChannelChain(linked: Boolean) {
    val broken = remember { path("M86 65 L89 61 L85 58 L88 55 C84 49 80 46.5 75 46.5 H51 C41.3 46.5 33.5 54.3 33.5 64 C33.5 73.7 41.3 81.5 51 81.5 H74 L85 87 L97 80 L92 78 L94 74 L89 75 L85 79 L76 74.5 H51 C45.2 74.5 40.5 69.8 40.5 64 C40.5 58.2 45.2 53.5 51 53.5 H75 C79.8 53.5 83.5 56.5 85 60 L83 62 Z") }
    val tint = if (linked) Color(0xFF7DE4D4) else Color.Gray
    Canvas(Modifier.size(22.dp)) {
        scale(size.width / 100, size.height / 100, pivot = Offset.Zero) {
            val stroke = Stroke(7f)
            if (linked) {
                drawRoundRect(tint, Offset(5f, 14f), Size(62f, 30f), CornerRadius(15f), style = stroke)
                drawRoundRect(Color.Black, Offset(32f, 35f), Size(62f, 30f), CornerRadius(15f), style = Stroke(14f))
                drawRoundRect(tint, Offset(32f, 35f), Size(62f, 30f), CornerRadius(15f), style = stroke)
                drawArc(Color.Black, 14f, 20f, false, Offset(37f, 14f), Size(30f, 30f), style = Stroke(14f, cap = StrokeCap.Round))
                drawArc(tint, -20f, 115f, false, Offset(37f, 14f), Size(30f, 30f), style = Stroke(7f, cap = StrokeCap.Round))
            } else {
                drawRoundRect(tint, Offset(10f, 10f), Size(54f, 28f), CornerRadius(14f), style = stroke)
                withTransform({ translate(130.5f, 0f); scale(-1f, 1f, Offset.Zero) }) { drawPath(broken, tint) }
            }
        }
    }
}

@Composable fun DisplayEye(mode: DisplayMode) {
    val eye = remember { path("M12 48 C32 19 68 19 88 48 C68 77 32 77 12 48 Z") }
    val shackle = remember { path("M64 79 V59 A10 10 0 0 1 84 59 V79") }
    val crossing = remember { path("M88 48 C84 53.8 79.36 58.44 74.336 61.92") }
    val color = if (mode == DisplayMode.DISCREET) Color.White else Color(0xFFFF8A80)
    Canvas(Modifier.size(24.dp)) {
        scale(size.width / 100, size.height / 100, pivot = Offset.Zero) {
            val stroke = Stroke(5.5f, cap = StrokeCap.Round)
            drawPath(eye, color, style = stroke)
            drawCircle(color, 11f, Offset(50f, 48f), style = stroke)
            if (mode == DisplayMode.DISCREET) {
                drawLine(Color.Black, Offset(17f, 17f), Offset(83f, 79f), 12f, StrokeCap.Round)
                drawLine(color, Offset(17f, 17f), Offset(83f, 79f), 5.5f, StrokeCap.Round)
            }
            if (mode == DisplayMode.ALWAYS) {
                drawPath(shackle, Color.Black, style = Stroke(12f, cap = StrokeCap.Round))
                drawPath(shackle, color, style = stroke)
                drawLine(Color.Black, Offset(85f, 52f), Offset(81f, 57f), 12f, StrokeCap.Round)
                drawPath(crossing, color, style = stroke)
                drawRect(Color.Black, Offset(59f, 79f), Size(30f, 20f))
                drawRect(color, Offset(59f, 79f), Size(30f, 20f), style = stroke)
                drawLine(color, Offset(74f, 87f), Offset(74f, 92f), 5.5f, StrokeCap.Round)
            }
        }
    }
}
