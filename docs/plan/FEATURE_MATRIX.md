# Feature Matrix (upstream verified from source/README; device-unverified on A54)
| Feature | Upstream | Pix target | Notes |
|---|---|---|---|
| Stereo VR + lens distortion | Yes | Calibrate Irusu | IPD/lens/distortion prefs |
| Mono no-headset mode | Yes | Keep | touch look |
| Head 3DoF + prediction | Yes | Keep | gyro+rotation vector |
| ARCore 6DoF + planes | Yes | +depth research | optional runtime |
| Passthrough (room-painted + live) | Yes | TrueView | CAM_TAN Poco-hardcoded |
| Hand tracking 1 hand, pinch/drag | Yes | 2 hands, mesh hands | MediaPipe, dots only |
| Palm wrist menu, gaze dwell | Yes | Keep | optional |
| App windows x3, resize/drag/distance | Yes (Shizuku) | Embedded bridge aim | 30fps displays |
| Cinema dim + giant window | Partial | Full media player | no 180/360 player yet |
| Procedural environments/blend | Yes | More worlds | lake/moon/dunes |
| Thermal guard | Yes | Adaptive quality | camera off/exit only |
| Demo recording | Yes | Capture | 1080p flat, no audio |
| Setup wizard/capability matrix | No (basic start screen) | P1 | |
| Embedded ADB bridge | No (Shizuku app) | Research P1 | pairing still required |
| Desktop streaming / AI voice | No | P8 | |
| Guardian/depth/occlusion | No | P5 experimental | |
| External hardware HAL | No | Design P1, build P10 | |
