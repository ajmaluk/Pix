# Pix XR — Wave A Report (Foundation)

Date: 2026-12-31  
Branch: `pix-development` (not merged to `main`, no release/publish)  
Base commit: `3fb90ec` (`origin/main`)  
Upstream remote: `https://github.com/yessGlory17/android-vision.git`  
Provenance labels: **[Verified]** source/command output · **[Measured]** build/test artifact measurement · **[Assumption]** proposal/target · **[Unverified]** needs physical Galaxy A54 + Irusu Play VR Ultra proof.

## 1. Setup & Baseline
- **[Verified]** Cloned `https://github.com/ajmaluk/Pix.git` to `/Users/uk/Development/Pix`, added `upstream` remote, created branch `pix-development`.
- **[Verified]** Extracted `Pix-plan.zip` docs plus `TASK-PLAN.md` and `ANTIGRAVITY-WAVE-A-PROMPT.md` into `docs/plan/` and copied `AGENTS.md` into `docs/AGENTS.md` (commit `768a746`).
- **[Verified]** Toolchain/env fix only (no repo changes): default non-interactive shell lacked `ANDROID_HOME` and `JAVA_HOME`, so commands explicitly exported `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home` and `ANDROID_HOME=/Users/uk/Library/Android/sdk`.
- **[Measured]** Baseline command: `./gradlew :app:assembleDebug :app:testDebugUnitTest`
  - Result: `BUILD SUCCESSFUL in 1m 32s` (45 actionable tasks).
  - Baseline APK: `app/build/outputs/apk/debug/app-debug.apk`, **78,081,285 bytes**, SHA-256 `45b31242bab386b11d61bdb64f37ab7590ebdc1fa81e594d114ffeea9e9e501b`.
  - Baseline unit tests: `CoreTest` **10/10 passed** (0 failures, 0 errors, 0 skipped).

## 2. Done per Slice (in order, commit per slice)

### Slice 0B — Diagnostics (`a66dc6c`)
- **[Verified]** Added zero-allocation hot-path frame recording (`SessionDiagnostics.recordFrame`) with pre-allocated `FloatArray` ring buffers (`120` frames) and bounded session log (`1800` samples = 30 min @ 1 Hz, evicting oldest).
- **[Verified]** Tracks FPS, avg/p95/worst frame interval, dropped frames (`> 22.0 ms`, labelled `[Assumption]` target for 60 Hz + jitter), Android thermal status, API 30+ thermal headroom (queried off the GL thread in `watchWindows`), battery temp/%, SoC temp (explicitly `UNAVAILABLE`), hand status, camera status, window count/max, and lifecycle gaps (`> 500 ms` ignored as dropped frames).
- **[Verified]** Optional HUD overlay (`Prefs.diagnostics`, default `false`) toggleable in `StartActivity` and in-VR Settings; auto-saves bounded CSV to `getExternalFilesDir("logs")/session-latest.log` on `onStop()` and exports via `ACTION_CREATE_DOCUMENT` (zero storage permission, zero manifest edits).
- **Files:** `Diagnostics.kt`, `DiagnosticsTest.kt`, `Prefs.kt`, `ThermalGuard.kt`, `CameraFeed.kt`, `Scene.kt`, `VrActivity.kt`, `StartActivity.kt`.

