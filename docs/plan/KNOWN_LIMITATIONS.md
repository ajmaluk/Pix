# Known Limitations / Risks (Phase 0)
## Verified in source
- CAM_TAN_X/Y hardcoded Poco F5 (Environment.kt:321) — wrong passthrough scale/FOV on A54 in non-ARCore + glass-blur paths.
- Live passthrough is a quad at 20m/infinity (Shaders LIVE_V) + room pano painting: no depth, no true stereo reprojection, near-object parallax/hand alignment approximate. Fingertip markers at 20m in real-world mode.
- 1 hand only (setNumHands(1)), fingertip dots, no hand mesh/occlusion; pinch thresholds fixed.
- Max 3 windows, 30fps app displays, protected/DRM/banking apps black, some apps refuse virtual display/resize.
- Shizuku separate app, restart after reboot; hidden-API reflection (input/IME/tasks/display) may break on One UI/Android updates; shell-process launch via am.
- Thermal strategy is binary (camera off 43C, exit 47C), no adaptive resolution/refresh (fixed 60Hz, 1.4x render) — A54 Exynos/Mali sustained perf unknown.
- CameraFeed Bitmap copy/rotate per frame + uploadCamera texSubImage+mipmap each frame (non-ARCore) = CPU/GPU copies; ARCore path better (external texture + PBO).
- Scene.kt 1,241 LOC god-class; VrActivity 737 LOC; no DI/modules; prefs unversioned; release minify off, debug-key fallback signing.
- GL context loss = exit app (onSurfaceCreated scene!=null); EGL no depth; pano targets 4096x2048 x2 = large GPU memory.
- Tests: 10 unit tests (lens/head/pinch/geometry/panel/thermal/grid), no instrumentation/device tests in repo.
- GPL-3.0: distributed derivatives must be GPL-3.0 with source; Inter font OFL; MediaPipe/ARCore/Shizuku licences to re-verify before release.
## Unverified (need A54+Irusu)
Fit/camera window, ARCore tracking quality/stalls, hand accuracy, window launch on One UI, Irusu remote mapping, FPS/heat/battery, text readability, audio.
