> Superseded by PHASE0-REPORT.md (31 Dec 2026) — build/tests/device evidence now measured there.

# Pix XR Phase 0 Audit (read-only, 31 Dec 2026)

Upstream: yessGlory17/android-vision, GPL-3.0, cloned to workspace/pix-xr/android-vision.
NOT built/run yet — waiting Ajmal explicit execution approval.

## Verified from files
- Single module :app, namespace/applicationId dev.kurucan.vision, version 1.24 (25)
- compileSdk 37, minSdk 33 (Android 13), targetSdk 35, Java 17, AGP 9.3.1
- ABI: arm64-v8a release (+x86_64 debug emulator)
- Deps: AndroidX Activity 1.13.1, CameraX 1.6.2, MediaPipe tasks-vision 1.5.0, ARCore 1.58.0, Shizuku api/provider 13.1.5, JUnit tests
- Release minify OFF (optimization opportunity later, test carefully); debug-key fallback signing for local install only
- README: up to 3 app windows, pinch/drag/resize/distance, palm wrist menu, gaze optional, cinema, environment blend; no internet permission; protected apps black; heat camera off ~43C, VR close ~47C; Shizuku restart after reboot

## Ajmal environment notes
- GitHub personal: ajmaluk (ajmal-uk appears for ToolPix repo/org — confirm fork owner before creating anything; Muse GitHub integration cannot create repos, Ajmal creates/forks himself)
- Mac Android Studio was deleted/reinstall blocked 7 Dec (disk full), SDK 35-37 kept — Studio status must be verified before Mac build route. VM build route avoids that if Ajmal approves execution here.
- Irusu Ultra arriving 1 Jan 2027; A54 ARCore-supported.

## Phase 0 gates
1. Ajmal approves build/run of cloned code.
2. Build unchanged (assembleDebug), record exact result/APK size.
3. Install on A54 (Ajmal connects/approves on phone), Shizuku start, test passthrough/hand/1 window/heat 15 min — needs headset for full test.
4. Only then fork/rename to Pix, optimization, embedded bridge research.
