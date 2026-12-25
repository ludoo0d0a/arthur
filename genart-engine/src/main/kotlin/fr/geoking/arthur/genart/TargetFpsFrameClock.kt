package fr.geoking.arthur.genart

import androidx.compose.runtime.MonotonicFrameClock

/**
 * [MonotonicFrameClock] that only dispatches animation frames at [targetFps].
 *
 * Compose 1.12 no longer exposes `LocalMonotonicFrameClock` for subtree injection, so
 * live genart pacing uses [GenartQualityGovernor]'s frame budget instead (see
 * [GenartEffectCanvas]). This clock remains for harnesses / future recomposer wiring
 * and for unit tests of the skip-interval math.
 */
class TargetFpsFrameClock(
    targetFps: Int,
    private val base: MonotonicFrameClock,
) : MonotonicFrameClock {
    private val minIntervalNs: Long =
        GenartQualityGovernor.nanosPerFrame(
            targetFps.coerceIn(GenartQualityGovernor.MIN_FPS, GenartQualityGovernor.MAX_FPS),
        )
    private var lastDispatchedNs: Long = 0L

    override suspend fun <R> withFrameNanos(onFrame: (frameTimeNanos: Long) -> R): R {
        while (true) {
            val now = base.withFrameNanos { it }
            if (lastDispatchedNs == 0L || now - lastDispatchedNs >= minIntervalNs) {
                lastDispatchedNs = now
                return onFrame(now)
            }
        }
    }
}