### Slice 1 — Safe-Cancel (`7614f89`)
- **[Verified]** Fixed upstream safe-cancel bug: `PinchDetector.lost()` / `reset()` / `cancel()` / `lowConfidence()` while pinched now emit `onPinchCancel()`, NEVER `onPinchUp()`. Added `needOpenAfterCancel` guard so reappearing pinched does not spuriously re-click.
- **[Verified]** Extracted pure-Kotlin `TouchForwarder` in `AppWindow.kt`: sends `MotionEvent.ACTION_CANCEL` on cancel or window destruction, ignores duplicate cancels/ups, suppresses future events after close. Updated `ShellService.kt` so `ACTION_CANCEL` sends `pressure = 0f`.
- **[Verified]** Wired `Scene.cancelInteraction()` across tracking loss, low confidence, `onStop()` pause, `ThermalGuard` `HOT`/`CRITICAL`, window close (including grab/corner drags via `pressed?.panel === win.panel`), Shizuku disconnect, camera error, `MotionEvent.ACTION_CANCEL`, and `KeyEvent.FLAG_CANCELED`. Restores pre-grab window pose (`GrabSnapshot`) and discards corner resize preview without calling `resizeTo()`.
- **[Verified]** Updated `CoreTest.pinchClicksOnceAndSurvivesShortLoss` expectation from `"DUDUL"` to `"DUDCL"` to match the fixed safe-cancel contract.
- **Files:** `PinchDetector.kt`, `AppWindow.kt`, `ShellService.kt`, `CameraFeed.kt`, `Scene.kt`, `VrActivity.kt`, `CoreTest.kt`, `SafeCancelTest.kt`.

### Slice 2 — Thermal / Performance Controller (`5c2982d`)
- **[Verified]** Added `ThermalController` adaptive ladder with order: `FULL (1.4x, 1280x960, 30/60/140ms, win 30fps)` → `RENDER_SCALE (1.2x)` → `PASSTHROUGH_RES (1.1x, 960x720)` → `HAND_RATE (1.0x, 60/120/250ms)` → `ENV_EFFECTS (640x480, reduced blend/mipmap cadence)` → `WINDOW_FPS (0.9x, target 20fps)` → `SUSPEND_SECONDARY (0.85x, detach non-focused window surfaces)` → `CAMERA_PAUSED_HOT (hard guard)` → `SAFE_EXIT (hard guard)`.
- **[Verified]** Hysteresis (`1.5°C`) + recovery dwell (`10 s`, one step down at a time); immediate escalation when hotter; `SAFE_EXIT` is sticky. Hard `ThermalGuard` preserved unchanged (`43°C` battery / `THERMAL_STATUS_SEVERE` pauses camera; `47°C` / `THERMAL_STATUS_CRITICAL` exits VR). Refresh rate preference remains `60 Hz`.
- **[Verified]** Distinguished `androidThermalStatus`, `thermalHeadroom`, `batteryTempC`, `socTempC` (null/`UNAVAIL`), and `surfaceTempC` (null/`UNAVAIL`), plus `WorkloadProfile` notes in code and diagnostics note field.
- **[Unverified]** Runtime `windowFps` change on an already-created `VirtualDisplay` is only tracked in `ThermalController.Rung`/diagnostics because Android 14 `VirtualDisplayConfig.setRequestedRefreshRate` is set at display creation; recreating live displays dynamically was deferred rather than risking app kills.
- **Files:** `ThermalController.kt`, `ThermalControllerTest.kt`, `CameraFeed.kt`, `Environment.kt`, `Scene.kt`, `VrActivity.kt`.

### Slice 3 — DeviceProfile + Calibration Basics (`10fe9f2`)
- **[Verified]** Removed Poco F5 hardcoded `Environment.CAM_TAN_X=0.694f / CAM_TAN_Y=0.521f`. Grep confirmed zero remaining `CAM_TAN_` or Poco F5 constants in `app/src/main/` (only explanatory comments in `DeviceProfile.kt`).
- **[Verified]** Added `DeviceProfile` covering camera intrinsics, camera-to-head extrinsic, eye/IPD, display/lens (`LensGeometry.DEFAULT_K1`/`DEFAULT_K2`), and timestamps, with explicit `CalibrationSource` provenance (`ARCORE_INTRINSICS`, `CAMERA2_INTRINSICS`, `CAMERA2_SENSOR_GEOMETRY`, `MEASURED_PROFILE`, `DEFAULT_FALLBACK`).
- **[Verified]** Probes static Camera2 `LENS_INTRINSIC_CALIBRATION` (or focal length + physical sensor size with aspect-ratio crop) without opening the camera; upgrades live from ARCore `textureIntrinsics` once available; falls back to generic `0.70 / 0.525` marked `DEFAULT_FALLBACK` (not labelled A54-verified). Deterministic `serialize()`/`deserialize()` included for persistence without new dependencies.
- **Files:** `DeviceProfile.kt`, `DeviceProfileTest.kt`, `LensGeometry.kt`, `Environment.kt`, `CameraFeed.kt`, `Room.kt`, `Scene.kt`, `VrActivity.kt`.

