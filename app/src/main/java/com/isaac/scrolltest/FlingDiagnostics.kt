package com.isaac.scrolltest

import android.content.Context
import android.os.Build
import android.util.Log
import android.view.ViewConfiguration
import android.widget.OverScroller
import androidx.compose.animation.SplineBasedFloatDecayAnimationSpec
import androidx.compose.animation.core.FloatExponentialDecaySpec
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.ui.unit.Density

private const val DIAG_TAG = "@@@ScrollTest"

internal class LoggingFlingBehavior(
    private val tag: String,
    private val delegate: FlingBehavior,
) : FlingBehavior {
    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        Log.d(DIAG_TAG, "$tag performFling enter v=$initialVelocity")
        val left = with(delegate) { performFling(initialVelocity) }
        Log.d(DIAG_TAG, "$tag performFling exit  v=$initialVelocity left=$left")
        return left
    }
}

internal fun logFlingDiagnostics(context: Context) {
    val dm = context.resources.displayMetrics
    val friction = ViewConfiguration.getScrollFriction()
    val composeSpec = SplineBasedFloatDecayAnimationSpec(Density(dm.density))

    Log.d(DIAG_TAG, "===== Fling Diagnostics =====")
    Log.d(
        DIAG_TAG,
        "device: ${Build.MANUFACTURER} / ${Build.MODEL} (sdk=${Build.VERSION.SDK_INT})",
    )
    Log.d(
        DIAG_TAG,
        "displayMetrics: density=${dm.density}, densityDpi=${dm.densityDpi}, w=${dm.widthPixels}, h=${dm.heightPixels}",
    )
    Log.d(DIAG_TAG, "ViewConfiguration.getScrollFriction(): $friction")

    val velocities = intArrayOf(1000, 2000, 3000, 5000, 8000, 12000)

    Log.d(DIAG_TAG, "--- distance comparison (px) ---")
    Log.d(
        DIAG_TAG,
        String.format("%-10s %-14s %-14s %-10s %-8s", "v(px/s)", "OverScroller", "ComposeSpec", "diff", "OS/Cmp"),
    )
    for (v in velocities) {
        val scroller = OverScroller(context)
        scroller.fling(
            0, 0, 0, v,
            Int.MIN_VALUE, Int.MAX_VALUE, Int.MIN_VALUE, Int.MAX_VALUE,
        )
        val osDistance = scroller.finalY
        val composeDistance = composeSpec.getTargetValue(0f, v.toFloat())
        val diff = osDistance - composeDistance
        val ratio = if (composeDistance != 0f) osDistance / composeDistance else Float.NaN
        Log.d(
            DIAG_TAG,
            String.format(
                "%-10d %-14d %-14.1f %-10.1f %-8.3f",
                v, osDistance, composeDistance, diff, ratio,
            ),
        )
    }

    Log.d(DIAG_TAG, "--- compose spec duration (ms) ---")
    Log.d(DIAG_TAG, String.format("%-10s %-14s", "v(px/s)", "ComposeSpec"))
    for (v in velocities) {
        val composeDurationMs = composeSpec.getDurationNanos(0f, v.toFloat()) / 1_000_000L
        Log.d(DIAG_TAG, String.format("%-10d %-14d", v, composeDurationMs))
    }

    Log.d(DIAG_TAG, "--- compose spec sanity (target vs final-frame value) ---")
    for (v in velocities) {
        val target = composeSpec.getTargetValue(0f, v.toFloat())
        val durNanos = composeSpec.getDurationNanos(0f, v.toFloat())
        val atDur = composeSpec.getValueFromNanos(durNanos, 0f, v.toFloat())
        Log.d(
            DIAG_TAG,
            String.format("v=%-6d target=%-10.1f atDuration=%-10.1f delta=%.2f", v, target, atDur, target - atDur),
        )
    }

    val expSpec = FloatExponentialDecaySpec(
        frictionMultiplier = ExponentialFrictionMultiplier,
        absVelocityThreshold = ExponentialVelocityThreshold,
    )
    Log.d(
        DIAG_TAG,
        "--- Exponential decay (fMul=$ExponentialFrictionMultiplier, threshold=$ExponentialVelocityThreshold) ---",
    )
    Log.d(
        DIAG_TAG,
        String.format("%-10s %-12s %-12s", "v(px/s)", "distance", "duration(ms)"),
    )
    for (v in velocities) {
        val target = expSpec.getTargetValue(0f, v.toFloat())
        val durMs = expSpec.getDurationNanos(0f, v.toFloat()) / 1_000_000L
        Log.d(DIAG_TAG, String.format("%-10d %-12.1f %-12d", v, target, durMs))
    }

    Log.d(DIAG_TAG, "--- SamsungLike transform preview (px) ---")
    Log.d(
        DIAG_TAG,
        String.format("%-10s %-10s %-14s %-14s", "v(px/s)", "v_mod", "ComposeAtVMod", "ratio_dist"),
    )
    for (v in velocities) {
        val vMod = SamsungLikeFlingBehavior.transformVelocity(v.toFloat())
        val composeAtVMod = composeSpec.getTargetValue(0f, vMod)
        val composeAtV = composeSpec.getTargetValue(0f, v.toFloat())
        val distRatio = if (composeAtV != 0f) composeAtVMod / composeAtV else Float.NaN
        Log.d(
            DIAG_TAG,
            String.format("%-10d %-10.1f %-14.1f %-14.3f", v, vMod, composeAtVMod, distRatio),
        )
    }

    Log.d(DIAG_TAG, "=============================")
}
