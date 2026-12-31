# Phase 1 Plan (starts ONLY after Ajmal approves PHASE0-REPORT.md)

Evidence base: baseline build+tests PASS (PHASE0-REPORT §F); A54 flat-view device PASS with thermal/Shizuku issues (§G, DEVICE-TEST-31DEC.md); Claude feature-detail gated (FEATURE-DETAIL-REVIEW.md).

## Slice order (one slice → build+test+device check → report → next)
0. **Camera-in-box gate (1 Jan, Irusu arrival)**: A54 fit, rear camera sees out, focus/IPD, USB-C audio, controller pairing, touch button. If camera blocked: return-vs-modify decision before cutting. Then in-headset baseline: passthrough, pinch, 1–3 windows, cinema, 15-min FPS/heat/battery log.
1. **Safe-cancel fix**: tracking loss while pinched must NEVER click (verified bug: PinchDetector loss → Scene.release() → onClick/touchUp). Suspend/freeze, cancel restores pose, resume guard. Unit tests.
2. **A54 camera model**: replace Poco F5 CAM_TAN constants with Camera2-intrinsics/measured A54 profile + device-profile structure. Unit tests.
3. **Capture-time head pose** for hand rays (timestamped pose ring buffer; project with capture pose, not current).
4. **InputArbiter**: hand vs gaze+pinch vs controller vs volume, one owner at a time; test pointer-hand vs gaze default.
5. Window bar (angle-based pill 6–12°, close/hide/bar/pin/more, hover/armed, guards) → 6. GrabController drag → 7. distance/snap/release-rewind → 8. setup/calibration wizard + capability detection → 9. passthrough states → 10. hand overlay → 11. launcher/layout → 12. hide/pin/BT input → 13. virtual keyboard (keep Indian-language path open) → 14. cinema → 15. anchors/guardian(experimental)/occlusion → 16. gaming focus → 17. Connect spike 720p60 heat go/no-go (INTERNET permission only here, local-only, disclosure; Ajmal decision) → 18. capture → 19–20. offline English voice / polish.

## Cross-cutting Phase 1 work
- Instrumentation: FPS/frame-time/thermal overlay (debug), structured session log export. Targets to measure (not results): 60Hz p95 16.7ms, hand latency ≤150ms p95, 30min <43°C.
- Thermal: adaptive quality before binary camera-pause/VR-exit; never weaken ThermalGuard silently.
- Shizuku-first shipping; embedded wireless-ADB bridge = later timeboxed spike (pairing UX, One UI, security review; restricted ops only). Shizuku persistence/recovery UX in setup wizard.
- HAL: thin adapters over Room/CameraFeed/HeadTracker/ShellClient + capability matrix; no empty scaffolding.
- Fork: Ajmal confirms owner (ajmaluk vs ajmal-uk) and creates fork; GPL notices kept. Codex in small verified slices per AGENTS.md.
Exit: in-headset baseline measured, safe-cancel + calibration fixed with tests, setup reliable, no regressions (assembleDebug + testDebugUnitTest green).

## Revised order after ChatGPT review gate (31 Dec 2026, accepted)
0A headset physical gate -> 0B diagnostics/session log -> 0C in-headset baseline -> 1 safe-cancel -> 2 thermal/performance controller -> 3 DeviceProfile/optical calibration -> 4 capture-time pose -> 5 InputArbiter -> 6 basic window bar (close/grab/more, thicker, gain 1.0) -> 7 basic GrabController -> 8 window lifecycle/recovery -> 9 setup/calibration wizard -> 10 passthrough confidence states (cached != live) -> 11 accessibility/physical exit -> 12 one-window 30-min acceptance (adaptive quality) -> 13 regression/private v0.1 -> 14 two windows -> 15 hands overlay -> 16 snap/resize/pin -> 17 launcher polish -> 18 keyboard/BT -> 19 cinema/gaming -> 20 Connect spike -> 21 depth/anchors/occlusion -> 22 guardian experimental -> 23 voice/AI -> 24 embedded ADB feasibility -> 25 external hardware prototypes.
MVP: one app mandatory, two stretch. See CHATGPT-REVIEW-GATE.md.
