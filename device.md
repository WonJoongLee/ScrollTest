# 테스트 디바이스 정보

스크롤 비교 테스트에 사용한 실기기 정보입니다.

| 항목 | 값 |
|---|---|
| ADB 디바이스 ID | `R3CW206CAME` |
| 해상도 | 1080 × 2340 px |
| 밀도 | 450 dpi (1 dp ≈ 2.81 px) |

## 확인 명령어

```bash
adb devices
adb shell wm size
adb shell wm density
```

## 스와이프 테스트 명령어

화면 중앙에서 위로 스와이프 (스크롤 시뮬레이션):

```bash
adb shell input swipe 540 1500 540 900 150
```
