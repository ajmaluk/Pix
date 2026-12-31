# Pix XR Phase 0 Report — 31 Dec 2026

Labels: **[Verified]** source/tool evidence · **[Measured]** build/test/device observation · **[Assumption]** proposal/estimate · **[Unverified]** not yet proven.
Phase 0 only. No features implemented, no fork/push, nothing bought. Upstream source unchanged (`git status` clean).

## A. Executive summary
- [Verified] Base `yessGlory17/android-vision` @ `3fb90ec` (2026-12-19), GPL-3.0, single `:app` module, is a real working foundation: ARCore 6DoF + room planes, camera passthrough, MediaPipe hand/pinch, Shizuku virtual-display app windows, stereo lens-distortion rendering, thermal guard.
- [Measured] Unchanged upstream **builds** in this VM and **10/10 unit tests pass** (details §F).
- [Measured] Ajmal ran it on his Galaxy A54 (5 videos, flat view, 31 Dec): launcher, passthrough room scan + hand, Free Fire virtual-display window PASS; thermal camera-pause seen; Shizuku-off in last clip was intentional (Ajmal correction), all working after (§G, DEVICE-TEST-31DEC.md).
- [Unverified] In-headset experience: Irusu Play VR Ultra arrives 1 Jan 2027 — fit, rear-camera visibility, stereo comfort, controller, USB-C audio still gated.
- Recommendation: approve Phase 1 = device baseline + safe-cancel fix + A54 camera calibration + setup reliability, slice order §W. Ship Shizuku-first; embedded bridge later.

## B. Locked direction (Ajmal)
One efficient/optimized Pix app: phone + ordinary VR box → Vision Pro-style AR/MR; user needs only Pix (no root/computer/manual multi-app). Honest limits: first pairing/permissions, Google ARCore runtime, rear camera must see out, one offset camera ≠ binocular vision, DRM apps may be black, big screen ≠ more pixels, Guardian experimental only. Extra hardware only after base works.

## C. Repository / licence
[Verified] `dev.kurucan.vision` v1.24 (code 25), compileSdk 37 / minSdk 33 (Android 13) / targetSdk 35, Java 17, AGP 9.3.1, Gradle 9.6.1, release ABI arm64-v8a (debug +x86_64), release minify off, debug-signing fallback without keystore (never distribute). GPL-3.0: distributed derivatives carry source obligations; keep notices/credit; ARCore terms vs GPL needs qualified review before public release [Assumption: not a blocker for private Phase 1].

## D. Dependencies
[Verified] AndroidX Activity KTX 1.13.1, CameraX 1.6.2, MediaPipe Tasks Vision 1.5.0 (+ bundled `hand_landmarker.task` ~7.5MB), ARCore 1.58.0 (optional in manifest), Shizuku API/provider 13.1.5, JUnit 4.13.2. No TODO/FIXME markers. 20 Kotlin files ~4,924 lines; `Scene.kt` 1,241 lines is a god-class (refactor risk, do not blind-rewrite).

