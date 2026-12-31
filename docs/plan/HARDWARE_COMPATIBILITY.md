# Hardware Compatibility
Primary (untested together): Galaxy A54 5G (ARCore-supported incl Depth API per Google list — verify on device) + Irusu Play VR Ultra arriving 1 Jan 2027. First checks: A54 fit, rear camera sees out (else passthrough/hands impossible; return-vs-modify before cutting), focus/IPD, USB-C audio, BT remote pairing/buttons, touch button.
Upstream requirements: Android 13+, GLES3, gyro preferred, ARCore optional, Shizuku for app windows. Developed/tuned on Poco F5 (hardcoded CAM_TAN_X=0.694/Y=0.521, lens test geometry) — A54 FOV/scale will differ until calibrated.
Fallbacks: no ARCore -> CameraX passthrough/hands + 3DoF; no Shizuku -> launcher/env/cinema-less, no app windows; no camera permission -> virtual env only; hot -> camera off then exit.
Future hardware: see ROADMAP P10. A54 USB host/UVC bandwidth, BT, power, weight all unverified — measure before buying stereo/depth/eye hardware.
