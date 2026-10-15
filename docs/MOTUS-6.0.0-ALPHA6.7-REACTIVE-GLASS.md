# MOTUS 6.0.0 Alpha 6.7 · Glass Engine 1

## Scope
First authentic backdrop-reactive optical surface, focusing on MOTUS floating bottom navigation. No new music integrations or changes to workouts, Health Connect, achievements, audio, photos or logged activity.

## Rendering architecture
- LayerBackdrop captures the currently drawn Compose AnimatedContent page, *not* the navigation bar.
- An opaque foundation is drawn into the recorded graphics layer to prevent sharp content leakage through transparent page regions.
- The floating dock draws live backdrop blur (12 dp) and GPU lens refraction (15 px-equivalent dp high, amount 18 dp) using an Apache-2.0 library.
- The selected lens draws a separate refined pass with less blur and subtle chromatic aberration.
- Tint is pearlescent and intentionally semi-opaque: 0.66 light / 0.47 dark; scene motion and colors remain identifiable behind.
- Original five actions, labels, haptic feedback and spring selection animation remain unchanged; the dock never records itself, avoiding feedback.
- Resource use: no screenshot polling, bitmap readback or continuous texture regeneration on the Kotlin UI thread.
- API 33+ -> blur + refraction, API 31-32 -> blur, API 26-30 -> original synthetic pearl tint. Cover UI and tablet sidebar remain intact.
- Viola theme retains default; glass tint adapts via MotusPalette on all six themes.

## Dependency and license
- Backdrop by Kyant (https://github.com/Kyant0/AndroidLiquidGlass), Apache License 2.0.
- Artifact `io.github.kyant0:backdrop:1.0.0`, selected because MOTUS currently uses Kotlin 2.2.20 / Compose BOM 2025.09.00.
- BitChord (GPL-3.0) is referenced for design study only. No BitChord component or implementation is copied into MOTUS.

## Testing
1. Open Inicio, scroll photos/cards behind floating nav, verify live blur and refraction with changing colors (not static alpha).
2. Repeat on Evolución graph and Resultados visibles photos, scroll slowly and fast. Verify all text remains legible.
3. Tap tabs and watch moving selection lens. Compare chrome/color dispersion at the lens rim.
4. Cycle Viola, Luigi, Sicily, Ocean, Blush, Sunset and OLED for correct tint and contrast.
5. Check compact window / cover screen and tablet sidebar without regression.
6. Test portrait vs landscape, Android gestures and insets. Verify dock never blocks content.
7. Measure GPU frame timing (JankStats or Perfetto) on device before increasing optical quality.
