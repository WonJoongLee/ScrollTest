package com.isaac.scrolltest

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.FloatExponentialDecaySpec
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.generateDecayAnimationSpec
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs

// 기본 파라미터 — Galaxy S23+ SamsungLike 대비 1.3배 거리, 2.5배 지속 시간 목표값.
// FlingDiagnostics에서도 같은 값을 미리보기에 사용한다.
internal const val ExponentialFrictionMultiplier: Float = 0.43f
internal const val ExponentialVelocityThreshold: Float = 100f

/**
 * 지수 감쇠 기반의 부드럽고 길게 미끄러지는 fling을 LazyColumn 등에 사용할 수 있게
 * 만들어 주는 헬퍼.
 *
 * 사용 예:
 * ```
 * LazyColumn(flingBehavior = rememberExponentialFlingBehavior()) { ... }
 * ```
 *
 * Compose 기본은 Android 스플라인(`v^1.736` 비례 거리, 유한 시간 정지)이라 끝 부분이
 * 또렷하게 멈춘다. 지수 감쇠는 `position(t) = v₀/f · (1 − exp(−f·t))`로 점근선에
 * 다가가다 threshold에서 잘리므로 끝 부분이 부드럽게 사라지고 거리도 더 길게 나간다.
 *
 * @param frictionMultiplier `4.2 × multiplier`가 실제 friction. 작을수록 멀리 나감.
 *   기본값 0.43 → friction ≈ 1.81 → 거리 ≈ v/1.81.
 * @param velocityThreshold 이 속도(px/s) 아래로 떨어지면 fling 종료. 기본 100.
 *   너무 작으면(예: 0.1) fling이 수 초간 끌릴 수 있음.
 */
@Composable
fun rememberExponentialFlingBehavior(
    frictionMultiplier: Float = ExponentialFrictionMultiplier,
    velocityThreshold: Float = ExponentialVelocityThreshold,
): FlingBehavior = remember(frictionMultiplier, velocityThreshold) {
    val decay = FloatExponentialDecaySpec(
        frictionMultiplier = frictionMultiplier,
        absVelocityThreshold = velocityThreshold,
    ).generateDecayAnimationSpec<Float>()
    ExponentialFlingBehavior(decay)
}

/**
 * 위 helper가 위임하는 실제 구현체. 외부에 노출할 필요가 없으므로 파일 내부로 한정.
 */
private class ExponentialFlingBehavior(
    private val flingDecay: DecayAnimationSpec<Float>,
) : FlingBehavior {
    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        if (abs(initialVelocity) <= 1f) return 0f

        var velocityLeft = initialVelocity
        var lastValue = 0f
        try {
            AnimationState(
                initialValue = 0f,
                initialVelocity = initialVelocity,
            ).animateDecay(flingDecay) {
                val delta = value - lastValue
                val consumed = scrollBy(delta)
                lastValue = value
                velocityLeft = velocity
                if (abs(delta - consumed) > 0.5f) cancelAnimation()
            }
        } catch (_: CancellationException) {
            // expected when canceled at edge
        }
        return velocityLeft
    }
}
