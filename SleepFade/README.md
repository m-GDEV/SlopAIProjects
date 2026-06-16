# SleepFade

Fade out media volume while you fall asleep.

Opens any media-playing app (YouTube, VLC, Spotify, etc.), start a fade in SleepFade, and your volume will gradually decrease to 0 over a chosen duration — then the screen locks.

## Features

- **3 fade curves**: Linear, Exponential, Logarithmic
- **7 preset durations**: 5m, 10m, 15m, 20m, 30m, 45m, 60m + fine-tune slider
- **Real-time histogram**: visual volume profile as the fade runs
- **Foreground service**: fade continues even if you leave the app
- **Screen auto-lock**: locks phone when fade completes (requires Device Admin)
- **Material You**: dynamic colors + dark mode support (Android 12+)
- **Volume guards**: warns if volume is below 30%, prevents fade if already at 0%

## Build

```bash
./gradlew installDebug
```

Requires Android SDK (targets API 34, min API 26).

## Permissions

| Permission | Purpose |
|---|---|
| `MODIFY_AUDIO_SETTINGS` | Control media volume |
| `FOREGROUND_SERVICE` | Background fade execution |
| `POST_NOTIFICATIONS` | Fade notification with stop action |
| `BIND_DEVICE_ADMIN` | Screen lock on fade complete (optional) |

Device Admin must be enabled manually: Settings → Security → Device admin apps → SleepFade.

## OpenCode Session

This project was built interactively with OpenCode using session `ses_132454635ffeyMgqR0Fy46vU7N`. The full development conversation — debugging Samsung admin activation, iterating on UI, and tuning the fade algorithm — is preserved in that session log.

## Stack

- **Kotlin** — main language
- **Coroutines** — async fade loop
- **Material Components** — Material 3 theme + chips
- **AndroidX Lifecycle** — LiveData for state observation
- **Zero third-party SDKs** — pure Android SDK
