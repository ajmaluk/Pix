# Pix XR — Antigravity Wave A (Foundation) — Ajmal approved 31 Dec 2026

You are the coding agent on Ajmal's Mac. Build Pix, the COMPLETE app (not MVP-only): Shizuku + android-vision + Vision Pro/Meta Quest-style features for phone + VR box. Waves are building order to full v1.0. This task = Wave A only, then STOP and report. d2k gates your report; Ajmal device-tests on Galaxy A54 + Irusu Play VR Ultra (arriving 1 Jan 2027).

## Setup (do first, verify each)
1. Clone https://github.com/ajmaluk/Pix.git to /Users/uk/Development/Pix (if exists, inspect git status first, never overwrite Ajmal edits). Add upstream remote https://github.com/yessGlory17/android-vision.git. Branch: pix-development.
2. Read plan docs in /Users/uk/Development/Pix-plan/ (FULL-APP-PLAN, PHASE0-REPORT, PHASE1-PLAN, DEVELOPMENT-PLAN, CHATGPT-REVIEW-GATE, FEATURE-DETAIL-REVIEW, DEVICE-TEST-31DEC, AGENTS). Copy AGENTS.md + plans into repo docs/ and commit.
3. Baseline: ./gradlew :app:assembleDebug and :app:testDebugUnitTest on Mac. Record exact results. Fix only toolchain/env issues, document them. Never weaken thermal guard, never fabricate results.

## Wave A implementation (in order, commit per slice)
0B Diagnostics: optional debug overlay + bounded session log export: frame interval/FPS/dropped, thermal status + battery temp/% , hand/camera status, window count. Measured vs unavailable labelled. No per-frame allocation/logging overhead.
1 Safe-cancel: tracking loss / low confidence / pause / window gone / service disconnect / thermal suspend while pinched must CANCEL, never click/touchUp. Cancel propagates to Android touch forwarding. Unit tests incl rapid pinch, repeated loss, window destruction, conflicting sources.
2 Thermal/performance controller: adaptive ladder with hysteresis (render scale -> passthrough res -> hand rate -> env effects -> window fps -> suspend secondary -> safe exit). Profile notes per workload. Android thermal API + temps distinguished. Hard guard kept.
3 DeviceProfile + calibration basics: replace Poco F5 CAM_TAN constants; Camera2/ARCore intrinsics where available + measured fallback; profile fields camera intrinsics, camera-to-head extrinsic, eye/IPD, display/lens, timestamps. Unit tests.
4 Capture-time head pose: timestamped pose ring buffer, hand ray projected with capture pose, consistent timestamp domains, reset/stale handling. Unit tests.
5 InputArbiter: hand vs gaze+pinch vs controller vs volume, exclusive ownership, cancel semantics from Slice 1. Unit tests.

## Rules
Kotlin/OpenGL ES3/ARCore/MediaPipe/CameraX as upstream. GPL-3.0 notices/credit kept. No INTERNET permission in Wave A. No unrestricted shell, input only to own virtual displays. Cached room imagery never labelled live. Seated default, physical exit preserved. Smallest correct change, strangler extraction, no blind rewrite, no empty scaffolding.
Each slice: build + tests green before next. Push pix-development branch after Wave A (Ajmal authorised). Do NOT merge to main, do NOT publish/release.

## Report format (final message + docs/WAVE-A-REPORT.md)
Done per slice / files changed / exact commands + results (APK size, test counts) / unproven + exact Ajmal device-test steps / blockers / one next action. Label verified/measured/assumption/unverified.
