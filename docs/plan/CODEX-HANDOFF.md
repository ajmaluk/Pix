# Pix XR — Codex Handoff (Ajmal, 31 Dec 2026)

Ajmal wants Codex to develop Pix to save time. Fastest safe way: Codex works in small verified slices, d2k gates each report. One giant "build everything" prompt = slow rework, not less time.

## Setup (Ajmal, once)
1. Fork https://github.com/yessGlory17/android-vision yourself (confirm owner: personal ajmaluk vs ajmal-uk; repo name Pix). d2k cannot create/fork repos.
2. Clone fork on Mac to /Users/uk/Development/Pix, branch pix-development, add upstream remote.
3. Put PIX_MASTER_SPECIFICATION.md + AGENTS.md (from Phase 0 docs) in repo root.
4. Open that folder in Codex. Paste prompt below. One phase at a time; send Codex final report to d2k for verification before next phase.

## Full Codex prompt (Phase 0 finish + report only)
```
You are lead Android XR engineer for Pix, in /Users/uk/Development/Pix.
Read PIX_MASTER_SPECIFICATION.md and AGENTS.md fully first. Follow them.
Base: fork of yessGlory17/android-vision (GPL-3.0 — preserve licence/notices, derivative must stay GPL-3.0 with source).
Target: Samsung Galaxy A54 5G + Irusu Play VR Ultra. Future hardware (stereo cameras, controllers, depth, eye tracking, external compute) is design-for only, not now.

PHASE 0 ONLY. Do not implement new features. Do not rename package, update dependencies, or restructure modules yet.
1. Inspect entire repo; map architecture, rendering, camera, ARCore/head, MediaPipe hand, virtual displays/Shizuku, thermal, lifecycle, tests — with file references.
2. Verify licence obligations and every external dependency/runtime (ARCore, Shizuku) and what can/cannot be embedded (wireless ADB bridge feasibility, Android security limits).
3. Build unchanged: ./gradlew :app:assembleDebug and ./gradlew test. Report exact commands, results, APK size, test counts. Fix only toolchain/environment issues; if source must change to build, stop and report first.
4. Create/update docs: AGENTS.md, ARCHITECTURE.md, ROADMAP.md, FEATURE_MATRIX.md, HARDWARE_COMPATIBILITY.md, KNOWN_LIMITATIONS.md, PHASE1-PLAN.md.
5. Identify bugs, perf bottlenecks, camera-to-eye limits, hand/virtual-display limits, security/privacy concerns.
6. Design (paper only) modular HAL for future hardware + adaptive performance/thermal profiles for A54.
Rules: no fabricated build/device/perf results; label verified vs assumption vs unverified; no fake UI/features; preserve working functionality; smallest correct change; commit only if I approve.
Final report sections: repo overview, licence, architecture, existing features, dependencies, build result, test result, limitations, bottlenecks, bridge/ADB feasibility, A54 compatibility, HAL design, Phase 1 plan, blockers, my next actions. Then STOP and wait for my approval.
```

## After Phase 0 (speed rules)
- Phase 1 slices, each: build + test + report + d2k verify + Ajmal eye/device check. Never bundle phases.
- First real win order: stability/thermal/FPS overlay → setup wizard/capability check → calibration/optics → hand/input → windows/launcher → Connect/AI last.
- Physical gate: Irusu arrives 1 Jan; A54 fit + rear-camera-open check before any passthrough claims.
