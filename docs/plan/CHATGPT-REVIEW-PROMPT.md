You are a senior Android XR / spatial-computing engineer and product reviewer. Review the full Pix XR plan below. Do NOT just agree. Confirm what is correct, find holes, wrong assumptions, missing risks, and better order. Label claims Verified / Assumption / Unverified. End with: CONFIRM or CHANGE list, top 5 fixes, and revised slice order if needed. Be concrete and honest about phone hardware limits.

# Pix XR — Full Plan for Review (31 Dec 2026)

## Owner and goal
Ajmal, MCA student India, founder UTHAKKAN. Wants ONE efficient/optimized Android app "Pix" turning a phone + ordinary VR box into Vision Pro-style AR/MR. User needs only Pix: no root, no computer, no manual multi-app setup. Development with Codex in small verified slices to save time; d2k (assistant) gates reports; Ajmal device-tests each slice. Extra hardware allowed only after base works. MCA/Accenture placement time must be protected (hours/week not yet fixed).

## Hardware
- Samsung Galaxy A54 5G (Exynos 1380, 1080x2340 403ppi, ARCore + Depth API listed). Exact RAM variant/Android/One UI version unconfirmed.
- Irusu Play VR Ultra phone VR box ordered, arriving 1 Jan 2027: 40mm lenses, adjustable focus/IPD, USB-C audio/headphones, Bluetooth controller. UNVERIFIED: A54 fit, whether rear camera can see out of the box, stereo comfort, audio, controller pairing. If camera blocked, passthrough/hand tracking impossible; decision return vs modify before cutting.
- Future hardware priority proposed: cooling/power -> BLE motion controllers -> stereo cameras (hardest: sync/latency/USB/calibration/weight) -> depth -> eye tracking (eye-safe IR only) -> external compute. Nothing bought.

## Base software (Phase 0 complete, measured)
Fork base: yessGlory17/android-vision @3fb90ec, GPL-3.0, single :app module, dev.kurucan.vision v1.24, compileSdk 37/minSdk 33/targetSdk 35, Java17, AGP 9.3.1, arm64 release. ARCore 1.58, MediaPipe tasks-vision 1.5 (hand_landmarker), Shizuku 13.1.5, CameraX 1.6.2. No INTERNET permission (removed in manifest).
Upstream does: ARCore 6DoF + room planes, camera passthrough (room-painted equirect + live quad), MediaPipe 1-hand pinch, Shizuku shell-identity virtual displays (<=3 Android app windows @30fps, launch/input to own displays, hidden-API reflection), stereo lens-distortion rendering 60Hz 1.4x, launcher, wrist menu, cinema/environments, thermal guard (camera pause ~43C, VR exit ~47C), gaze option.
Measured: unchanged upstream builds (debug APK 75MB), unit tests 10/10. Ajmal ran it on A54 flat view (5 videos): launcher/settings, passthrough room scan + hand visible, Free Fire window on virtual display PASS; thermal "phone warm, camera paused" triggered; Shizuku-off in one clip was intentional, all working after. In-headset NOT yet tested.
Verified defects: (1) losing hand while pinched sends normal release -> can click/close things (safe-cancel bug). (2) Camera tangents hardcoded for Poco F5 (0.694x0.521), wrong for A54 in non-ARCore/passthrough paths. (3) Hand ray uses current head pose, not capture-time pose -> wobble. (4) Scene.kt 1,241-line god-class. (5) 1 hand, max 3 windows, no Depth/occlusion, binary thermal guard.

## Product principles
Best != most features. Best = stable, cool, fast, trustworthy 30+ min in headset. Value order: never crash/mis-click > comfort (latency, FOV/IPD) > heat/battery > window feel > features. Only run engines current mode needs. Honest limits: first setup needs permissions + pairing + ARCore runtime + open rear camera; one offset camera != binocular vision; DRM apps may be black; big virtual screen != more pixels (screen split per eye, ~11.6 px/deg centre estimate, large text needed); Guardian experimental only. GPL-3.0: distributed derivative must ship source; ARCore terms vs GPL needs legal review before public release.