### Slice 4 — Capture-Time Head Pose (`87b0059`)
- **[Verified]** Added fixed-capacity, zero-allocation `HeadPoseBuffer` (`256` quaternion samples, `ELAPSED_REALTIME_NANOS` domain, shortest-arc SLERP interpolation, explicit `EXACT` / `INTERPOLATED` / `CLAMPED_RECENT` / `STALE` / `EMPTY` / `DOMAIN_MISMATCH` statuses, `reset()` epoch handling on recenter/stop, clock compatibility check).
- **[Verified]** `HeadTracker` records sensor rotation samples on the sensor thread and exposes `capturePoseMatrix()`. `Environment` tags both async PBO readback slots with `(capturePose, capturePoseValid, captureTimeNs)`. `CameraFeed` carries capture-time pose across both CameraX (`image.imageInfo.timestamp`) and ARCore paths. `Scene.toWorld()` projects hand rays and fingertip markers using capture-time pose (falling back to `headNow` only if invalid/stale, counted via `capturePoseFallbacks`).
- **Files:** `HeadPoseBuffer.kt`, `HeadPoseBufferTest.kt`, `HeadTracker.kt`, `Room.kt`, `Environment.kt`, `CameraFeed.kt`, `Scene.kt`, `VrActivity.kt`.

### Slice 5 — InputArbiter (`0314cfb`)
- **[Verified]** Added `InputArbiter` arbitrating `HAND`, `GAZE_PINCH`, `CONTROLLER`, `VOLUME`, and `DWELL` with exclusive press ownership, blocked competing down/up conflict counting, `canDwell()` policy, `allowsHandRay()` guard, per-source cancel (so hand loss never cancels an active controller/volume drag), and `cancelAll()` for global safe-cancel paths.
- **[Verified]** Integrated into `Scene` and `VrActivity` (incl. `onPointerModeChanged()` safe-cancel when switching hand pointer vs gaze+pinch, and preserving empty-space pinch ownership so `handRelease()` always clears `InputArbiter`).
- **Files:** `InputArbiter.kt`, `InputArbiterTest.kt`, `Scene.kt`, `VrActivity.kt`.

## 3. Verification Commands & Exact Results
- Final build + tests command (same env exports as baseline):
  `./gradlew :app:assembleDebug :app:testDebugUnitTest`
  - Result: **[Measured]** `BUILD SUCCESSFUL in 2s` (configuration cache reused, 45 actionable tasks).
  - Final APK: `app/build/outputs/apk/debug/app-debug.apk`, **78,549,875 bytes** (+468,590 bytes vs baseline), SHA-256 `2513b7928a540ff510e90ec2816d59da0177a451665674fc9277ce6886b7140e`.
  - Unit tests: **[Measured]** **38/38 passed** (0 failures, 0 errors, 0 skipped):
    - `CoreTest`: 10
    - `DiagnosticsTest`: 4
    - `SafeCancelTest`: 6
    - `ThermalControllerTest`: 5
    - `DeviceProfileTest`: 4
    - `HeadPoseBufferTest`: 4
    - `InputArbiterTest`: 5
- Privacy / rules checks:
  - **[Verified]** Merged debug manifest check (`grep -rn "android.permission.INTERNET" app/build/intermediates/merged_manifests/debug/`): **0 matches — no `INTERNET` permission.**
  - **[Verified]** `ShellService.kt` diff limited to `ACTION_CANCEL` `pressure = 0f`; no unrestricted shell, input still restricted to own virtual displays.
  - **[Verified]** `LICENSE`, `README.md`, and `Inter-OFL.txt` GPL-3.0/OFL notices preserved intact.

