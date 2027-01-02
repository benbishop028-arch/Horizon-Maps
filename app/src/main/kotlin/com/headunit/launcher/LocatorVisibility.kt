package com.headunit.launcher

/** UI selects the locator; the GL thread reports the mesh it can draw. A decoded file alone is not drawable. */
internal class LocatorVisibility {
    class Selection(val body: String) {
        @Volatile var drawable: Boolean = false
            internal set
    }
    @Volatile private var selected: Selection? = null

    /** UI thread only. Keep the same ticket across ordinary navigation updates. */
    fun select(body: String?) {
        if (selected?.body != body) selected = body?.let(::Selection)
    }

    fun ticket(body: String): Selection? = selected?.takeIf { it.body == body }
    fun ready(body: String?): Boolean = selected?.let { it.body == body && it.drawable } == true

    /** GL thread only. A stale frame can only modify its old ticket, never the active selection. */
    fun report(ticket: Selection?, drawable: Boolean): Boolean {
        if (ticket == null || ticket !== selected || ticket.drawable == drawable) return false
        ticket.drawable = drawable
        return true
    }

    fun contextLost(): Boolean = report(selected, false)
}
