package com.tthayer.lighttrimet

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** After this long, returning to a screen fetches immediately instead of waiting for the tick. */
internal const val MIN_RESUME_REFRESH_GAP_MS = 15_000L

/**
 * True when a screen that just became visible should fetch before waiting a full interval.
 * [lastRefreshAt] is 0 until the first successful loop start, and [now]/[lastRefreshAt] are
 * wall-clock milliseconds.
 */
internal fun shouldRefreshOnShow(
    lastRefreshAt: Long,
    now: Long,
    minGapMs: Long = MIN_RESUME_REFRESH_GAP_MS,
): Boolean = lastRefreshAt == 0L || now - lastRefreshAt >= minGapMs

/**
 * A refresh timer that only runs while its screen is actually in front of the user.
 *
 * The LightOS client reports two different events: `onScreenHide` when navigating between
 * screens, and `onAppPause` when the tool leaves the foreground (home, app switch, screen off).
 * Neither is a superset of the other, so both must stop the loop. A loop that survives
 * backgrounding keeps waking the radio once per interval with the screen off.
 */
internal class VisibleRefreshLoop(
    private val scope: CoroutineScope,
    private val intervalMs: Long,
    private val refresh: suspend (initial: Boolean) -> Unit,
) {

    private var job: Job? = null
    private var visible = false
    private var lastRefreshAt = 0L

    /** Call from `onScreenShow` and `onResume` paths. */
    fun onShow() {
        visible = true
        start(force = false)
    }

    /** Call from `onScreenHide`: the screen was navigated away from. */
    fun onHide() {
        visible = false
        stop()
    }

    /** Call from `onAppPause`: the whole tool left the foreground. */
    fun onAppPause() {
        stop()
    }

    /** Manual refresh; always fetches. */
    fun refreshNow() {
        start(force = true)
    }

    private fun start(force: Boolean) {
        if (!visible) {
            stop()
            return
        }
        job?.cancel()
        job = scope.launch {
            if (force || shouldRefreshOnShow(lastRefreshAt, System.currentTimeMillis())) {
                refresh(true)
                lastRefreshAt = System.currentTimeMillis()
            }
            while (isActive) {
                delay(intervalMs)
                refresh(false)
                lastRefreshAt = System.currentTimeMillis()
            }
        }
    }

    private fun stop() {
        job?.cancel()
        job = null
    }
}
