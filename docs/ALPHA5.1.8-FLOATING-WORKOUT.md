# MOTUS Alpha 5.1.8 · Floating Workout

## Capsule
- Android TYPE_APPLICATION_OVERLAY, available ONLY after explicit user permission
  in the Android system settings.
- Persisted drag coordinates with magnetic attachment to either screen edge.
- Foreground service type specialUse and ongoing notification. The workout can
  remain visible outside MOTUS while the Android service is permitted to run.
- Tap on capsule opens the workout with MainActivity SINGLE_TOP / CLEAR_TOP.
- Restores original compact in-app capsule when overlay permission is declined.
- Overlay and foreground notification stop when session finishes or is canceled.
- The overlay reflects stored workout state; on process/OS restrictions it may
  show 0:00 until the app advances the next segment. No phantom workouts.

## Timers
- Countdown format 3:29 / 3:45, retaining two digits for seconds.
- AnimatedContent fade + scale transition per second (liquid dissolution).
- Paused time remains static; timer values in storage are unchanged.

## Navigation
- Removes the permanently reserved 90dp empty bar beneath main screen content.
- The glass dock now floats over actual MOTUS screen pixels.
- Existing Home scroll keeps extra bottom safe padding.

## Verify
- Install on 5.1.7 without uninstalling. Grant overlay permission only if desired.
- Start a workout, go Home or another app: floating glass pill remains movable.
- Drag to left/right sides; reopen via pill; stop session -> pill disappears.
- Deny overlay: fallback in-app capsule should still work.
- Exercise counter 3:29 / 3:45, seconds visibly dissolve.
- Test Android Back, minimize/reopen, notification, GPS and screen rotation.
