# Dynamic Island Android

A native Kotlin & Jetpack Compose **Dynamic Island** experience for Android combining fluid iOS-inspired spring morphing, strict **opaque AMOLED dark** aesthetics, OriginOS-style live activities, and real Android system integrations.

## Design Mandate: Strictly Opaque AMOLED (Zero Glass UI)

Every screen, floating pill, expanded panel, card, and dialog uses solid opaque surfaces:
- **Compact & Idle Pill**: Pure AMOLED black (`#000000`)
- **Expanded Panels**: Solid charcoal (`#12141A`)
- **Cards & Controls**: Opaque dark slate (`#191D26`) and recessed wells (`#0D0F14`)
- **Borders & Accents**: Crisp 1dp opaque hairlines (`#2A2F3D`) with refined blue (`#38BDF8`) and violet (`#8B5CF6`) highlights
- **No Blur / No Glass**: Zero `RenderEffect` blur, zero `FLAG_BLUR_BEHIND`, zero glassmorphism, zero light mode

## Key Features

- **Continuous Top-Center Morph Engine (`AnimationEngine`)**: Slight horizontal anticipation (60 ms), overlapping width/height spring morph (190 ms), staggered content transitions (150 ms), crisp reverse collapse, notification stretch impulse with accent border flash, discrete charging pulse, velocity-tracked swipe gestures (`VelocityTracker`), double-tap to open source app, Settings-gated drag-to-reposition, and Reduced Motion support.
- **Bubbly UI & Selectable FX Modes (`AnimationFxMode` / `MagicalFxComponents`)**: Bouncy spring motion across switches, buttons, segment tabs, power ring, dock/rail, and `NavHost` transitions, paired with opaque-safe GPU `Canvas` effects — **Magical** (twinkling starlight sparkles & prism shimmer), **Gaming RGB** (chasing neon RGB sweep & micro-nodes), **Anime Aura** (electric speed-lines & twin energy arcs), **Bubbly** (spring controls & rising ring bubbles), and **Classic** (static hairline borders). All FX keep pure black/charcoal interiors with zero blur or glassmorphism and turn off cleanly under Reduced Motion.
- **Camera Collar, Pixel Matrix & Quick Hub (`CameraCollarToPillShape` / `PixelMatrixComponents`)**: Optional camera-attached Bezier ear-collar morphing shape, batched LED dot-matrix layer with reactive **Pixel Notch Pets** (**Cyber Cat**, **Pixel Ghost**, **Pulse Orb** — headphones on music, sleepy bob in silent mode, jump on tap), dual-layer 1px circular RGB halo border tracing the exact pill/collar outline, retro 5-bar `PixelEqualizerBars`, animated secondary mini-bubble progress/spin rings, live **Flip Clock Glance** (with real `TrafficStats` KB/s readout), and an inline **Quick Calc** bar with one-tap copy inside the Quick Island Hub.
- **Adaptive Floating Overlay (`IslandOverlayHost`)**: Shared host for `IslandOverlayService` (`TYPE_APPLICATION_OVERLAY`) and `IslandAccessibilityService` (`TYPE_ACCESSIBILITY_OVERLAY`) with outside-touch collapse, lock-screen redaction, landscape/per-app auto-hide, and safe cutout clamping.
- **Real OS System Integrations**:
  - **Notifications**: Grouped by app with swipeable/cyclable queue inside the expanded card, app icon extraction, inline direct reply, mark-as-read detection (`SEMANTIC_ACTION_MARK_AS_READ` or title match), OTP extraction, per-app rules (enabled, priority offset, privacy hide body, custom accent), and local 40-item history ring buffer.
  - **Media Playback**: `MediaSessionManager` + `MediaController` artwork, scrubber, play/pause/skip, audio output device label (`AudioManager`), session-provided favorite/custom actions, and metadata-only lyrics display.
  - **Multi-Timer & Stopwatch**: Multiple concurrent app-owned countdown timers (unique IDs with per-timer pause/resume/reset) plus lap-capable stopwatch powered by `SystemClock.elapsedRealtime()`.
  - **Live Activities**: Turn-by-turn Maps navigation, delivery, ride, flight, download/upload progress bars, and ongoing **Voice Recording** detection.
  - **Battery & Charging**: `BatteryManager` wattage, current, voltage, temperature, and real `PowerManager.isPowerSaveMode` badge.
  - **Device Status Monitor (`DeviceStatusMonitor`)**: Event-driven Wi-Fi, Airplane Mode, Do Not Disturb, Battery Saver, Rotation Lock, USB connection, and Android 15 (API 35+) Screen Recording callback.
  - **Privacy Dots**: Camera and microphone indicator dots (`enablePrivacyDots`).
  - **Galaxy A14 5G Cutout Preset**: Dedicated Infinity-V notch preset (`1080×2408`, 90Hz) and One UI background optimization guidance in `CutoutHelper` and `DeviceCompatibilityInfo`.
