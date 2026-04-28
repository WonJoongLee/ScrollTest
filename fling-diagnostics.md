# Fling Diagnostics — Pixel 9 vs Galaxy S23+

LazyColumn (Compose) 기본 fling이 RecyclerView/`OverScroller` 대비 짧게 느껴지는
현상을 정량 측정한 기록. Samsung에서만 차이가 나타나고 Pixel에서는 일치한다는
경험적 관찰을 검증한다.

수집일: 2026-04-28
대상 코드: `app/src/main/java/com/isaac/scrolltest/FlingDiagnostics.kt`

## 측정 방법

`MainActivity.onCreate`에서 다음을 한 번 출력:

1. `ViewConfiguration.getScrollFriction()` 값
2. 동일 입력 속도(1000, 2000, 3000, 5000, 8000, 12000 px/s)에 대한:
   - `android.widget.OverScroller.fling()` 후 `finalY` (framework 계산값)
   - `androidx.compose.animation.SplineBasedFloatDecayAnimationSpec.getTargetValue()`
     (Compose 포트 계산값)
3. Compose spec의 duration과 sanity 체크

추가로 `LoggingFlingBehavior`로 실제 fling 시 `initialVelocity`와 잔여 속도를 기록.

## Raw 데이터

### Pixel 9 (Google, sdk=36)

```
displayMetrics: density=2.875, densityDpi=460, w=1080, h=2424
ViewConfiguration.getScrollFriction(): 0.015
```

| v(px/s) | OverScroller | ComposeSpec | diff   | OS/Cmp |
|--------:|-------------:|------------:|-------:|-------:|
|    1000 |           89 |        89.3 |   -0.3 |  0.997 |
|    2000 |          297 |       297.5 |   -0.5 |  0.998 |
|    3000 |          601 |       601.5 |   -0.5 |  0.999 |
|    5000 |         1460 |      1460.2 |   -0.2 |  1.000 |
|    8000 |         3302 |      3302.4 |   -0.4 |  1.000 |
|   12000 |         6676 |      6676.8 |   -0.8 |  1.000 |

실제 제스처:
- XML settled: 1555px
- Compose settled: 1601px (v=4028.69)

### Galaxy S23+ (samsung / SM-S916N, sdk=36)

```
displayMetrics: density=2.8125, densityDpi=450, w=1080, h=2340
ViewConfiguration.getScrollFriction(): 0.015
```

| v(px/s) | OverScroller | ComposeSpec | diff    | OS/Cmp |
|--------:|-------------:|------------:|--------:|-------:|
|    1000 |          205 |        90.8 |   114.2 |  2.259 |
|    2000 |          611 |       302.4 |   308.6 |  2.021 |
|    3000 |         1082 |       611.3 |   470.7 |  1.770 |
|    5000 |         2139 |      1484.1 |   654.9 |  1.441 |
|    8000 |         3843 |      3356.3 |   486.7 |  1.145 |
|   12000 |         6222 |      6785.8 |  -563.8 |  0.917 |

실제 제스처:
- XML settled: 2183px
- Compose settled: 1632px (v=4122.29)

## 핵심 관찰

### 1. friction은 두 디바이스 모두 0.015 (AOSP 기본값)

이전 가설 중 "Samsung이 `ViewConfiguration.getScrollFriction()` 값을 인하한다"는
**반증되었다**. 공개 API 레벨에서 두 디바이스가 같은 값을 노출한다. 그러므로
Compose의 `platformFlingScrollFriction`도 동일한 0.015를 읽어 사용한다.

### 2. Pixel에서는 OverScroller ≈ ComposeSpec (ratio 0.997~1.000)

같은 v에 대해 두 구현이 0.3px 이내로 일치한다. 부동소수/정수 반올림 외 의미
있는 차이 없음. **Pixel은 framework `OverScroller`가 AOSP 동일 구현이며
Compose 포트의 상수와도 일치한다.**

### 3. Samsung에서는 OverScroller ≠ ComposeSpec, 비선형으로 다름

