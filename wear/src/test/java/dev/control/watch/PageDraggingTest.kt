package dev.control.watch
import org.junit.Test
import org.junit.Assert.*
class PageDraggingTest {
    @Test fun aDeliberateDragSettlesOnePageInEitherDirection() {
        assertEquals(5001, dragTarget(5000, -80f, 32f, 10005, false))
        assertEquals(4999, dragTarget(5000, 80f, 32f, 10005, false))
    }
    @Test fun reversingBelowTheThresholdOrCancellingReturnsToTheStartingPage() {
        assertEquals(5000, dragTarget(5000, 2f, 32f, 10005, false))
        assertEquals(5000, dragTarget(5000, -80f, 32f, 10005, true))
    }
    @Test fun settlingNeverExceedsPagerBounds() {
        assertEquals(0, dragTarget(0, 80f, 32f, 10005, false))
        assertEquals(10004, dragTarget(10004, -80f, 32f, 10005, false))
    }
}
