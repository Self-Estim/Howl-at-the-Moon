package dev.control.watch

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.LocalContentColor
import androidx.wear.compose.material3.MaterialTheme

/** Larger pill labels without wrapping, changing row height or clipping narrow presets. */
@Composable internal fun PillText(text: String, modifier: Modifier = Modifier.fillMaxWidth(),
    maximum: TextUnit = 14.sp, minimum: TextUnit = 12.sp, lineHeight: TextUnit = 18.sp,
    align: TextAlign = TextAlign.Start) {
    BasicText(text, modifier = modifier,
        style = MaterialTheme.typography.labelMedium.copy(color = LocalContentColor.current,
            fontSize = maximum, lineHeight = lineHeight, textAlign = align),
        maxLines = 1, overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(minFontSize = minimum, maxFontSize = maximum, stepSize = 1.sp))
}
