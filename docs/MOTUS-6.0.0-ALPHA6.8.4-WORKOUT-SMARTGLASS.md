# MOTUS Alpha 6.8.4 · SmartGlass workout
- In-app active training screen now records its original high-resolution photographic background as a LayerBackdrop.
- Live glass is sampled from the background on the metric card, main action buttons, pause/wait, floating footer and back button. Blur works on Android 12+ and optical lens on Android 13+.
- Existing controls, timers, session state, routes and photo quality remain unchanged.
- The minimized system overlay bubble receives a pearl/viola layered translucent rim matching SmartGlass.
- Android's TYPE_APPLICATION_OVERLAY does NOT grant capture of pixels belonging to other applications. True cross-app refraction cannot be implemented through LayerBackdrop without screen capture consent; no such invasive permission is added.
- Verify live training photo beneath controls, timer pause/resume, minimize bubble, drag to edge, tap to restore and foreground notification.
