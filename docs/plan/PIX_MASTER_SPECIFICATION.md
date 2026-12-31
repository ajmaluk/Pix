# Pix — Master Specification v1.0 (distilled, 31 Dec 2026)
Full text received in chat 31 Dec 2026; this is the locked distilled version. Corrections vs pasted text: fork owner UNCONFIRMED (personal GitHub ajmaluk; ajmal-uk appears for ToolPix — Ajmal confirms/creates fork himself, later); all timelines/budgets are estimates, not commitments; Phase 0 report gate before Phase 1.
Tagline: Your Phone. Your Headset. Your Reality.
## Objective
Standalone all-in-one Android XR platform: phone + ordinary VR box -> Vision Pro-style AR/MR/spatial computing. Not a VR video player. VR/AR/MR, virtual Android apps, hand/controller tracking, room scanning, workspace, desktop streaming, offline-first AI, optional external hardware.
## Primary hardware
Galaxy A54 5G (Exynos 1380, Mali-G68 MP5, 2340x1080 up to 120Hz, 5000mAh, USB-C, BT5.3, gyro/accel, rear cameras; detect RAM/Android/camera/sensors at runtime) + Irusu Play VR Ultra (headphones, touch button, BT remote, adjustable optics where supported; arriving 1 Jan 2027, untested). Dev: MacBook Air M4 / VM toolchain.
## Principles
Standalone, single app, no root, minimum external apps, offline-first core, max practical performance, accurate spatial positioning, low latency, adaptive quality, thermal management, modular + expandable hardware, guided setup, public distribution, privacy/security, GPL compliance, graceful fallback, NO fake features, real-device testing before claims. Priorities: stability > accuracy > safety > performance > efficiency > privacy > usability > compatibility > expandability > advanced features.
## Modules (target, build in phases — not all at once)
Core, Setup, Bridge (privileged ops), ADB (wireless pairing), TrueView (camera-to-eye), WideView, Optics, Motion, HandSense, SpatialSense, Guardian (experimental only), Windows, Launcher, Workspace, Input, Gaming, Cinema, World, Connect (Mac/Windows stream), AI (offline-first), Audio, Capture, Files, Store (future), Optimize, Calibration, Hardware HAL, Privacy, Developer diagnostics.
Only run engines needed for current mode (cinema/MR/gaming/productivity/AI on demand).
## Hard limits (never promise away)
Android pairing/permissions mandatory, re-pair after reboot may remain; ARCore = Google runtime, not bundleable; rear camera must see out; single offset camera != natural binocular vision; DRM/protected apps may be black; big virtual screen != more pixels; Guardian not certified safety; Quest games don't run natively; desktop streaming != PC VR; eye/360 obstacle needs hardware.
## Roadmap (estimate only)
P0 audit/baseline/docs -> P1 integration/stability/setup/bridge research -> P2 TrueView/optics -> P3 hands/input -> P4 spatial UI/windows -> P5 room/guardian -> P6 gaming/controllers -> P7 world/cinema -> P8 connect/AI -> P9 release -> P10 hardware expansion. Each phase: exit criteria + Ajmal approval.
## Hardware after base (Ajmal ready, nothing bought yet)
Cooling/power -> BLE controllers (ESP32-S3+IMU) -> stereo cameras -> depth -> tracking cams -> eye tracking (eye-safe IR) -> external compute. Same app, HAL-detected features. Verify USB/latency/power/weight before buying.
## Agent rules
See AGENTS.md. No fabrication, phase discipline, build+test evidence, GPL-3.0 (upstream android-vision) obligations.
