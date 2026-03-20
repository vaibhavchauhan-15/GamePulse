# GamePulse

GamePulse is an Android performance HUD app designed for mobile gaming sessions. It runs a foreground overlay service, gathers runtime telemetry in near real-time, and renders a draggable low-overhead on-screen HUD while your game is active.

The app is built with Kotlin + Jetpack Compose and targets modern Android versions with a permission-first flow (overlay, usage access, notifications).

## UI Preview

<table width="100%" style="table-layout: fixed;">
  <tr>
    <td width="35%" align="center" valign="top">
      <img src="app/asset/imagepages/home.png" alt="GamePulse Home" width="120" />
    </td>
    <td width="65%" valign="top">
      <b>Home</b><br/>
      Primary control center with overlay start/stop, live metric cards, and quick gaming actions.
    </td>
  </tr>
  <tr>
    <td width="35%" align="center" valign="top">
      <img src="app/asset/imagepages/stats.png" alt="GamePulse Stats" width="120" />
    </td>
    <td width="65%" valign="top">
      <b>Stats</b><br/>
      Metric toggles, sensor status, and profile presets for competitive, debug, and battery-focused modes.
    </td>
  </tr>
  <tr>
    <td width="35%" align="center" valign="top">
      <img src="app/asset/imagepages/overlay.png" alt="GamePulse Overlay" width="120" />
    </td>
    <td width="65%" valign="top">
      <b>Overlay</b><br/>
      Live preview to adjust layout, density, color engine, and opacity before applying HUD changes.
    </td>
  </tr>
  <tr>
    <td width="35%" align="center" valign="top">
      <img src="app/asset/imagepages/setting.png" alt="GamePulse Settings" width="120" />
    </td>
    <td width="65%" valign="top">
      <b>Settings</b><br/>
      Permission shortcuts, telemetry refresh control, and access to legal and open source information.
    </td>
  </tr>
</table>

## Core Capabilities

- Floating game overlay via foreground service and system overlay window
- Draggable HUD surface (touch and move)
- Runtime telemetry stream with configurable polling cadence
- Multiple telemetry sources with fallback logic for unstable device APIs
- Gaming mode optimization toggle
- Auto game detection using usage events
- Adaptive network polling based on interaction state and battery levels
- Profile-based metric selection: Competitive, Debug, Battery Saver, Custom
- Overlay customization: layout, density, color engine, opacity
- Config persistence via DataStore

## Feature Walkthrough

### 1. Home Tab

- Primary action to start/stop overlay
- Live metric cards (FPS, CPU, GPU temp/load, memory, battery current)
- Quick actions:
  - Gaming mode enable/disable
  - Auto game detection enable/disable
  - Adaptive mode enable/disable
  - Performance profile shortcut
- Network stability mini-chart with average/current ping and jitter

### 2. Stats Tab

- Per-metric toggles for active telemetry channels
- "Sensors online" status chip
- Saved profile cards:
  - Competitive
  - Debug
  - Battery Saver
- Telemetry preview card reflecting current selection

### 3. Overlay Tab

- Live simulation of overlay appearance
- Layout selection:
  - Horizontal
  - Vertical
  - Compact
- Density scaling:
  - Small
  - Medium
  - Large
- Color engine:
  - Neon Green
  - Electric Blue
  - RGB Gradient
- Opacity slider
- Apply/reset actions with feedback

### 4. Settings Tab

- Permission status cards and grant shortcuts for:
  - Draw over apps
  - Usage stats
  - Notifications
- Telemetry refresh interval slider (0.1s to 5.0s)
- Legal/document links in-app:
  - Privacy policy
  - Open source licenses

## App Architecture

### High-Level Flow

1. Main activity initializes Compose UI and permission onboarding.
2. Main view model orchestrates UI state, persistence, adaptive policy, and telemetry flow control.
3. Foreground overlay service owns the live streaming loop.
4. Performance repository aggregates monitor outputs into one snapshot model.
5. Overlay window controller formats and renders selected metrics.

### Main Components

- `MainActivity`
  - Permission progression
  - Overlay start/stop/update intent dispatch
  - UI event wiring
- `MainViewModel`
  - State container and feature logic
  - Adaptive intervals and game-detection automation
  - Config persistence via DataStore
- `OverlayForegroundService`
  - Foreground notification lifecycle
  - Streaming job management
  - Runtime config updates without full restart
- `OverlayWindowController`
  - Overlay window creation/removal
  - Drag behavior
  - Dynamic visual style updates
- `PerformanceRepository`
  - Metric sampling and smoothing
  - Fallback strategy when direct hardware readings are unavailable

## Telemetry Model

The app consolidates readings into a single `PerformanceSnapshot` containing:

- FPS estimate
- System and app CPU usage
- RAM used/total/available + low-memory signal
- Battery level, temperature, charging, health
- CPU temperature
- GPU usage and temperature
- Battery current draw (mA)
- Timestamp

## Metrics Pipeline Details

### FPS

- Captured via `Choreographer` frame callbacks
- Uses a 500ms rolling window for responsive estimates
- Reports 0 when frame signal becomes stale

