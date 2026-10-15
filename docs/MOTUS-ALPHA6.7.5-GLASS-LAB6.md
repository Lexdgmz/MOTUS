# Glass Lab 6 · Root scene capture

## Evidence
User recording 3411.mp4, 28.5s (1080 × 2640). In the Captura diagnostic stage the bottom dock remained a mostly uniform pale surface, without obvious changing stripe colors. Across the visible sample frames the brightly colored pattern did not reliably occupy the dock's full physical screen area.

## Change
- Move moving checkerboard, circles, and stripe generator out of the composable internal AnimatedContent screen. Lab screen is now only navigation, explanation and user controls.
- Add a full-screen Box inside the root page graphics-layer capture; this Box draws the AnimatedContent page then the test target as a sibling at its actual bottom position.
- This avoids potential AnimatedContent transition clipping and ensures the recorded target and floating dock use the same root coordinate system.
- Keep the diagnostic texture INSIDE `Modifier.layerBackdrop(glassPageBackdrop)` and dock as a later sibling outside, to prevent self-sampling.
- Keep Captura/Blur/Lente modes and leave all production rendering parameters alone until the raw stage produces a meaningful signal.
- Keep workout/session, local files, themes and notifications unchanged.

## Test
Open Ajustes → Laboratorio de vidrio. In Franjas + Captura verify the moving pattern physically crosses behind the dock and that its colors are visible in the glass. Switch to Blur, then Lente. Repeat with Retícula and Círculos, with OLED on and off. If Captura remains uniform white with actual pattern behind, investigate graphics layer recording and backdrop coordinate sampling, not alpha.
