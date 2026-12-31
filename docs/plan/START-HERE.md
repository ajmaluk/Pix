# Pix XR — Start Here (31 Dec 2026)

## Plain answer
Yes: software-only is possible for v1.
- Phone (Galaxy A54 5G) = standalone XR computer: ARCore tracking, camera passthrough, hand tracking, Android app windows, rendering.
- Mac/Windows = optional: stream one desktop screen into VR over local Wi-Fi (Sunshine host + Moonlight client tech), like a Vision Pro virtual display, but lower clarity.
- RAM helps multitasking. It does NOT increase sharpness: A54 screen is split between two eyes through Irusu lenses, so small coding text will be the hard limit. GPU + heat decide smoothness.

## Verified gates before building features
1. Irusu Play VR Ultra arriving 1 Jan 2027: A54 fit, rear camera NOT blocked, focus/IPD, USB-C audio, controller pairing.
   - If rear camera is blocked: passthrough + hand tracking cannot work without opening/cutting front. Decide return vs modify first; do not cut before that decision.
2. Galaxy A54 5G is on Google's ARCore supported list (Depth API). Still prove on-device.
3. Upstream base: yessGlory17/android-vision (GPL-3.0). Uses ARCore 6DoF + MediaPipe hand tracking + Shizuku virtual displays. Android 13+, ARCore phone, VR headset. Shizuku must restart after reboot. Heat shutdown noted upstream (camera ~43C, VR ~47C).
   - GPL-3.0: if Pix XR is distributed based on it, source obligations apply. Keep licence/credit; decide open-source vs clean-room before public/commercial release.

## Build order (one gate at a time)
Phase 0 — Prove base (first): build upstream unchanged, install on A54, Shizuku via wireless debugging, test passthrough, hand pinch, one Android app window, 15-min heat/FPS/battery.
Phase 1 — Comfort: eye alignment/IPD for Irusu, recentre, FPS/thermal overlay, crash/heat guard.
Phase 2 — Pix UI: launcher, 1 big window resize/move, cinema mode. No AI yet.
Phase 3 — PC streaming v1: Sunshine on Mac (experimental host) + Moonlight tech on Android, ONE 1080p60 screen on 5GHz Wi-Fi, keyboard/mouse first, hand-as-mouse later. Ultrawide/multiple monitors only after v1 latency + text test passes.
Phase 4 — Optional AI voice: offline commands first (connect, bigger, cinema), online AI later.

## Do NOT start with
Room scanning polish, multiple monitors, ultrawide, AI assistant, games, public release. Each waits for Phase 0 proof.

## First action for Ajmal
Nothing to buy. When headset arrives 1 Jan: send photo of phone fitted + whether rear camera can see out. Then build/test Phase 0 together.

## Locked direction (Ajmal, 31 Dec 2026)
Pix = ONE app that turns phone + ordinary VR box into Vision Pro-style AR/MR. User should need only Pix for everyday use: no root, no computer, no manual multi-app setup. Efficient/optimized: only run engines needed for current mode (cinema / MR / gaming / productivity / AI on demand).
- Honest limits: first setup still needs Android permissions + wireless-debugging pairing (aim: embedded Pix Bridge so no separate Shizuku app; re-pair after reboot may remain), ARCore runtime from Google, rear camera must see out, single offset camera cannot perfectly match two eyes, protected apps may show black.
- Base first (Pix Core): prove android-vision on A54 + Irusu, optimize heat/FPS, calibration, launcher, windows, cinema. Then Connect (Mac/Windows stream) + offline-first AI.
- Extra hardware AFTER base works, designed modular from day 1 (Pix HAL): Ajmal is ready to add hardware to make it more realistic/better. Priority: 1) cooling/power (cheap, sustained FPS), 2) BLE motion controllers (ESP32-S3 + IMU, buttons, haptics), 3) stereo cameras (biggest realism win, hardest: sync/latency/USB/calibration/weight — verify before buying), 4) depth, 5) eye tracking (eye-safe IR only), 6) external compute last.
- Nothing to buy yet.

## Phase 0 status (31 Dec 2026, measured)
- Baseline build PASS: unchanged upstream assembleDebug (14m18s), APK 75MB sha256 36dd809c…6068; unit tests 10/10 PASS. Details PHASE0-REPORT.md §F.
- A54 flat-view device test PASS (launcher/passthrough+hand/Free Fire window); thermal camera-pause + Shizuku-off seen (DEVICE-TEST-31DEC.md).
- Verified bugs to fix first: tracking-loss clicks (safe-cancel), Poco F5 camera constants, no capture-time pose for hand rays.
- Gate: Irusu in-headset check 1 Jan 2027 + Ajmal approves PHASE0-REPORT before any Phase 1 code. Ship Shizuku-first; Connect INTERNET permission later, local-only (decision pending).
