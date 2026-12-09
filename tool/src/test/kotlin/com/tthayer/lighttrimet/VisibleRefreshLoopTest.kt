package com.tthayer.lighttrimet

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VisibleRefreshLoopTest {

    @Test
    fun firstShowAlwaysRefreshes() {
        assertTrue(shouldRefreshOnShow(lastRefreshAt = 0L, now = 1_000L))
    }

    @Test
    fun quickReturnWaitsForTheNextTick() {
        // Backgrounded for 2s and came back: the data is still fresh.
        assertFalse(shouldRefreshOnShow(lastRefreshAt = 1_000L, now = 3_000L))
    }

    @Test
    fun returningAfterTheGapRefreshes() {
        assertTrue(shouldRefreshOnShow(lastRefreshAt = 1_000L, now = 20_000L))
    }

    @Test
    fun gapBoundaryRefreshes() {
        assertTrue(shouldRefreshOnShow(lastRefreshAt = 1_000L, now = 16_000L))
        assertFalse(shouldRefreshOnShow(lastRefreshAt = 1_000L, now = 15_999L))
    }
}
