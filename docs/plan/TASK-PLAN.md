# Pix Task Plan — task / outcome / expectation / working / acceptance
Rule: task done only when acceptance evidence exists. Agent claim alone != done. d2k gates, Ajmal device-tests.

WAVE A Foundation
A0 Setup clone ajmaluk/Pix -> Development/Pix, upstream remote, branch pix-development, docs in repo. Outcome: clean repo ready. Expect: no Ajmal edits overwritten. Working: git status/log shown. Accept: branch pushed, baseline build+tests result recorded.
A1 Diagnostics overlay+session log. Outcome: FPS/frame/dropped/thermal/battery/hand/camera/windows measured. Expect: <1% overhead, unavailable labelled. Accept: log export sample + tests.
A2 Safe-cancel. Outcome: tracking loss never clicks. Expect: cancel all termination paths. Accept: unit tests + 20/20 device trials later.
A3 Thermal controller. Outcome: graceful quality ladder, no sudden camera-off. Expect: hysteresis, hard guard kept. Accept: tests + 30min device log later.
A4 DeviceProfile/calibration. Outcome: A54 correct FOV/lens/IPD. Expect: intrinsics+extrinsic, fallback explicit. Accept: tests + headset alignment check.
A5 Capture-time pose. Outcome: stable hand ray in head turns. Accept: tests + device video.
A6 InputArbiter. Outcome: one input owner, no conflicts. Accept: tests + pinch/gaze/controller device check.
Wave A gate: APK builds, tests green, report, Ajmal installs/tests, d2k verifies diff.

WAVE B Interaction: window bar (close/grab/more) -> drag/resize/pin/snap -> multi-window lifecycle -> launcher/workspace/layouts -> keyboard EN/Indian -> controller/BT -> accessibility/physical exit. Outcome: Vision Pro-style window handling. Accept per task: device video + no regression golden script.
WAVE C Immersion: passthrough confidence states -> hand overlay -> cinema/environments -> gaming focus -> anchors/guardian experimental/occlusion -> capture/record -> widgets/notifications/files/browser. Outcome: Quest-style immersion. Accept: comfort + thermal log per feature.
WAVE D Connect+AI: Sunshine/Moonlight 720p60 -> 1080p, input forwarding, local-only enforced; offline voice EN->Malayalam; setup wizard final; embedded bridge feasibility. Outcome: Mac/PC virtual display. Accept: latency+heat measured.
WAVE E Release: golden regression, closed testers, GPL/legal review, signing, privacy, store honesty, v1.0. Accept: >1 device proven.

Working method every task: prompt with files allowed + acceptance -> agent builds -> build/tests -> commit -> d2k diff gate -> Ajmal device video/log -> merge or fix. Parallel only isolated modules. Free models incl 6.3 Astra if needed (Ajmal authorised); quality gate unchanged.
Expectation honest: agents code fast; heat/optics/latency device proof is bottleneck. Full app accumulates wave by wave, each wave usable APK.
