package dev.control.watch
import dev.control.contract.ControlStatus
/** Called only for the response ID of the user's pending Play request. */
fun resumePageNotice(requestedSource: String, confirmed: ControlStatus?, visiblePage: Int, accepted: Boolean): String? {
    if (!accepted || confirmed?.playing != true || confirmed.source != requestedSource) return null
    val page = when (requestedSource) { "file" -> 3; "generator" -> 4; "activity" -> 1; else -> -1 }
    if (visiblePage == page) return null
    return when (requestedSource) { "file" -> "(Player)"; "generator" -> "(Generator)"; "activity" -> "(Activity)"; else -> "(Phone)" }
}