## MVP v0.1 definition (proposed success criteria, device-proven)
Setup <5 min guided, Shizuku state clear/recovery one tap; passthrough + 2 app windows + launcher; pinch select; Vision Pro-style grab pill under window (pinch bar, drag, release to place); tracking loss never clicks 20/20 trials; 30-min session no thermal camera-pause, frame p95 <=16.7ms target, heat/battery logged; seated use, controller optional, gaze fallback. Post-MVP: Pix Connect PC streaming, voice, occlusion, guardian, store, AI.

## Architecture strategy
Strangler refactor, no blind rewrite: extract one seam per slice behind tests (InputArbiter -> GrabController -> WindowManager -> ThermalManager -> DeviceProfile). Thin HAL adapters only where second implementation is real. Single GL render thread, latest-frame bounded queues, no per-frame allocation in hot paths, timestamped pose ring buffer (500ms). DeviceProfile from Camera2 intrinsics + measured lens/IPD, never hardcoded FOV. Angles-at-eye for UI sizing.
Window bar design (from Claude feature detail, gated): pill width 25% of window clamped 6-12 degrees, 0.65deg thick, larger hit area, close/hide/bar/pin/more-menu, hover/armed/dragging/pinned states, 60ms pinch + seen-open guard, 1deg drag threshold, gain 1.6, distance 0.6-12m, face-user while dragging then world-locked, snap centre/eye-level/neighbour, no inertia, release pose rewind 100ms, tracking-loss freeze + 600ms resume, cancel restores original pose. All numbers targets until device proof.
Budgets (targets to measure): 60Hz p95 16.7ms, hand latency <=150ms p95, 30min <43C. Adaptive thermal ladder before hard pause: render scale -> passthrough res -> hand rate -> env effects -> window fps.

## Slice order proposed (one slice -> build+test+device check -> report -> next)
0 Camera-in-box gate + in-headset baseline (15-min FPS/heat/battery log)
1 Safe-cancel fix + unit tests
2 A54 camera model / DeviceProfile
3 Capture-time head pose for hand rays
4 InputArbiter (hand vs gaze+pinch vs controller vs volume; test default pointer)
5 Window bar layout 6 GrabController drag 7 Distance/snap/rewind
8 Setup/calibration wizard + capability detection
9 Passthrough states 10 Hand overlay 11 Launcher/layout 12 Hide/pin/BT input
13 Virtual keyboard (keep Indian-language path open) 14 Cinema
15 Anchors/guardian(experimental)/hand occlusion 16 Gaming focus
17 Pix Connect spike: Sunshine/Moonlight local Wi-Fi 720p60 first, MediaCodec to surface, PIN pairing, INTERNET permission only here local-only + disclosure, heat go/no-go
18 Capture 19-20 Offline English voice (Malayalam later) / polish
Cross-cutting: debug FPS/thermal overlay, session log export, golden 10-step device script every release, regression = fix/revert before next slice, crash safe-exit to flat mode.
Defaults pending owner decision: INTERNET for local Connect later yes; ship Shizuku-first, embedded wireless-ADB bridge later spike; secondary controls in more-menu; controller optional; voice English first; fork owner ajmaluk vs ajmal-uk undecided; MVP/hours/budget open.

## Release path
Private alpha -> closed testers 5-10 phones capability matrix -> public GPL release after legal review/signing/privacy/store honesty. v0.1 MVP, v0.2 interaction polish, v0.3 Connect decision, v1.0 only when setup+thermal+comfort proven on >1 device.
Risks ranked: thermal (proven), Irusu camera blocked, Shizuku/hidden-API breakage on One UI update, text clarity ceiling, GPL/ARCore distribution, scope creep vs MCA/placement.

## Questions for you
1. Is MVP definition right-sized for A54 Exynos 1380 sustained thermal? Are budgets realistic?
2. Is slice order correct? What moves earlier/later and why?
3. Window bar/grab design flaws? Better interaction for 1-hand pinch + gaze?
4. Thermal ladder sufficient, or need render/FPS cuts from day one?
5. Shizuku-first vs embedded ADB bridge: right call? Security/Play-policy risks?
6. Architecture: strangler seams correct? What would you extract first?
7. Missing: accessibility, motion sickness, IPD/lens calibration method, battery, testing on other phones, upstream sync, monetisation under GPL?
8. Give CONFIRM or CHANGE verdict with top 5 concrete fixes.