## 4. Unproven & Exact Ajmal Device-Test Steps (Galaxy A54 + Irusu Play VR Ultra)
All runtime behavior below is **[Unverified]** on hardware until tested on A54 + Irusu:
1. **Install & diagnostics check (0B):** Install `app-debug.apk`, enable `Diagnostics overlay` on `StartActivity`, enter VR for 2 minutes, exit, tap `Export last session log` (`pix-session-log.csv`). Verify FPS/frame/drop/battery/thermal status populate as `MEASURED` and SoC temp prints `UNAVAIL`. Check overlay readability and confirm no noticeable stutter.
2. **Safe-cancel trials (1):** Open a safe app window (e.g. Calculator/Notes/browser with a clickable button). Do **20/20 trials**: pinch and hold over a button, then abruptly hide hand / pull hand out of camera / press Home / lock screen / pause VR / stop Shizuku. Verify **0 accidental clicks** and grabbed window returns to its original pose on cancel.
3. **Thermal ladder 30-min log (2):** Run a 30-minute MR passthrough + 1 app window session (optionally 2nd window briefly). Export session log CSV. Confirm rung progression (`FULL -> RENDER_SCALE -> ...`), hysteresis (no rapid flapping), secondary window pause if reached, hard camera pause at `~43°C` / `SEVERE`, and clean exit at `~47°C` / `CRITICAL` (if reached — do not force unsafe heat!).
4. **DeviceProfile & FOV check (3):** Inspect `logcat -s Vision | grep profile` on A54 launch and after ARCore tracking starts. Record whether A54 reports `CAMERA2_INTRINSICS`, `CAMERA2_SENSOR_GEOMETRY`, or `ARCORE_INTRINSICS`, and check passthrough world scale / headset alignment inside Irusu.
5. **Capture-time hand pose (4):** In MR passthrough with hands on, pinch and steadily hold fingertips while turning head left/right slowly and briskly; capture short screen recording to judge ray stability vs lag, and inspect `poseFb=` in exported CSV `note` column.
6. **InputArbiter conflict test (5):** Hold volume-up (or BT controller `A`) over a panel/window while moving/losing hand, and vice versa (pinch while pressing volume-up). Verify only one input owns the interaction, hand loss doesn't abort a controller drag, and `cfl=` increments on blocked conflicts.
7. **Physical headset gate (0A, 1 Jan):** Verify Irusu fit, unobstructed rear camera view, IPD/focus comfort, USB-C audio, controller pairing, and capacitive/headset button.

## 5. Blockers / Risks
- **Hardware gate:** Irusu Play VR Ultra rear-camera cutout visibility and A54 in-headset lens comfort remain **[Unverified]** until headset arrival (1 Jan 2027).
- **Camera-to-head extrinsic & lens distortion:** `DeviceProfile.cameraToHead` defaults to zero offset (`DEFAULT_FALLBACK`) until Wave B/calibration wizard measures real A54 offset inside the headset.
- **Dynamic virtual-display FPS:** Runtime `windowFps` reduction on already-open virtual displays is not dynamically mutated (creation-time API 34+ constraint); currently tracked in `ThermalController` + diagnostics only.
- **Low-confidence threshold tuning:** `PinchDetector.MIN_CONFIDENCE = 0.45f` using MediaPipe handedness score is an **[Assumption]**; tune on real A54 lighting/skin-tone recordings if legitimate pinches drop early.
- **Compiler warnings (pre-existing upstream):** 3 Kotlin parameter-name warnings in `StartActivity.kt` / `VrActivity.kt` (`state`/`e` vs `savedInstanceState`/`event`).

## 6. One Next Action
**Install `app-debug.apk` on Galaxy A54 (wait for Irusu on 1 Jan for stereo/camera gate), run steps 1–7 above, and share the exported `pix-session-log.csv` + short videos for d2k diff gate before starting Wave B.**