## E. Architecture (verified from source)
- `StartActivity`: setup/status, Shizuku state, toggles (dwell/hands/room/demo), stereo vs mono entry.
- `VrActivity` (737): GLES3 `GLSurfaceView`, fixed 60Hz preferred, stereo FBO at 1.4× quality + lens-distortion mesh pass, mono fallback, volume/gamepad input mapping, GL-context-loss = clean exit.
- `Scene`: launcher, ≤3 app windows (`MAX_WINDOWS=3`), settings, environments, wrist menu, room-scan UI, cinema, arrange/gather.
- `Environment`: procedural envs, room-painted equirect passthrough (4096×2048 pano), live camera quad, cinema dimming.
- `Room`: ARCore session, `LATEST_CAMERA_IMAGE`, H+V planes (can disable after scan), 6DoF aligned to head yaw, gyro drift correction, stall recovery. No Depth API, no occlusion mesh.
- `CameraFeed`: CameraX ImageAnalysis keep-latest; 1280×960 passthrough, 640×480 hands; MediaPipe VIDEO mode, **1 hand** (`setNumHands(1)`), GPU delegate + CPU fallback, adaptive 30/60/140ms detection.
- `HeadTracker`: game rotation vector + gyro prediction (~4ms sampling, 22ms display prediction cap 60ms), 3DoF alone; position only via ARCore.
- `PinchDetector`: hysteresis + 2-frame confirm + hand-loss tolerance.
- `LensGeometry`/`Prefs`: Cardboard-style distortion; IPD 54–74mm, lens distance 32–60mm, distortion 0–160%.
- `ShellClient/ShellService/IShellService.aidl`: Shizuku shell-identity service; trusted virtual displays (apps 30fps Android 14+, `APP_FPS=30`), launch via `am start --display`, regex-validated components, input injection only to own displays, hidden-API reflection (One UI/update breakage risk), restart after reboot.
- `AppWindow`: SurfaceTexture, default 1200×720, 400–2000px, 270dpi, touch/scroll forwarding.
- `ThermalGuard`: HOT ~43°C battery/SEVERE → camera pauses; CRITICAL ~47°C/CRITICAL → VR exits; 1.5°C hysteresis; binary response, no adaptive resolution/refresh yet.
- `DemoRecorder`: optional flat 1080p to Movies/Vision, no audio. Manifest: camera + high-sampling sensors; INTERNET etc. removed; backup off; GLES3 required.

## F. Baseline build + tests [Measured]
Toolchain installed in `~/workspace/pix-xr/toolchain/`: Temurin JDK 17.0.21.1, Android SDK platform android-37.0 + build-tools 37.0.0 (AGP auto-added 36.0.0), platform-tools, Gradle 9.6.1.
VM env fixes only (upstream untouched): Java localhost/IPv6 sandbox issue → `JAVA_TOOL_OPTIONS=-Djava.net.preferIPv4Stack=true`; egress-proxy TLS/auth breaks Java dependency downloads → local HTTP Maven mirror (127.0.0.1:18081, curl-fetched, cached) via Gradle init script in toolchain gradle-home; Gradle heap capped 1536m (in gradle-home properties), 1 worker, no parallel, in-process Kotlin. Wrapper download via Java fails through proxy, so the identical Gradle 9.6.1 binary was used directly.
Commands (from `android-vision/`, env JAVA_HOME/ANDROID_HOME/GRADLE_USER_HOME → toolchain, GRADLE_OPTS=-Xmx768m, JAVA_TOOL_OPTIONS as above):
- `gradle --no-daemon --no-configuration-cache --max-workers=1 -Dorg.gradle.parallel=false -Pkotlin.compiler.execution.strategy=in-process :app:assembleDebug`
  → **BUILD SUCCESSFUL in 14m18s**, 39 tasks. APK `app/build/outputs/apk/debug/app-debug.apk`, **78,081,285 bytes (75MB)**, SHA-256 `36dd809c7edf634b4c2dd089f0ea4ba605107fea2f48abb4a58b6edea6436068`. Warnings only: manifest permission-removal notices, unstripped native libs.
- `gradle ... :app:testDebugUnitTest` → **BUILD SUCCESSFUL in 1m22s; CoreTest 10 tests, 0 failures/errors/skipped.**
[Unverified] Release build, instrumentation/device tests (none upstream), performance on A54.

## G. Device evidence — A54, 31 Dec [Measured, flat view pre-headset]
From Ajmal's 5 videos (DEVICE-TEST-31DEC.md): PASS app launch/Moon env/launcher grid/settings (IPD 63→62mm, FOV/lens 100%, toggles)/env picker; PASS passthrough room scan with real room + hand visible ("Hand visible", 35–36°C, battery ~19–20%); PASS Free Fire window on virtual display (Shizuku path worked then). ISSUES: thermal "Phone is warm: camera paused" triggered during testing; later "Shizuku is off" was intentional per Ajmal; all working after turning back on. NOT PROVEN: in-headset stereo, camera out of headset, pinch drag, sustained FPS/heat, controller, USB-C audio.

