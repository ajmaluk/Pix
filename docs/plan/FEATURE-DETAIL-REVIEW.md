# Pix XR Feature Detail — d2k Gate Review (31 Dec 2026)

Source: Claude feature-detail document pasted by Ajmal in chat (written without master spec/Phase 0 report; labels Code/Doc/Est/Proof, nothing device-run). Verdict: ACCEPT as design input, with corrections below. It is strong: foundations first, measurable tests, honest labels.

## Accepted (lock into plan)
- Slice order 0-20: camera-in-box gate -> safe cancel (tracking loss must NEVER click) -> A54 camera model (replace Poco F5 constants) -> capture-time head pose for hand rays -> InputArbiter -> window bar layout (angle-based, close/hide/bar/pin/more) -> GrabController drag -> distance/snap/release-rewind -> setup/calibration -> passthrough states -> hand overlay -> launcher/layout -> hide/pin/BT input -> virtual keyboard -> cinema -> anchors/guardian/hand occlusion -> gaming focus -> Connect spike (720p60 heat go/no-go before full Connect) -> capture -> offline voice.
- Window bar spec: pill 25% window clamped 6-12deg, hit area larger, hover/armed states, 60ms pinch + seen-open guard, 1deg drag threshold, gain 1.6, distance 0.6-12m log-filtered, yaw/pitch face-user while dragging then world-locked, snap centre/eye-level/neighbour/wall, no inertia, release pose rewind 100ms, suspended state on tracking loss (freeze, no click, resume 600ms), cancel restores original pose.
- Budgets as targets (not results): 60Hz p95 16.7ms, hand latency <=150ms p95, heat 30min <43C, acceptance tables per feature.
- Connect: 720p60 default (screen detail estimate), MediaCodec direct to surface, PIN pairing, local-only, INTERNET permission only at that slice with in-app disclosure.
- Ship with Shizuku first; embedded bridge later. Controller optional. English voice first.

## Corrections / watch
- All numbers are proposals/estimates until A54+Irusu proof (lens magnification, px/deg, latency, depth seated, ultrawide+ARCore, Shizuku auto-start claim).
- Malayalam voice/text input: English-first accepted for MVP, but virtual keyboard must not block Indian-language path later (spec already flags separate text path).
- ARCore terms vs GPL-3.0 distribution: qualified review before public release (not now).
- Do not start slices until Phase 0 report approved by Ajmal; slice 0 physical gate tomorrow.

## Ajmal decisions (recommendation = default until he changes)
1. INTERNET permission for Connect later, local-only: YES recommended.
2. Ship Shizuku first vs wait embedded bridge: Shizuku first.
3. Default pointer hand vs head-gaze+pinch: test both slice 6.
4. Secondary controls into ... menu: YES.
5. Controller optional: YES.
6. Voice English only at launch: YES.
7. Fork owner + MVP definition + hours/budget: still open from KNOWLEDGE-GAPS.md.