| 항목 | 관측 |
|---|---|
| 저속(1000) | OS가 Compose 대비 **2.26배** 거리 |
| 중속(5000) | OS가 Compose 대비 **1.44배** 거리 |
| 고속(8000) | OS가 Compose 대비 **1.14배** 거리 |
| 초고속(12000) | OS가 Compose 대비 **0.92배** 거리 (**부호 역전**) |

ratio가 v에 따라 단조감소하며 v ≈ 11000 부근에서 1.0을 지나간다.
**이것은 단순한 friction 변경으로는 설명되지 않는다** — friction만 바뀌면
모든 v에서 ratio가 일정해야 한다.

### 4. Compose spec은 두 디바이스에서 거의 동일

v=5000일 때 Pixel 1460.2 vs Samsung 1484.1 — 약 1.6% 차이. dpi(460 vs 450)
변경에 따른 `physicalCoeff = g·39.37·dpi·0.84` 자연 변동으로 모두 설명됨.
Compose 포트는 OEM framework `OverScroller`에 의존하지 않으므로 디바이스
종류와 무관하게 동일한 거동을 만든다.

## 결론

> **Samsung One UI는 `android.widget.OverScroller` 클래스의 spline 곡선 또는
> 입력 속도 변환을 자체적으로 수정해 두었다.**

근거:
- 동일 입력 v에 대해 Samsung의 `OverScroller.finalY`가 Compose 포트 계산값과
  현저히 다름 (저속에서 2배, 고속에서 0.92배)
- 같은 비교가 Pixel에서는 1:1로 일치하므로 차이는 OEM 레이어에서 발생
- friction은 동일하므로 변경 지점은 friction이 아닌 **spline 상수**
  (`Inflection`, `StartTension`, `EndTension`, `DecelerationRate`) 또는
  **속도 입력 변환** 단계로 좁혀진다
- ratio가 비선형이며 부호 역전까지 일어나는 점에서, 단순 상수 스케일링이
  아닌 곡선 자체의 형태 변경에 가깝다

## 프로젝트 의미

| Activity | Pixel 거동 | Samsung 거동 | 비고 |
|---|---|---|---|
| `XmlListActivity` | AOSP fling | One UI fling (장거리) | framework OverScroller 직접 사용 |
| `ComposeListOverScrollerActivity` | AOSP fling | One UI fling | Compose에서 framework OverScroller 호출 |
| `ComposeListActivity` | AOSP fling | **AOSP fling** | Compose 자체 포트, OEM 무관 |
| `ComposeListTunedActivity` | AOSP × scale | AOSP × scale | scale 1.5x로 v=5000 부근만 보정 |

### 시사점

1. **`ComposeListActivity`가 Samsung에서 RecyclerView 대비 짧게 느껴지는 것은
   버그가 아니다.** Compose가 OEM 우회를 의도적으로 한 결과.
2. **`OverScrollerFlingBehavior` 채택 시** Pixel에서는 그대로 AOSP, Samsung에서는
   자동으로 One UI 거동을 따라간다 — 두 디바이스 모두에서 RecyclerView와
   일치하는 fling을 얻을 수 있다.
3. **`velocityScale` 단일 값 보정은 부적절**: Samsung 데이터에서 ratio가
   2.26 → 0.92로 변하므로 어떤 scale 값을 잡아도 한 영역에서는 과/저 보정.
   `ComposeListTunedActivity`의 1.5x는 우연히 v=5000 근처에서만 맞춤.
   곡선 자체를 가져오는 `OverScrollerFlingBehavior` 방식이 더 정확.
4. 만약 일관성(모든 디바이스 동일)을 원한다면 Compose 기본을, 디바이스
   감성 매칭을 원한다면 `OverScrollerFlingBehavior`를 — 트레이드오프가
   명확해졌다.

## "Samsung 곡선을 모든 디바이스에 적용하기" — 구현

