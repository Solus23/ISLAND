# Dynamic Island Android

A native Kotlin & Jetpack Compose **Dynamic Island** experience for Android combining iOS-inspired AMOLED fluidity, OriginOS-style motion, and dark Liquid Glass surfaces with real Android system integrations.

## Features

- **Adaptive Floating Overlay (`IslandOverlayService`)**: Real `WindowManager` (`TYPE_APPLICATION_OVERLAY`) floating pill with duplicate-window prevention, configuration change handling, outside-touch collapse, and safe cleanup.
- **Liquid Glass & True AMOLED Engine**: Pure `#000000` AMOLED compact pill, translucent dark Liquid Glass expanded panel, native `RenderEffect` blur on Android 12+ (API 31+) with layered glass fallback on API 26–30, and adaptive accent rim lighting.
- **Real System Integrations**:
  - **Notifications**: `NotificationListenerService` with app icon extraction, app allow-list filtering, content-intent launch, notification actions, and clearable dismissal.
  - **Media Playback**: `MediaSessionManager` + `MediaController` live artwork, track metadata, duration progress, play/pause, and skip controls.
  - **Battery & Charging**: `BatteryManager` + system broadcast detection for charging state, percentage, full charge, and low battery alerts.
  - **Bluetooth Accessories**: Connection status, device category detection, and battery level when exposed by Android.
  - **Volume HUD**: Event-driven `AudioManager` volume feedback without intercepting hardware volume buttons.
  - **Monotonic Timer & Stopwatch**: App-owned countdown timer and lap-capable stopwatch powered by `SystemClock.elapsedRealtime()`.
  - **Call Status**: Privacy-respecting call state and duration detection without requesting default dialer privileges.
- **5-Section Customization Dashboard**: Home (Live Preview Stage + Master Switch), Style (AMOLED/Liquid Glass, dimensions, glow, motion), Activities, Gestures, and System Settings (Permission Manager, OEM Battery Guidance, Diagnostics, Reset).

## Architecture

Modular MVVM with clean separation:
- `domain/` — Typed `IslandActivity` sealed hierarchy, `IslandPreferences`, `ActivityStateEngine`, `IslandActivityManager`.
- `integrations/` — Event-driven Android system bridges (`NotificationListenerService`, `MediaSessionManager`, `BatteryManager`, `Bluetooth`, `AudioManager`, monotonic `TimerIntegration`, `CallIntegration`).
- `engine/` — `LiquidGlassEngine` & `AnimationEngine`.
- `services/` — `IslandOverlayService`, `BootCompletedReceiver`, `TestNotificationHelper`.
- `ui/` — Reusable Liquid Glass primitives, `DynamicIslandView`, `IslandPreviewStage`, and 5-screen Material 3 dashboard.
- `data/` — `DataStorePreferencesRepository`.

## Build & Test

```bash
# Run unit & Robolectric UI tests
./gradlew :app:testDebugUnitTest

# Run Android Lint
./gradlew :app:lintDebug

# Assemble Debug APK
./gradlew :app:assembleDebug
```

## Manufacturer Notes & Limitations

- **Samsung One UI / Xiaomi HyperOS / Vivo OriginOS / Realme UI**: Aggressive background task managers may suspend notification listener bridges after deep sleep. Set battery usage to **Unrestricted** in App Info.
- **Bluetooth Battery**: Displayed only when the connected accessory and Android OS expose battery telemetry via `ACTION_BATTERY_LEVEL_CHANGED`.
- **Call Integration**: Uses supported `AudioManager` mode, `CATEGORY_CALL` notifications, and optional `READ_PHONE_STATE`; never requests `ROLE_DIALER`.
- **Privacy**: All notification titles, media metadata, and settings remain strictly on-device.

## License

Licensed under the MIT License. See [LICENSE](LICENSE).
