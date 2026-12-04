package fr.geoking.arthur.genart.watchface

import android.os.SystemClock
import kotlin.math.PI
import kotlin.math.sin

/**
 * Continuous interactive animation params for genart watch faces.
 *
 * Driven by [SystemClock.elapsedRealtime] so motion keeps running even when the
 * framework's [java.time.ZonedDateTime] is truncated to whole seconds.
 */
object WatchFaceAnimation {

    /** Full loop length for phase (ms). */
    const val LOOP_MS: Long = 24_000L

    data class Frame(
        /** Radians, 0..2π over [LOOP_MS]. */
        val phase: Float,
        /** Slow scene rotation for still bakers that use it. */
        val rotationDeg: Float,
        /** 0.45..0.80 breath used by engines/stills. */
        val pulse: Float,
    )

    fun frameAt(elapsedRealtimeMs: Long = SystemClock.elapsedRealtime()): Frame {
        // One closed period: phase 0→2π. Freeze rotationDeg so stills that mix
        // `phase/2π + rotation/360` do not double-advance and pop at the seam.
        val p = ((elapsedRealtimeMs % LOOP_MS).toFloat() / LOOP_MS)
        val phase = p * (2f * PI.toFloat())
        val rotationDeg = 0f
        val pulse = 0.45f + 0.35f * ((sin(phase.toDouble()) + 1.0) * 0.5).toFloat()
        return Frame(phase = phase, rotationDeg = rotationDeg, pulse = pulse)
    }

    /** Deterministic frame for screenshots / tests (progress 0..1 along the loop). */
    fun frameAtProgress(progress01: Float): Frame {
        val p = ((progress01 % 1f) + 1f) % 1f
        val elapsed = (p * LOOP_MS).toLong()
        return frameAt(elapsed)
    }
}