Samsung의 긴 fling 감성을 Pixel을 포함한 모든 디바이스에서 동일하게 내려면,
**입력 속도에 Samsung 곡선의 비선형 변환을 적용한 뒤 AOSP spline에 위임**하는 것이
가장 직접적이다. friction 변경이나 단일 scale로는 Samsung의 비선형 특성을
재현할 수 없음이 위 분석에서 확인되었다.

### 곡선 fit

Galaxy S23+ 측정 데이터에서, "AOSP spline에 어떤 v_mod를 넣어야 Samsung의
거리가 나오는지"를 역산한 표 (`d ∝ v^1.736`을 역으로 풀어):

| v_input | v_mod | ratio = v_mod / v_input |
|--------:|------:|------------------------:|
|    1000 |  1599 |                   1.599 |
|    2000 |  2994 |                   1.497 |
|    3000 |  4156 |                   1.385 |
|    5000 |  6171 |                   1.234 |
|    8000 |  8636 |                   1.080 |
|   12000 | 11399 |                   0.950 |

`ratio = a + b · ln(v)` 모델로 최소제곱 회귀:

```
ratio = 3.510 - 0.2695 · ln(v)
v_mod = v · ratio
```

| v | 측정 ratio | 예측 ratio | 잔차 |
|--:|--:|--:|--:|
| 1000 | 1.599 | 1.648 | +3% |
| 2000 | 1.497 | 1.462 | -2% |
| 3000 | 1.385 | 1.352 | -2% |
| 5000 | 1.234 | 1.215 | -2% |
| 8000 | 1.080 | 1.088 | +1% |
| 12000 | 0.950 | 0.978 | +3% |

전 구간 ±3% 이내. 시각적으로 구분 안 되는 정확도.

### 구현

`SamsungLikeFlingBehavior.kt`:

```kotlin
internal class SamsungLikeFlingBehavior(
    private val delegate: FlingBehavior,
) : FlingBehavior {
    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        val transformed = transformVelocity(initialVelocity)
        return with(delegate) { performFling(transformed) }
    }

    companion object {
        fun transformVelocity(v: Float): Float {
            val absV = abs(v)
            if (absV < 1f) return v
            val ratio = (3.510f - 0.2695f * ln(absV)).coerceIn(0.4f, 4.0f)
            return absV * ratio * sign(v)
        }
    }
}
```

`ScrollableDefaults.flingBehavior()` (Compose 기본 = AOSP 호환 spline) 위에
이 wrapper를 얹어 사용. 모든 디바이스에서 동일한 Samsung-like 곡선이 나온다.

### Delegate 선택의 함정

`SamsungLikeFlingBehavior`는 **반드시 AOSP 호환 spec 위에** 얹어야 한다.

| Delegate | Pixel 결과 | Samsung 결과 |
|---|---|---|
| `ScrollableDefaults.flingBehavior()` (AOSP) | Samsung-like ✓ | Samsung-like ✓ (일관) |
| `OverScrollerFlingBehavior` | Samsung-like ✓ | **Samsung × Samsung** (지나치게 김) |

Samsung에서 `OverScrollerFlingBehavior`는 framework가 이미 Samsung-tuned이므로,
거기에 또 Samsung 변환을 얹으면 두 번 적용되어 fling이 비현실적으로 길어진다.
Compose의 AOSP-동등 spec을 delegate로 두면 어느 디바이스든 출발점이 동일하므로
변환 후 결과도 동일.

### 한계와 주의점

- fit은 **Galaxy S23+ One UI 6 (sdk=36)** 한 디바이스 데이터.
  다른 Samsung 모델(특히 폴드 시리즈)이나 One UI 7+에서는 곡선이 다를 수 있음.
- `ratio`는 v=149000 부근에서 음수가 되므로 `[0.4, 4.0]`으로 clamp.
  현실적인 fling 속도(~10000 px/s 이하)에서는 영향 없음.
- 매우 빠른 fling(v > 10000)에서 Samsung 실측은 AOSP보다 짧아진다.
  현재 fit은 그 영역까지 모방하지만, 사용자가 "더 길게"를 원하면 이 부분만
  분기로 처리하는 변형 가능.

### 검증

