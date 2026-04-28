package com.isaac.scrolltest

import android.util.Log
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.sign

/**
 * Samsung One UI의 fling 거리 곡선을 모방한 FlingBehavior.
 *
 * 동작 원리: AOSP 호환 spline(`SplineBasedFloatDecayAnimationSpec` 등)을 delegate로
 * 받아, 입력 속도를 Samsung 곡선이 만들어내는 거리와 맞도록 비선형 변환한 뒤 위임.
 * 그 결과 AOSP 디바이스(Pixel)에서도 Samsung One UI와 비슷한 "긴 fling" 감성이 나오고,
 * Samsung 디바이스에 적용해도 같은 곡선이 나오므로 디바이스 간 일관성이 유지된다.
 *
 * 주의: delegate는 반드시 AOSP 호환 spec이어야 한다.
 *  - OK: `ScrollableDefaults.flingBehavior()` (Compose 기본, AOSP 포트)
 *  - NG: `OverScrollerFlingBehavior` (Samsung에선 framework가 이미 Samsung-tuned)
 *
 * 곡선 fit 출처: Galaxy S23+ (One UI 6, sdk=36) 측정 데이터.
 * `v_mod / v = 3.510 - 0.2695 · ln(v)` (px/s 단위), 최소제곱 회귀, 잔차 ±3%.
 * v=1000 ~ 12000 px/s 구간에서 fit. 이 구간 밖에서는 [0.4, 4.0]으로 clamp.
 */
internal class SamsungLikeFlingBehavior(
    private val delegate: FlingBehavior,
) : FlingBehavior {
    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        val transformed = transformVelocity(initialVelocity)
        val ratioStr = if (abs(initialVelocity) < 1f) "—" else "%.3f".format(transformed / initialVelocity)
        Log.d(
            SCROLL_TAG,
            "SamsungLike performFling v=$initialVelocity -> $transformed (ratio=$ratioStr)",
        )
        val left = with(delegate) { performFling(transformed) }
        return left
    }

    companion object {
        // Galaxy S23+ 실측 회귀 계수
        private const val A = 3.510f
        private const val B = 0.2695f
        private const val MIN_RATIO = 0.4f
        private const val MAX_RATIO = 4.0f

        fun transformVelocity(v: Float): Float {
            val absV = abs(v)
            if (absV < 1f) return v
            val ratio = (A - B * ln(absV)).coerceIn(MIN_RATIO, MAX_RATIO)
            return absV * ratio * sign(v)
        }
    }
}
