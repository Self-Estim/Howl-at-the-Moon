package dev.control.watch

import androidx.compose.foundation.MutatePriority
import androidx.compose.runtime.*
import androidx.wear.compose.foundation.pager.PagerState
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlin.math.abs

internal fun dragTarget(start: Int, distance: Float, threshold: Float, count: Int, cancelled: Boolean): Int =
    (start + if (cancelled || abs(distance) < threshold) 0 else if (distance < 0) 1 else -1).coerceIn(0, count - 1)

/** A single pager mutation owns the entire drag, including header/footer-originated drags. */
@Stable internal class PageDragging(private val pager: PagerState, private val scope: CoroutineScope) {
    private sealed interface Event {
        data class Move(val pixels: Float) : Event
        data class Finish(val distance: Float, val threshold: Float, val cancelled: Boolean) : Event
    }
    private var events: Channel<Event>? = null
    private var job: Job? = null
    var active by mutableStateOf(false); private set
    fun start() {
        job?.cancel()
        val queue = Channel<Event>(Channel.UNLIMITED)
        events = queue
        active = true
        job = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            var target = pager.currentPage
            try {
                pager.scroll(MutatePriority.UserInput) {
                    val start = pager.currentPage
                    var moved = 0f
                    val width = pager.layoutInfo.pageSize.toFloat().coerceAtLeast(1f)
                    for (event in queue) when (event) {
                        is Event.Move -> {
                            val next = (moved - event.pixels).coerceIn(-width, width)
                            scrollBy(next - moved)
                            moved = next
                        }
                        is Event.Finish -> {
                            target = dragTarget(start, event.distance, event.threshold, pager.pageCount, event.cancelled)
                            break
                        }
                    }
                }
                pager.animateScrollToPage(target)
            } finally {
                queue.close()
                if (events === queue) { events = null; active = false }
            }
        }
    }
    fun move(pixels: Float) { events?.trySend(Event.Move(pixels)) }
    fun finish(distance: Float, threshold: Float, cancelled: Boolean) {
        events?.trySend(Event.Finish(distance, threshold, cancelled))
    }
}

@Composable internal fun rememberPageDragging(pager: PagerState): PageDragging {
    val scope = rememberCoroutineScope()
    return remember(pager, scope) { PageDragging(pager, scope) }
}
