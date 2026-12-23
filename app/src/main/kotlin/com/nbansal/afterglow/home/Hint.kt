package com.nbansal.afterglow.home

/** The one-time "Hold OK for options" chip: shown on the first [MAX_VISITS] Home visits, gone for good after any long press. */
object HintLogic {
    const val MAX_VISITS = 3

    /** The stored count after one more visit; it stops growing once the chip is gone. */
    fun afterVisit(visits: Int): Int = minOf(visits + 1, MAX_VISITS + 1)

    /** [visits] includes the current one; 0 = not counted yet. */
    fun visible(visits: Int, longPressed: Boolean): Boolean = !longPressed && visits in 1..MAX_VISITS
}
