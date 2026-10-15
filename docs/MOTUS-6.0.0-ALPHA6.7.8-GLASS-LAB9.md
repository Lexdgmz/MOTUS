# MOTUS 6.0.0 Alpha 6.7.8 · Glass Lab 9

## What the video proved
3527.mp4 (50.6 seconds, recorded on the Razr). In "Captura" the navigation pill remained pale and showed no vivid bands although moving high-contrast stripes clearly passed behind it. The user activated the source inspection function: its thumbnail displayed the captured stripes. That means the source graphics layer is *not empty*. The remaining discrepancy lies between reading/sample coordinates of that source and painting the backdrop into the dock.

## Corrective change
- Remove duplicate Compose shadow/clip graphics layers from **reactive** navigation surfaces. The Kyant Backdrop modifier already clips the rendered glass. Avoiding nested offscreen layers also follows the library's own usage patterns in BitChord.
- Preserve rounded tint and border on the selected item even without the redundant .clip.
- Add an explicit "Aire" control in Lab 9 that bypasses Backdrop drawing entirely: a truthful transparent reference demonstrating what is physically behind the dock.
- Add a vertical sampling-offset slider, -360..360 dp, for the backdrop read stage. Its value is strictly scoped to the lab; production always uses offset 0dp. In case of a sample-space discrepancy, adjusting the offset should reveal stripes without moving the actual page.
- Preserve "Captura" (no blur), "Blur" and "Lente", and the source-layer readback / preview from Glass Lab 8.
- Do not reduce opacity further, alter app data, exercise routes, logging, audio, achievements or themes.

## Exact device test
1. Ajustes -> Laboratorio de vidrio -> Franjas -> Aire. Bright moving stripes should be visible directly inside the nav capsule.
2. Select Captura and compare. If Aire has stripes but Captura does not, sampling is the culprit.
3. While in Captura, move the new "Muestreo vertical" slider slowly from -360dp to +360dp. If colors emerge at any setting, note and report the approximate number on screen.
4. Press "Inspeccionar imagen capturada" while bars animate. If thumbnail still shows stripes, source capture remains healthy.
5. Test Blur and Lente after alignment. Outside this screen, all effects return to production normal behavior.
6. Record a short screen capture of Aire, Captura, and slider behavior for correction of the actual coordinate mapping.

## Boundaries
This is a diagnostic version, not a finished declaration of reactive glass. Android builds use Backdrop Apache-2.0 with existing Kotlin/Compose. Wear OS receives its APK with no UI change.
