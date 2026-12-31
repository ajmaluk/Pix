# Pix Full App Plan — Ajmal direction 31 Dec 2026
Ajmal: not MVP-only. Full working app for his VR box: Shizuku + android-vision + new Vision Pro / Meta Quest-style features combined. Coding agents make development fast.
Interpretation locked: FULL scope is the product goal. Slices are building order, not scope cut. v0.1 is first checkpoint inside full build, not final app.

## Full feature set (Pix v1.0 target)
Core XR: passthrough MR, environments/cinema, 6DoF room, anchors, guardian (experimental), hand tracking + pinch + gaze, controller, window grab bar/drag/resize/pin/snap, multi-window (up to 3, thermal-adaptive), launcher/workspace/layouts, virtual keyboard (EN + Indian languages path), notifications/clock/widgets, capture/screenshot/record, files/gallery viewer, browser window, gaming focus mode, accessibility (seated, reduced motion, text size, handedness, physical exit).
Setup: guided wizard, DeviceProfile calibration (camera/lens/IPD), Shizuku status/recovery, capability detection, embedded bridge later.
Connect: Mac/Windows virtual display Sunshine/Moonlight 720p60 -> 1080p, keyboard/mouse forwarding, local-only enforced.
AI/voice: offline voice commands EN first, Malayalam later; on-demand AI only (never heavy LLM during XR).
Performance: diagnostics overlay, session logs, adaptive thermal ladder, mode engines (only needed engines run).
Hardware HAL: cooling/power, BLE controllers, stereo/depth/eye/external compute after feasibility gates.

## How agents make it fast — honestly
Agents write code in moments; bottleneck is integration + device proof (heat, optics, latency, One UI quirks). Parallel agents only on isolated modules with frozen interfaces; one integration branch; d2k gates diff/tests; Ajmal device-tests. Parallel feature pile-up without gates = broken full app.
Waves (each wave = working APK Ajmal tests):
Wave A Foundation: headset gate, diagnostics, safe-cancel, thermal, calibration, pose, InputArbiter.
Wave B Interaction: window bar/grab, multi-window, launcher/workspace, keyboard, controller/BT, accessibility.
Wave C Immersion: passthrough states, hand overlay, cinema, gaming, anchors/guardian/occlusion, capture, widgets.
Wave D Connect+AI: PC streaming, voice, files/browser polish, setup wizard final, embedded bridge feasibility.
Wave E Release: regression golden script, closed testers, GPL/legal, signing, v1.0.
Every wave ships usable app; features accumulate to full Pix. No wave skipped, no feature claimed without device video/log.
