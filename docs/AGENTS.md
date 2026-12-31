# Pix XR — Agent Rules (Codex / any coding agent)

Read first: PIX_MASTER_SPECIFICATION.md, PHASE0-REPORT.md, ARCHITECTURE.md, KNOWN_LIMITATIONS.md, PHASE1-PLAN.md in this folder. Upstream code: ./android-vision (yessGlory17/android-vision, GPL-3.0).

## Mission
One efficient Android app (Pix) turning a phone + ordinary VR box into Vision Pro-style AR/MR. Primary device: Samsung Galaxy A54 5G + Irusu Play VR Ultra. User needs only Pix for everyday use: no root, no computer, no manual multi-app setup (first pairing/permissions + ARCore runtime + open rear camera still required — never promise otherwise).

## Phase discipline (hard gate)
- Work ONLY the phase Ajmal approved. Phase 0 = audit/baseline/docs. Phase 1 starts only after Ajmal approves PHASE0-REPORT.md.
- No feature pile-up: one unit, build+test, report, next. No fork/push/publish/buy/spend without exact approval.
- Never fabricate build/test/device/performance results. Label verified / measured / assumption / unverified.
- Preserve working upstream behaviour; smallest correct change; no blind rewrite; no empty module scaffolding.

## Build / test (VM toolchain)
Toolchain lives in ./toolchain (JDK 17 + Android SDK, see PHASE0-REPORT.md for exact paths/versions).
Memory-careful (VM ~8GB, mostly used): cap Gradle heap/workers, e.g.
  cd android-vision
  # VM-proven env (31 Dec 2026, PHASE0-REPORT §F): JAVA_TOOL_OPTIONS fixes Java localhost/IPv6 sandbox issue;
  # dependency downloads go via local Maven mirror init script in toolchain/gradle-home (egress proxy breaks Java TLS);
  # heap cap 1536m lives in toolchain/gradle-home/gradle.properties. On a normal Mac, plain ./gradlew should work.
  export JAVA_HOME=../toolchain/jdk ANDROID_HOME=../toolchain/sdk GRADLE_USER_HOME=../toolchain/gradle-home GRADLE_OPTS=-Xmx768m JAVA_TOOL_OPTIONS=-Djava.net.preferIPv4Stack=true
  ../toolchain/gradle-9.6.1/bin/gradle --no-daemon --no-configuration-cache --max-workers=1 -Dorg.gradle.parallel=false -Pkotlin.compiler.execution.strategy=in-process :app:assembleDebug
  ../toolchain/gradle-9.6.1/bin/gradle --no-daemon --no-configuration-cache --max-workers=1 -Dorg.gradle.parallel=false -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest
Record exact command, result, APK path/size/sha256, test counts in the phase report. Do not edit upstream source to force a pass; toolchain/env fixes only, documented.

## Engineering rules
- Kotlin native Android, OpenGL ES 3, ARCore, MediaPipe, CameraX. Justify any new dependency; check licence first (GPL-3.0 obligations for distributed derivatives; keep notices/credit).
- Performance: stable frame timing > effects. Only run engines needed for current mode. Latest-frame processing, bounded queues, no render-thread blocking, no needless CPU-GPU copies/allocations.
- Thermal: never bypass Android thermal protection. Current guard: camera pauses ~43C battery / SEVERE, VR exits ~47C / CRITICAL (ThermalGuard.kt) — keep or improve, never weaken silently.
- Privacy/security: camera frames local, no internet permission for core, no hidden recording, explicit permissions, restricted privileged ops only (virtual displays/launch/input to own displays), never unrestricted shell, never inject input into main display.
- Honesty in UI/copy: no fake/simulated features as real; Guardian is experimental, not a safety system; single offset camera != natural binocular vision; protected/DRM apps may be black; big virtual screen != more physical pixels.
- Known A54 trap: Environment.CAM_TAN_X/Y are hardcoded Poco F5 values — passthrough FOV must be calibrated per device (Phase 1/2), do not trust on A54.
- Tests: add/keep unit tests for math/gesture/thermal/calibration changes; run testDebugUnitTest + assembleDebug before claiming done; device claims need A54+Irusu evidence.

## Hardware expansion (after base proves, modular HAL from Phase 1 design)
Priority: cooling/power -> BLE motion controllers -> stereo cameras (hardest: sync/latency/USB/calibration/weight; verify before buying) -> depth -> eye tracking (eye-safe IR only) -> external compute. Nothing bought without Ajmal exact approval.

## Report format
Done / verified (commands+results) / unproven + exact step to prove / blockers / Ajmal's one next action. Stop at phase gate and wait approval.