## H. Critical bugs / risks found in source [Verified]
1. **Safe-cancel bug**: tracking loss while pinched currently *clicks*. `PinchDetector` lost-hand → reset → `onPinchUp` → `Scene.handRelease()` → `release()` → `onClick` if steady/hit (and `touchUp` into app windows). Fix first in Phase 1: loss = cancel/suspend, never click; restore pose on cancel. (Claude feature-detail claim verified in source.)
2. **Poco F5 camera constants**: `Environment.CAM_TAN_X=0.694 / CAM_TAN_Y=0.521` hardcoded from Poco F5 → passthrough FOV/scale wrong on A54 until calibrated (Camera2 intrinsics / measured profile).
3. **No capture-time pose for hand rays**: hand point is projected with current head pose, not pose at camera capture → ray lag/misalignment under head motion. (Claude claim verified: no timestamped pose stored in CameraFeed/Scene hand path.)
4. Hidden-API reflection (ShellService) may break on One UI/Android updates; Shizuku restart after reboot (upstream behaviour; Ajmal device Shizuku-off was intentional, not a failure).
5. Thermal response binary; fixed 60Hz + 1.4× render; sustained A54 Exynos/Mali perf unknown; thermal pause already triggered in flat testing.
6. Non-ARCore camera path Bitmap copy/rotate per frame + texture upload/mipmap; large pano GPU targets — perf/heat risks.
7. 1 hand only, fingertip dots (no articulated mesh); ≤3 windows at 30fps; DRM/banking black; some apps refuse virtual display/resize.

## I. Passthrough / TrueView assessment
[Verified] Live passthrough = camera quad at ~20m/infinity + room-pano painting; no depth reprojection, no true stereo reconstruction; near-object parallax/hand alignment approximate. [Assumption] TrueView improvements in order: A54 intrinsics calibration → capture-time pose → depth-aware reprojection (ARCore Depth on A54 to prove) → stereo cameras (hardware, last). One offset camera cannot match two eyes — never promise otherwise.

## J. Hand tracking assessment
[Verified] MediaPipe 1-hand VIDEO mode, adaptive intervals, pinch hysteresis. [Assumption targets, not results] hand latency ≤150ms p95, 60Hz frame p95 16.7ms, 30min heat <43°C — all to measure on A54+Irusu. Two-hand + occlusion are later slices.

## K. Windows / input assessment
[Verified] ≤3 windows, grab/corner-resize/drag in Scene, dwell click, volume/gamepad mapping. [Assumption, from gated Claude doc] angle-based window bar: pill 25% window clamped 6–12°, larger hit area, hover/armed, 60ms pinch + seen-open guard, 1° drag threshold, gain 1.6, distance 0.6–12m log-filtered, face-user while dragging then world-lock, snap centre/eye-level/neighbour/wall, no inertia, 100ms release rewind, suspended-on-loss (freeze, no click, 600ms resume). All numbers proposals until device proof.

## L. Embedded bridge / wireless ADB feasibility [research only]
[Assumption] Android 11+ wireless debugging pairing (pairing code/QR) + embedded ADB client could replace separate Shizuku app for shell-identity service; re-pair after reboot likely remains; One UI behaviour, pairing UX, security review (restricted ops only, never unrestricted shell, never main-display injection) unproven. Recommendation: **ship Shizuku-first**, bridge as later timeboxed spike with go/no-go. INTERNET permission: core stays no-internet; add only at Connect slice, local-only + in-app disclosure (Ajmal decision, recommended yes).

## M. HAL / hardware design [research only]
Thin adapters over Room/CameraFeed/HeadTracker/ShellClient + capability matrix in Phase 1; no empty module scaffolding. Priority after base: cooling/power → BLE controllers → stereo cameras (sync/latency/USB/calibration/weight; verify before buying) → depth → eye tracking (eye-safe IR only) → external compute. Nothing bought.