### CPU

- Kotlin path reads `/proc/stat` and `/proc/self/stat`
- Native path (optional) provides system/app CPU and thermal sampling
- Smoothed before rendering to reduce jitter

### GPU

- Reads available GPU sysfs paths (KGSL/Mali where supported)
- Falls back gracefully when vendor paths are absent

### Thermal

- Reads thermal zones and attempts CPU/GPU resolution
- Normalizes raw values across device formats (millidegree, deci, etc.)

### Memory

- Uses Android memory APIs for used/total/available RAM and low-memory flag

### Battery

- Uses battery broadcast/system readings for level, temp, charging state, health, current

### Network

- Latency/jitter via probe hosts (`1.1.1.1`, `8.8.8.8`, `9.9.9.9`)
- Tries ICMP style probe and socket fallback
- Maintains rolling history for charting and averaging

## Adaptive Behavior

When adaptive mode is enabled, network polling interval changes based on runtime context:

- Screen off: slowest polling (battery priority)
- Low battery: reduced polling frequency
- Gaming mode active: tuned cadence for game-session stability
- Default mode: baseline interval

Telemetry polling itself is user-configurable and clamped to safe bounds.

## Permissions and Why They Are Needed

- `SYSTEM_ALERT_WINDOW`
  - Required to draw floating HUD over other apps
- `PACKAGE_USAGE_STATS`
  - Required for active app/game detection logic
- `POST_NOTIFICATIONS` (Android 13+)
  - Required for foreground service notification visibility
- `FOREGROUND_SERVICE` + special-use subtype
  - Required to keep overlay telemetry running reliably
- `KILL_BACKGROUND_PROCESSES`
  - Used by gaming optimization best-effort cleanup

## Build and Runtime Requirements

- Android Studio (latest stable recommended)
- Android SDK with API 36 platform installed
- Kotlin 2.2.x + AGP 9.1.x (as configured in project)
- Device/emulator:
  - Android 10+ (minSdk 29)
  - Physical device recommended for realistic telemetry

## Quick Start

1. Clone/open project in Android Studio.
2. Let Gradle sync complete.
3. Build and run the `app` module.
4. Grant requested permissions from the app.
5. Tap START OVERLAY on Home tab.

## Optional Native Metrics

Native collector is gated by a Gradle property.

- Default build: Kotlin-only monitors + fallbacks
- Native-enabled build: includes C++ collector

Enable native metrics with:

```bash
./gradlew assembleDebug -PenableNativeMetrics=true
```

If native build environment (NDK/CMake) is incomplete, keep this flag disabled.

## Foreground Service Behavior

- Starting overlay promotes service to foreground with low-priority persistent notification
- Service accepts runtime config updates (metrics/layout/density/color/opacity/polling)
- Service stops cleanly and tears down overlay window when requested

## Data Persistence

Overlay configuration is stored in DataStore:

- Selected profile
- Enabled metrics set
- Density, layout, color engine
- Overlay opacity

Config is restored at startup and reflected in UI state.

## Project Structure

```text
GamePulse/
  app/
    src/main/
      java/com/vaibhavchauhan/gamepulse/
        data/       # repository + DataStore preferences
        model/      # overlay config enums/models
        monitor/    # telemetry collectors
        service/    # foreground service + window controller
        ui/         # Compose screens, state, theming
        util/       # permissions + gaming optimization helpers
      cpp/          # optional native metrics collector
      res/          # android resources + launcher assets
    asset/imagepages/
      home.png
      stats.png
      overlay.png
      setting.png
  stitch/           # design references and prototype artifacts
```

## Troubleshooting

### Overlay does not appear

- Verify Draw Over Apps permission is granted
- Check foreground service notification is visible
- Confirm app is not aggressively battery-restricted by OEM settings

### Missing usage-based auto detection

- Grant Usage Stats access
- Some OEMs delay usage events; retry after launching a game for several seconds

### Windows build issues with locked files

- If `processDebugResources` fails due to locked intermediates, stop Gradle daemons and rebuild
- The project disables Gradle VFS watch to reduce recurring Windows file-handle lock issues

### Native build failures

- If NDK setup is invalid/missing, run without native metrics flag
- Repair Android SDK/NDK installation before enabling native collector

## Current Limitations

- FPS is an estimate from app frame callbacks, not guaranteed game-engine render FPS
- Thermal and GPU signals vary by OEM kernel exports
- Some metrics may be unavailable on locked-down devices and will fall back

## Security and Privacy Notes

- GamePulse operates on-device and focuses on local telemetry visualization
- Usage stats permission is only used for active app/game detection and mode automation
- Keep permission scope minimal and user-visible

## Roadmap Ideas

- Exportable telemetry sessions (CSV/JSON)
- Per-game profile auto-switching with rule editor
- Better GPU vendor abstraction layer
- Widget/quick settings tile for overlay control
- Instrumented benchmark mode for repeatable scenario testing

## License

Add your preferred license here (MIT/Apache-2.0/etc.) and include a LICENSE file.

