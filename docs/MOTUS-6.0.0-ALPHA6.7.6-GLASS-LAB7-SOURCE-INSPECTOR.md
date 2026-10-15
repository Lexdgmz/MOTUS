# MOTUS Alpha 6.7.6 · Glass Lab 7 · Backdrop Source Inspector

## Evidence
User's screen recording `3500.mp4` (41 seconds, 1080×2640):
- High-contrast animated stripes are correctly behind the floating dock.
- In **Captura** (no blur or refraction and just 3.5% surface wash), the dock still appears pale and does not reproduce the moving colors.
- The lack of changing source pixels in raw mode localizes the problem **before** optical refraction, rather than proving a weak shader or excessive tint.

## Diagnostic added
A button **Inspeccionar imagen capturada** in Ajustes → Laboratorio de vidrio makes a one-shot readback from `glassPageBackdrop.graphicsLayer.toImageBitmap()` (public Compose graphics-layer API). It crops only the last ~290dp of the source and shows the preview in the lab alongside a pixel size or error message.

This directly tests whether the graphics layer records the animated content. It does not require Android screen-recording permission, save any image to disk, or transmit anything. The snapshot is explicitly user-triggered; there is no background polling or continuous image processing.

## Interpretation
1. Open Lab, select Franjas and Captura. Tap the inspector once.
2. If the preview includes colored moving stripes but the production dock looks white, inspect the coordinate mapping or composite chain between source layer and glass node.
3. If preview itself is white or empty, adjust source-layer recording (composition root, drawContent, clip, animated canvas).
4. Switch Blur and Lens only after raw capture is clearly correct.
5. Check Viola and OLED; no visual changes to production navigation in this diagnostic build.

## Safety & scope
No changes to workouts, Health Connect, storage, other screens, music or theme selection. The image never leaves the phone; the floating dock retains its established visual settings outside the lab.