- **Backup & Restore**: Storage-permission-free JSON export/import (`PreferencesBackupManager`) with safe clamping and automatic coercion of legacy glass/light/blur settings to strict opaque AMOLED.

## Architecture

Modular MVVM with clean separation:
- `domain/model/` — Typed `IslandActivity` sealed hierarchy (including `DeviceStatusActivity` & `VOICE_RECORDING`), `IslandPreferences` (`CutoutProfile`, `PerAppRule`), `StyleProfile`.
- `domain/usecase/` — `ActivityStateEngine`, `IslandActivityManager` (`priorityOffset`, grouped notification cycling).
- `integrations/` — Event-driven Android OS bridges (`IslandNotificationListenerService`, `MediaIntegration`, `TimerIntegration`, `BatteryIntegration`, `DeviceStatusMonitor`, `BluetoothIntegration`, `CallIntegration`, `ClipboardAndDropIntegration`).
- `engine/` — `LiquidGlassEngine` (strictly opaque AMOLED token provider), `AnimationEngine`, `SmartIntentRecognizer`.
- `services/` — `IslandOverlayHost`, `IslandOverlayService`, `IslandAccessibilityService`, `BootCompletedReceiver`, `TestNotificationHelper`.
- `ui/` — `DynamicIslandView`, `CompactIslandContent`, `ExpandedIslandContent`, `OriginIslandCards`, `SystemIndicatorCards`, `IslandPreviewStage`, and 5-screen dashboard (`Home`, `Style`, `Activities`, `Gestures`, `System`).
- `data/` — `DataStorePreferencesRepository`, `PreferencesBackupManager`, `NotificationHistoryRepository`.

## Build & Test

```bash
# Run unit & Robolectric UI tests (pinned to SDK 36)
./gradlew :app:testDebugUnitTest --no-daemon

# Run Android Lint
./gradlew :app:lintDebug

# Assemble Debug APK
./gradlew :app:assembleDebug
```

## Real OS API Limits (No Root)

- **Lyrics**: Displayed only when a media app explicitly populates `android.media.metadata.LYRICS`.
- **Screen Recording**: Real callback requires Android 15 (API 35+); older APIs show an honest API-limit note.
- **Privacy Dots**: Android hides which app currently holds the camera or microphone sensor; microphone indicator requires API 29+.
- **Wi-Fi SSID**: Reading network names requires Location permission, so only connection state is shown.
- **Charging Wattage & Temp**: Depends on OEM `BatteryManager` reporting; unavailable sentinel values are omitted.
- **Media Favorite, Direct Reply & Mark-as-Read**: Shown only when the source app exposes them via `PlaybackState.CustomAction` or notification `Action`s.
- **Samsung One UI / Galaxy A14 5G**: Keep battery usage **Unrestricted** in App Info so Doze does not suspend the notification listener bridge.

## License

Licensed under the MIT License. See [LICENSE](LICENSE).
