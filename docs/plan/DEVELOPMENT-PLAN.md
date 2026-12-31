# Pix XR Development Plan — how we build the best software (31 Dec 2026)

## Core judgement
Best Pix != most features. Best = stable, cool, fast, trustworthy on A54+Irusu for 30+ minutes.
Feature count without thermal/frame budget = demo that dies in headset (already proven: camera pause on heat).
Order of value: 1) never crash/mis-click 2) comfort (latency, correct FOV/IPD) 3) heat/battery 4) window interaction feel 5) features.

## MVP v0.1 definition (success = all true, device-proven)
- Setup in <5 min guided; Shizuku state clear, recovery one tap.
- Passthrough + 2 app windows + launcher, pinch select, grab-bar drag/place, no accidental clicks on tracking loss (20/20 trials).
- 30 min session: no crash/mis-click, adaptive quality allowed, frame p95 <=16.7ms target measured, battery/heat logged.
- Works seated, controller optional, gaze fallback if hand lost.
Anything else (Connect, voice, occlusion, guardian, store) is post-MVP.

## Architecture strategy: strangler, not rewrite
Upstream Scene.kt is a 1,241-line god-class. Blind rewrite loses proven behaviour.
- Extract one seam per slice behind tests: InputArbiter -> GrabController -> WindowManager -> ThermalManager -> DeviceProfile.
- Thin HAL adapters (camera/head/hand/display) only where a second implementation is real (controller, stereo cam later). No empty modules.
- Single render thread owns GL; latest-frame queues; zero per-frame allocation in hot paths; pose ring buffer with timestamps.
- DeviceProfile from Camera2 intrinsics + measured lens/IPD; never hardcoded FOV.

## Budgets (targets, measured every slice)
Frame 60Hz p95 16.7ms; hand-to-photon <=150ms p95; thermal 30min <43C; app windows 30fps; APK/startup tracked.
Adaptive quality ladder before hard pause: render scale -> passthrough res -> hand rate -> env effects -> window fps. Degrade gracefully, never sudden black.
Mode engines: only what mode needs (cinema: no hand/ARCore planes; MR: full; gaming: focus).

## Quality system
- Every slice: unit tests (math/gesture/thermal/calibration) + assembleDebug + testDebugUnitTest green + Ajmal device video check.
- Golden device script (same 10 steps each release): setup, scan, open 2 windows, drag bar, pinch app, lose hand, recover, cinema, 15min heat log.
- Session log export (FPS, frame ms, temp, battery, tracking loss count) attached to every report. No log = no claim.
- Regression rule: a slice that breaks golden script is reverted/fixed before next slice. No stacking.
- Crash/ANR: local log, honest error UI, safe exit to flat mode.

## Codex workflow (speed with gates)
One slice prompt = goal, files allowed, acceptance tests, budgets, report format. Codex builds, d2k verifies diff+tests, Ajmal device-checks. Small slices (hours, not days). Decisions logged in DECISIONS.md; defaults pending Ajmal are not silently coded.
Branch per slice, merge only after device pass. Upstream remote kept; cherry-pick upstream fixes.

## Release path
Private alpha (Ajmal) -> closed testers (5-10 phones, capability matrix) -> public GPL release only after licence/ARCore-terms review, signing, privacy policy, store listing honesty (DRM black, camera limits).
Versioning: v0.1 MVP, v0.2 interaction polish, v0.3 Connect spike decision, v1.0 only when setup+thermal+comfort proven on >1 device.

## Risks ranked
1 Thermal (proven) 2 Irusu camera blocked (1 Jan gate) 3 Shizuku/hidden-API breakage on One UI update 4 Text clarity ceiling (screen split) 5 GPL/ARCore distribution 6 Scope creep eating MCA/placement time.
Mitigation each: adaptive ladder+cooling later; return/modify decision; bridge spike + capability fallback; large-text UI, virtual res matched to optics; legal review pre-public; fixed hours/week chosen by Ajmal.

## Immediate sequence
Slice 0 headset gate -> 1 safe-cancel -> 2 A54 calibration -> 3 capture pose -> 4 InputArbiter -> 5-7 window bar/grab -> 8 setup wizard -> thermal ladder woven through 1-8 -> MVP v0.1 golden test.
