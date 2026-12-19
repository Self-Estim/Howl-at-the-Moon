package com.example.howl

/** One elapsed-time cadence while linked; independent counters otherwise. No catch-up queue. */
class AutoIncreaseClock {
    private var common = 0L
    private var a = 0L
    private var b = 0L
    private var previousLinked: Boolean? = null
    @Synchronized fun reset() { common = 0; a = 0; b = 0 }
    @Synchronized fun advance(elapsedMs: Long, activeA: Boolean, activeB: Boolean,
        delayA: Long, delayB: Long, linked: Boolean): Pair<Boolean, Boolean> {
        require(delayA > 0 && delayB > 0)
        if (previousLinked != linked) { reset(); previousLinked = linked }
        val elapsed = elapsedMs.coerceAtLeast(0)
        fun add(value: Long) = if (Long.MAX_VALUE - value < elapsed) Long.MAX_VALUE else value + elapsed
        if (linked) {
            if (activeA || activeB) common = add(common)
            val due = common >= delayA
            if (due) common = 0
            return (due && activeA) to (due && activeB)
        }
        if (activeA) a = add(a)
        if (activeB) b = add(b)
        val dueA = activeA && a >= delayA
        val dueB = activeB && b >= delayB
        if (dueA) a = 0
        if (dueB) b = 0
        return dueA to dueB
    }
}
