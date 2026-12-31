# ChatGPT Review Gate — 31 Dec 2026
Verdict received: CHANGE execution, CONFIRM direction. d2k assessment: accept most; it improves plan.

ACCEPTED into plan:
- MVP smaller: ONE virtual app mandatory, 2 windows stretch; 30-min = usable with adaptive quality, not max quality.
- Thermal/performance controller moves to Slice 2 (after safe-cancel), diagnostics/logging Slice 0B before features; profile each workload; hysteresis; distinguish battery/SoC/surface temp; Android thermal API; never weaken hard guard.
- Window bar simpler first: close/grab/more, thicker visible bar, drag gain start 1.0, narrower distance, preserve orientation, no snap/rewind/resume until basic drag reliable; tracking loss = cancel first.
- DeviceProfile full: intrinsics + camera-to-head extrinsic + eye/IPD + display/lens distortion + timestamps; ARCore intrinsics where available, measured fallback; calibration wizard stages (alignment/focus/grid/comfort/camera/near-object).
- Stale room-panorama warning: cached imagery never presented as live passthrough; passthrough confidence states.
- Accessibility/comfort: seated default, reduced motion, text size, handedness, contrast, dwell alternative, physical exit always available.
- Lifecycle tests: call, permission revoke, lock, service death, low memory, USB/BT disconnect.
- Connect: INTERNET permission is app-wide; local-only must be enforced in code/network config, not claimed.
- Stereo cameras: A54 USB 2.0 bottleneck (~480Mbps vs ~3Gbps raw dual 1080p30); feasibility prototype before buying. Hardware order evidence-driven, charging may add heat.
- Revised slices 0A-25 adopted in PHASE1-PLAN.md.

NUANCE / NOT IMPOSED:
- 6 hrs/week is ChatGPT suggestion only; Ajmal chooses his hours.
- PPD numbers remain estimates until lens calibration.
- Slice count larger but each smaller; merge only after device pass (unchanged).
Next: Slice 0A headset gate 1 Jan; Slice 0B diagnostics prompt ready in review. No code until Ajmal approves Phase 1 + fork owner.