`MainActivity` 시작 시 `FlingDiagnostics.kt`의 `--- SamsungLike transform preview ---`
섹션에서 각 v에 대해 `v_mod`와 그 v_mod를 Compose spec에 넣었을 때의 거리를 출력.
Galaxy S23+의 OverScroller 컬럼과 비교하면 fit 정확도를 즉시 확인 가능.

## 지수 감쇠(Exponential decay) — 부드럽고 더 멀리 나가는 곡선

SamsungLike도 좋지만 끝 부분이 또렷하게 멈춘다(스플라인의 유한 시간 정지).
"부드럽게 점근하며 사라지는" 느낌과 약간 더 긴 거리를 원할 때 사용할 수 있는 구현.

### 모델

```
position(t) = (v₀ / f) · (1 − exp(−f · t))
velocity(t) = v₀ · exp(−f · t)
```

Android 스플라인과 본질적 차이:

| 항목 | 스플라인 (Compose 기본/Samsung) | 지수 |
|---|---|---|
| 종료 | 유한 시간에 정확히 정지 | 점근선에 한없이 다가감 (threshold로 잘라냄) |
| 거리 ∝ v | `v^1.736` | `v^1` (선형) |
| 끝 부분 | 또렷하게 멈춤 | 부드럽게 사라짐 (긴 꼬리) |
| 저속 거리 | 작음 | 비교적 큼 (작은 플릭에도 반응) |
| 지속 시간 | 짧음 (~0.8 sec @ v=5000) | 김 (~2.2 sec) |

### 파라미터

`FloatExponentialDecaySpec(frictionMultiplier, absVelocityThreshold)`:
- friction = `4.2 × frictionMultiplier`
- 거리 ≈ `(v − threshold) / friction`
- 지속 시간 ≈ `ln(v / threshold) / friction`

이 프로젝트에서는:
- `frictionMultiplier = 0.43` → friction ≈ 1.81 → 거리 ≈ v/1.81
- `absVelocityThreshold = 100 px/s` → 너무 길게 끌리지 않게 종료

| v | Exponential 거리 | SamsungLike 거리 | Exp / Samsung | Exponential 지속 |
|--:|--:|--:|--:|--:|
| 1000 | 497 | 213 | 2.34x | 1.27 sec |
| 2000 | 1050 | 575 | 1.83x | 1.65 sec |
| 3000 | 1602 | 1016 | 1.58x | 1.87 sec |
| 5000 | 2707 | 2047 | 1.32x | 2.17 sec |
| 8000 | 4365 | 3823 | 1.14x | 2.43 sec |
| 12000 | 6575 | 6432 | 1.02x | 2.65 sec |

지수의 선형 거리(v¹) 특성상 **저속에서 더 적극적으로 미끄러진다.** 작은 플릭에도
한 칸 정도 부드럽게 흘러가는 응답성이 따라온다.

### 구현

`ExponentialFlingBehavior.kt` — `FlingBehavior`를 직접 구현하고 내부에서
`AnimationState.animateDecay(flingDecay)`로 지수 감쇠 곡선을 따라간다:

```kotlin
internal class ExponentialFlingBehavior(
    private val flingDecay: DecayAnimationSpec<Float>,
) : FlingBehavior {
    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        if (abs(initialVelocity) <= 1f) return 0f
        var velocityLeft = initialVelocity
        var lastValue = 0f
        try {
            AnimationState(0f, initialVelocity).animateDecay(flingDecay) {
                val delta = value - lastValue
                val consumed = scrollBy(delta)
                lastValue = value
                velocityLeft = velocity
                if (abs(delta - consumed) > 0.5f) cancelAnimation()
            }
        } catch (_: CancellationException) {}
        return velocityLeft
    }
}
```

`Compose`의 `DefaultFlingBehavior`와 동일한 패턴 (`internal`이라 직접 사용 못 해 같은 로직 재구현).

### 튜닝 팁

- **거리를 더 늘리고 싶다**: `frictionMultiplier`를 낮춘다 (0.35 → ~v/1.47).
  대신 저속에서 "너무 미끄러진다" 느낌이 강해질 수 있음.
