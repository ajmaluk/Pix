# Prompt for Claude — Pix XR Feature Detail Expansion

Copy everything inside the code block to Claude. Attach PIX_MASTER_SPECIFICATION.md + PHASE0-REPORT.md if available.

```
You are a senior XR interaction designer + Android XR engineer helping design Pix, a standalone Android spatial-computing app that turns a phone (Samsung Galaxy A54 5G) + ordinary VR box (Irusu Play VR Ultra) into a Vision Pro-inspired mixed-reality headset. One app only for the user; no root/computer; offline-first; GPL-3.0 base forked from yessGlory17/android-vision.

Read the attached Pix Master Specification and Phase 0 report first. Do not repeat the whole spec back. Your job: expand FEATURE DETAIL so a coding agent (Codex) can implement each feature correctly, efficiently, and testably — more and more better, but realistic on A54 hardware.

Hard constraints (never design past these):
- Single offset rear camera passthrough (must see out of headset), ARCore 6DoF + Depth, MediaPipe hand landmarks, OpenGL ES 3, virtual displays via privileged service (Shizuku today, embedded wireless-ADB bridge as goal), Android 13+.
- No eye tracking, no true stereo passthrough, no Quest/SteamVR apps, protected/DRM apps may be black, big virtual screen != more pixels, heat limits (camera pause ~43C, exit ~47C), seated/stationary use, Guardian is experimental not safety.
- Existing upstream gestures: pinch=click, pinch+move=drag/scroll, grab bottom-right corner=resize, grab bottom bar + push/pull=distance 0.6-12m, palm-to-face=wrist menu, optional gaze dwell, volume keys + Bluetooth controller fallback. Up to 3 windows.

PRIORITY FEATURE TO DETAIL FIRST — Vision Pro-style window bar:
Under each floating window there is a horizontal grab bar/line. User looks/pinches (or presses) the bar and drags to move the window in space, like Vision Pro. Design this completely:
- Bar appearance: size relative to window, thickness, rounded pill, colour/opacity, icon affordances (close/minimise/pin?), when it appears/fades, hover/highlight state when hand/gaze targets it.
- Grab interaction: pinch start threshold + hysteresis, drag in plane vs free 3D, push/pull for distance, rotation behaviour (window faces user? stays world-locked?), snapping (centre, grid, other windows, wall/floor), inertia/smoothing, release behaviour, two-hand move/scale/rotate.
- Conflict resolution: bar drag vs content scroll vs corner resize vs distance push — exact hit areas and gesture state machine (idle/hover/grabbed/dragging/released/cancelled, tracking loss mid-drag).
- Feedback: visual (scale, shadow, highlight), audio, controller haptics where available; accessibility fallback (head-gaze + pinch, controller, volume keys).
- Performance: hit-testing cost, smoothing filter choice, frame budget; acceptance tests on A54 (drag latency, jitter, accidental grabs per minute, one-hand success rate).

THEN detail every other feature the same way, in priority order:
1. Setup wizard + capability detection + calibration (IPD/lens/camera FOV per device — note upstream hardcoded Poco F5 camera values, must fix for A54)
2. Passthrough/TrueView (camera-to-eye correction, fallback, confidence)
3. HandSense transparent articulated hands + full gesture set
4. Launcher/control centre/workspace layouts
5. Windows management (open/close/minimise/pin/curve/ultrawide, virtual keyboard, BT keyboard/mouse)
6. Cinema + environments/World
7. SpatialSense room scan/anchors/occlusion + Guardian warnings
8. Gaming (Android screen, native demos, controller mapping)
9. Pix Connect desktop streaming (one 1080p60 screen first, Sunshine/Moonlight, input/audio, pairing security)
10. Pix AI offline voice commands (on-demand only)
11. Capture/files/audio/privacy
12. Future hardware HAL (cooling, BLE controllers, stereo cameras, depth, eye, external compute) — interfaces only

For EACH feature output:
- User story (what user does, in plain words)
- Exact interaction/state machine + visual design spec (sizes in degrees/metres where relevant)
- Technical approach on A54 (APIs, threads, budget: FPS/ms/RAM/thermal)
- Edge cases + failure/fallback behaviour
- MVP version vs later version (what to cut first)
- Acceptance tests (measurable, device-testable)
- Risks/unknowns needing physical-device proof

Rules: no fabricated capabilities or measurements; label assumption vs verified; original design (inspired by Vision Pro/Quest interaction principles, no copied assets/branding); prioritise stability, accuracy, smoothness, efficiency over feature count; end with a prioritised implementation order for Codex in small slices, each slice buildable+testable alone, and a list of decisions only the product owner (Ajmal) can make.
```

## How to use Claude's reply
Send it back to d2k. d2k gates it against Phase 0 findings + A54/Irusu physical test, cuts unrealistic parts, then turns approved slices into Codex prompts one at a time.
