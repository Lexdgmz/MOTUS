# MOTUS Alpha 5.1.14: Immersive Workout Cover

Approved visual: MOTUS training cover UI styled as the music app's immersive full-bleed player.

## Implementation
- Introduces `MotusCoverImmersiveWorkout.kt`, an isolated Compose cover-screen active session view.
- Uses the exact installed photo for the selected sport, covering the entire outer display.
- Adds multi-stop dark translucent scrim for timer and action contrast.
- Puts MOTUS and active/paused status on top of the photo.
- Keeps four transparent/glass cover tabs; music returns to the in-progress workout.
- Places sport name, status and a full-width semicircular progress sweep over the photo.
- Responsive cover view: compact header/clock/controls when screen's available height is under 385 dp.
- Main timer text formats real seconds like `4:51 / 5:00`.
- Buttons `Pausar/Continuar` and `Siguiente/Finalizar` still delegate exclusively to existing handlers.
- Does not modify internal display, home modules, route service, GPS, session engine or data.
- All 12 sport image assets are still installed from MOTUS-Fondos-12-Deportes.zip in CI.

## Verify on device
Open cover during a real session; select Gym, Walking, Swimming.
Check the image matches, timer ticks, progress grows, back from Music returns to Session,
pause/resume works, next/finish works, unfold-refold preserves session, text remains legible.
CI only verifies compilation and artifact generation, not Motorola hardware UI.