## N. Connect / desktop streaming [Assumption]
720p60 default spike first (heat/latency go/no-go before full Connect), MediaCodec direct-to-surface, PIN pairing, local-only. Text clarity limited by A54 panel split across eyes — measure, don't promise.

## O. AI / voice [Assumption]
Offline English voice first; virtual keyboard must not block Indian-language path later. No AI in Phase 1.

## P. Privacy / security
[Verified] Core has no INTERNET permission, backup off, camera local. Keep: explicit permissions, no hidden recording, restricted privileged ops, demo recording visible/opt-in.

## Q. Performance / thermal plan
[Assumption targets] §J. Phase 1: FPS/frame-time/thermal overlay + session log; adaptive quality (render scale/refresh/camera rate) before binary thermal cutoffs; only run engines needed per mode.

## R. Testing gaps
[Verified] 10 unit tests only; no instrumentation. Phase 1 adds tests for safe-cancel, calibration math, gesture/thermal; device checklist per slice.

## S. Fork / repo decision [Unverified — Ajmal]
Owner unconfirmed: personal `ajmaluk` vs `ajmal-uk`; Ajmal creates fork himself (Muse GitHub cannot). No fork/push done. Codex may be used in small verified slices; AGENTS.md rules ready.

## T. Docs created
START-HERE, PHASE0-AUDIT (superseded by this report), PIX_MASTER_SPECIFICATION, ARCHITECTURE, ROADMAP, FEATURE_MATRIX, HARDWARE_COMPATIBILITY, KNOWN_LIMITATIONS, PHASE1-PLAN, AGENTS (Codex rules), CODEX-HANDOFF, FEATURE-DETAIL-REVIEW, DEVICE-TEST-31DEC, this PHASE0-REPORT. All in `~/workspace/pix-xr/`, none inside upstream.

## U. Claude feature-detail doc — gate result
Accepted as design input (FEATURE-DETAIL-REVIEW.md). [Verified in source] safe-cancel bug, capture-time pose gap, Poco constants, 1-hand, 3-window/30fps/60Hz/1.4× limits. [Unverified/Assumption] all numeric budgets, lens px/deg, latency, depth-seated, ultrawide+ARCore, Shizuku auto-start, Connect 720p60 detail. English-first voice accepted; Malayalam path kept open.

## V. Decisions for Ajmal (recommendation = default)
1. INTERNET permission later for local-only Connect: **yes**. 2. Ship Shizuku-first vs wait bridge: **Shizuku-first**. 3. Pointer hand vs gaze+pinch: test both. 4. Secondary controls in "…" menu: yes. 5. Controller optional: yes. 6. Voice English-only at launch: yes. 7. Fork owner + MVP definition + hours/budget: still open.

## W. Slice order 0–20 [Assumption plan, gated]
0 camera-in-box gate (1 Jan) → 1 safe-cancel → 2 A54 camera model → 3 capture-time pose → 4 InputArbiter → 5 window bar → 6 GrabController drag → 7 distance/snap/rewind → 8 setup/calibration → 9 passthrough states → 10 hand overlay → 11 launcher/layout → 12 hide/pin/BT input → 13 virtual keyboard → 14 cinema → 15 anchors/guardian/occlusion → 16 gaming focus → 17 Connect spike → 18 capture → 19–20 offline voice / polish. One slice, build+test+device check, report, next.

## X. Blockers / risks
Irusu camera visibility (1 Jan gate; if blocked: return vs modify decision before cutting); thermal headroom on A54; hidden APIs; GPL/ARCore terms before public release; VM build env quirks documented §F (Mac/Codex build should be normal).

## Y. Phase 1 recommendation + gate
Approve Phase 1 slices 0–4 first (in-headset baseline, safe-cancel, A54 calibration, capture-time pose, InputArbiter) with measured FPS/heat/battery log. **Stop here: no Phase 1 code until Ajmal approves this report.** Ajmal's next action: 1 Jan headset fit + rear-camera photo/result, then approve Phase 1 + fork owner.