- **꼬리를 빨리 끊고 싶다**: `absVelocityThreshold`를 올린다 (100 → 200 정도).
  부드러움이 약간 줄어드는 대신 fling이 명확히 끝남.

## 미해결/추가 조사 사항

- Samsung이 어느 상수를 정확히 어떻게 바꿨는지: `Inflection` 변경 vs
  velocity 입력에 bias 추가 vs `DecelerationRate` 변경. 추가 데이터 포인트
  (예: v=500, 1500, 4000, 10000)로 곡선 형태를 더 촘촘히 측정하면 회귀 가능.
- Samsung 다른 모델(S22, Note 시리즈)에서도 동일한 곡선인지 검증.
- `ViewConfiguration.setFriction()` 호출이 framework 내부 어딘가에서
  발생하는지(우리가 측정한 시점 이후), 또는 OverScroller 클래스 자체가
  교체된 것인지 — 후자가 더 가능성 높음 (Samsung framework dump 필요).

## 참고

- 측정 코드: `app/src/main/java/com/isaac/scrolltest/FlingDiagnostics.kt`

### AOSP ↔ Compose 포트 상수 비교 (byte-level 일치 확인)

AOSP 원본 (`frameworks/base/core/java/android/widget/OverScroller.java`,
main 브랜치, 2026-04-28 시점 가져옴):

```java
private static float DECELERATION_RATE = (float) (Math.log(0.78) / Math.log(0.9));
private static final float INFLEXION = 0.35f;
private static final float START_TENSION = 0.5f;
private static final float END_TENSION = 1.0f;
private static final float P1 = START_TENSION * INFLEXION;
private static final float P2 = 1.0f - END_TENSION * (1.0f - INFLEXION);
mPhysicalCoeff = SensorManager.GRAVITY_EARTH * 39.37f * ppi * 0.84f;
mFlingFriction = ViewConfiguration.getScrollFriction();
```

Compose 포트 (`androidx.compose.animation:1.10.4` AAR sources):

```kotlin
// SplineBasedDecay.kt
private const val Inflection = 0.35f
private const val StartTension = 0.5f
private const val EndTension = 1.0f
private const val P1 = StartTension * Inflection
private const val P2 = 1.0f - EndTension * (1.0f - Inflection)

// FlingCalculator.kt
private val DecelerationRate = (ln(0.78) / ln(0.9)).toFloat()
private fun computeDeceleration(friction: Float, density: Float): Float =
    GravityEarth * InchesPerMeter * density * 160f * friction
//  GravityEarth = 9.80665f, InchesPerMeter = 39.37f
//  호출: computeDeceleration(0.84f, density.density)

// SplineBasedFloatDecayAnimationSpec.android.kt
internal actual val platformFlingScrollFriction = ViewConfiguration.getScrollFriction()
```

`AndroidFlingSpline` 클래스 docstring:
> "The native Android fling scroll spline and the ability to sample it.
>  Ported from `android.widget.Scroller`."

| 항목 | AOSP | Compose | 일치 |
|---|---|---|---|
| `DECELERATION_RATE` | `ln(0.78)/ln(0.9)` | 동일 | ✓ |
| `INFLEXION` / `Inflection` | `0.35f` | `0.35f` | ✓ |
| `START_TENSION` | `0.5f` | `0.5f` | ✓ |
| `END_TENSION` | `1.0f` | `1.0f` | ✓ |
| `P1`, `P2` | 동일 식 | 동일 식 | ✓ |
| 물리계수 | `g * 39.37 * ppi * 0.84` | `g * 39.37 * (density*160) * 0.84` | ✓ |
| 마찰 | `ViewConfiguration.getScrollFriction()` | 동일 | ✓ |

따라서 "Pixel에서 ratio≈1.0"은 framework `OverScroller`가 AOSP 그대로임을,
"Samsung에서 ratio가 비선형으로 어긋남"은 framework `OverScroller`가
AOSP에서 변형되었음을 직접 의미한다.
