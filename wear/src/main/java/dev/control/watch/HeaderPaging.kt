package dev.control.watch

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs
import kotlin.math.sign

/** Horizontal priority over buttons, without taking vertical or seek-slider gestures. */
internal fun Modifier.headerPaging(edgePixels: Float, drag: PageDragging,
    childOwnsGesture: () -> Boolean = { false }): Modifier = composed {
    val currentChildOwnsGesture by rememberUpdatedState(childOwnsGesture)
    pointerInput(edgePixels, drag) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (down.position.x < edgePixels || currentChildOwnsGesture()) return@awaitEachGesture
            var distance = Offset.Zero
            var claimed = false
            var released = false
            val slop = viewConfiguration.touchSlop
            try {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (!claimed && currentChildOwnsGesture()) break
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    val delta = change.position - change.previousPosition
                    distance += delta
                    if (!change.pressed) {
                        // Compose sends cancellation with no native event. Only a real UP commits paging.
                        released = event.motionEvent?.actionMasked.let {
                            it == android.view.MotionEvent.ACTION_UP || it == android.view.MotionEvent.ACTION_POINTER_UP
                        }
                        if (claimed) change.consume()
                        break
                    }
                    if (!claimed) {
                        if (abs(distance.y) > slop && abs(distance.y) >= abs(distance.x)) break
                        claimed = abs(distance.x) > slop && abs(distance.x) > abs(distance.y) * 1.2f
                        if (claimed) {
                            drag.start()
                            drag.move(distance.x - sign(distance.x) * slop)
                        }
                    } else drag.move(delta.x)
                    if (claimed) change.consume()
                }
            } finally {
                if (claimed) drag.finish(distance.x, slop + 24 * density, cancelled = !released)
            }
        }
    }
}
