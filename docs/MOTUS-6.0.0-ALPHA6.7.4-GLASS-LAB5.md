# MOTUS 6.0.0 Alpha 6.7.4 · Glass Lab 5

## Evidence
User-recorded 3398.mp4, 62.25s, 1080×2640. OLED mode. In frames later in the video, bright test stripes demonstrably lie behind the floating navigation, but its interior remains nearly milky white and refraction is visually weak. The first three Lab 4 cards do not pass through the dock area, as the user correctly noted. The anchored fourth test does reach it.

## Diagnosis features
- A fixed 430dp-tall, animated test scene always overlaps the nav position, regardless of scrolling.
- The user selects one of three independent samples at the same physical position: Franjas, Retícula or Círculos.
- Three optical pipeline stages are now selectable ONLY while in Lab 5:
    - Captura: drawBackDrop with no GPU effects, ultra-thin ~3.5% glass tint, and no secondary selected-pill effect. The moving sample should be recognizable.
    - Blur: approximately 6dp blur, no lens, tint 13%.
    - Lente: the unchanged production 8dp blur + 21dp lens + selected lens, 34% light / 32% OLED tint.
- This isolates missing backdrop capture versus a shader/opacity problem.
- On leaving Lab 5, navigation always returns to production Lens rendering, regardless of which diagnostic mode was last chosen.
- Existing navigation, OLED theme, icon actions, sessions, data and permissions unchanged.

## Test protocol
1. Open Ajustes > Laboratorio de vidrio. Switch to OLED if desired.
2. Select Franjas + Captura, watch ≥4 seconds. Expect clearly changing colored stripes INSIDE the glass capsule.
3. Without touching scroll, change mode to Blur, then Lente; compare changes in color movement and the appearance of edges.
4. Repeat for Retícula and Círculos. All tests are positioned under the dock.
5. A one-minute screen recording showing each mode will isolate the failure.
6. If Captura remains white despite the vivid underlying pattern, investigate graphics-layer recording and coordinate overlap, do not reduce alpha.
7. If Captura works but Blur or Lente disappears, examine RenderEffect / shader pipeline and render isolation.
