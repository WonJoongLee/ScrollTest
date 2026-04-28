package com.isaac.scrolltest

import android.widget.OverScroller
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.runtime.withFrameNanos
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * [android.widget.OverScroller]를 사용하는 FlingBehavior — RecyclerView가 내부적으로
 * 쓰는 바로 그 스크롤러다. RecyclerView의 fling 감속, 스크롤 마찰
 * (ViewConfiguration.getScrollFriction() 사용), 스플라인 보간을 정확히 동일하게 재현한다.
 *
 * Samsung 디바이스에서는 framework가 OverScroller를 자체 튜닝해두었기 때문에
 * 이 클래스를 쓰면 자동으로 One UI 거동(저속에서 1.5~2배 긴 fling)이 따라온다.
 * Pixel 등 AOSP 디바이스에서는 그대로 AOSP 거동.
 */
internal class OverScrollerFlingBehavior(
    private val scroller: OverScroller,
) : FlingBehavior {
    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        if (abs(initialVelocity) <= 1f) return 0f

        scroller.fling(
            0,
            0,
            0,
            initialVelocity.roundToInt(),
            Int.MIN_VALUE,
            Int.MAX_VALUE,
            Int.MIN_VALUE,
            Int.MAX_VALUE,
        )

        var lastY = 0
        var velocity = initialVelocity
        while (scroller.computeScrollOffset()) {
            val currentY = scroller.currY
            val deltaY = (currentY - lastY).toFloat()
            val consumed = scrollBy(deltaY)
            lastY = currentY
            velocity = scroller.currVelocity
            if (abs(deltaY - consumed) > 0.5f) {
                scroller.forceFinished(true)
                break
            }
            withFrameNanos { }
        }
        return velocity
    }
}
