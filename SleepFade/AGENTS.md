# SleepFade — AGENTS.md

## Project Structure

```
SleepFade/
├── app/src/main/
│   ├── AndroidManifest.xml              # Permissions, Activity, Service, AdminReceiver
│   ├── java/com/sleepfade/app/
│   │   ├── MainActivity.kt              # UI + user interaction
│   │   ├── FadeService.kt               # Foreground service + fade logic + FadeState
│   │   ├── VolumeHistogramView.kt       # Custom Canvas view for fade visualization
│   │   └── SleepFadeDeviceAdminReceiver.kt  # Device admin screen lock
│   └── res/
│       ├── layout/activity_main.xml     # All views: chips, slider, histogram, status
│       ├── values/themes.xml            # Material3 DayNight theme
│       ├── values-night/themes.xml      # Dark theme variant
│       └── xml/device_admin_policies.xml
├── build.gradle.kts, settings.gradle.kts, gradle.properties
```

## Architecture

- **Single activity** — no navigation, fragments, or ViewModel
- **Foreground service** — `FadeService` runs the fade loop on `Dispatchers.IO`
- **State observation** — `FadeService` companion holds a `MutableLiveData<FadeState>`; `MainActivity` observes it
- **No dependency injection** — manual service lookups via `getSystemService()`

## Key Decisions

### State management
`MutableLiveData` lives in `FadeService.Companion` (static singleton). Activity observes via `LifecycleOwner`. No ViewModel needed — single activity, no config-change survival required.

### Fade loop
Coroutine on `Dispatchers.IO`. Updates every 200ms. Posts `FadeState` via `postValue()` to avoid main-thread dependency. Calculates volume from continuous `Double` progress — the `displayPercent` on `FadeState` renders a smooth UI even with coarse integer volume steps (0–15 typical).

### Screen lock
Two-tier fallback:
1. `DevicePolicyManager.lockNow()` if admin is active
2. Nothing (screen times out naturally) if admin not available

### Admin activation
Samsung OneUI breaks `ACTION_ADD_DEVICE_ADMIN` (`SecDeviceAdminAdd` silently finishes). App tries the standard intent first, then opens the app info page (where Samsung lists admin options).

## Curve Formulas

```kotlin
Linear:       v = V0 * (1 - t/T)
Exponential:  v = V0 * (1 - t/T)²
Logarithmic:  v = V0 * (1 - ln(1 + t*(e-1)/T))
```

Shared between `FadeService.calculateVolume()` and `FadeService.calculatePercent()` (companion, used for display in histogram and status).

## Build & Run

```bash
./gradlew installDebug          # build + install on connected device
adb logcat -s FadeService       # watch fade logs in real-time
```

## Admin CLI (debug workaround)

If settings UI doesn't show SleepFade (Samsung):

```bash
adb shell dpm set-active-admin com.sleepfade.app/.SleepFadeDeviceAdminReceiver
```

## OpenCode Session

Built during session: `ses_132454635ffeyMgqR0Fy46vU7N`
