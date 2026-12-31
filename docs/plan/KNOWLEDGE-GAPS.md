# Pix XR — Plan Review & Knowledge Gaps (31 Dec 2026)

Verdict: plan direction is good and unusually honest about limits. It is a vision + roadmap, NOT yet a buildable MVP spec. Missing knowledge is mostly physical-device facts no document can invent.

## Critical unknowns (gate everything)
1. Irusu Ultra physical: does A54 fit with case? Rear camera sees out or blocked? Lens FOV/IPD range/focus, phone centre alignment, USB-C audio + controller pairing, weight/heat venting. Test 1 Jan arrival. If camera blocked: return vs modify decision before cutting.
2. A54 exact unit: RAM variant, Android/One UI version, ARCore/Depth runtime version, camera IDs (main/ultrawide access via Camera2 + ARCore restrictions), sustained FPS/thermal in enclosed headset, battery drain/hour.
3. Privilege path on Samsung: Shizuku wireless-debugging start reliability, reboot re-pair, OEM restrictions; embedded Pix Bridge feasibility (self-ADB pairing, Play policy, security) — research + prototype, not assumed.
4. Latency/comfort budget: camera-to-display + motion-to-photon measurement method, acceptable thresholds, seated-only safety rule, session length before heat/eye strain.
5. MVP definition: smallest Pix v0.1 Ajmal would call success (e.g. passthrough + pinch + 1-2 windows + cinema, stable 15 min) vs full spec. Without this, Codex scope explodes.
6. Distribution/licence: GPL-3.0 derivative = source must be published; fork owner (ajmaluk vs ajmal-uk), repo name Pix, Play Store policy for ADB/privileged features, privacy policy.
7. Time/budget reality: spec 7-12 months is estimate; Ajmal hours/week, Codex token budget, hardware budget cap after base. Placement/MCA time comes first.
8. Connect specifics: home/hostel Wi-Fi 5GHz quality, Mac Sunshine experimental host result, text readability at A54 per-eye resolution.

## Plan corrections
- Hardware priority: cooling/controllers before stereo cameras (cheaper, proves value); stereo is hardest (sync/USB/latency/weight).
- "User only needs Pix" = goal; first setup pairing/permissions/ARCore remain.
- No module folders until code needs them; no dependency upgrades before baseline.
- Every phase: build + test + device check + report gate. Codex slices small.

## Needed from Ajmal (only these)
- Fork owner choice; MVP success definition; hours/week + hardware budget cap; 1 Jan headset fit/camera photos; A54 Settings screenshot (RAM/Android version) when convenient.
Everything else d2k/Codex can research or measure.
