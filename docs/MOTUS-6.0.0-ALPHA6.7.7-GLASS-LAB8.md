# MOTUS 6.0.0 Alpha 6.7.7 · Glass Lab 8

## Grounded observation
Video `3521.mp4` shows the source inspector from Glass Lab 7. Its preview renders high-contrast vertical stripes and reports a real recorded graphics layer of 1080 × 2558 px. Frame-by-frame review of the bottom capsule reveals stripe colors changing with the moving source in raw capture, blur and lens test modes. This confirms the source layer is being captured, and helps narrow the remaining visual gap to the optical treatment rather than inventing another source capture path.

## Changes
- Keep Kyant Backdrop (Apache-2.0) and the proven page-layer capture. Do not substitute polling, screenshot bitmap sampling or a fake glass blur.
- Enable `depthEffect=true` on AGSL refracting lens (API 33+), previously false.
- Increase the normal navigation's lens from 21dp/27dp to 26dp/43dp refraction height/amount.
- Enable subtle chromatic aberration on the *main* dock (already enabled on the selected small lens). Selected lens 19dp/30dp.
- Replace the plain edge highlight with Kyant's Default directional highlight, alpha 0.91.
- Add two sliders to Settings → Laboratorio de vidrio, only active when Lente is selected: Refracción 0–100% and cuerpo perlado ~10–70% opaque. The sliders directly adjust the real Backdrop shader/tint, not a screenshot.
- Lab tunings are hoisted in Compose saveable state but deliberately scoped only to `glasslab`: leaving the screen restores production optics regardless of slider position. All three pattern choices and the original true-layer source inspector remain accessible.
- Base alpha remains around 0.34 on light themes / 0.32 on dark, explicitly not a fully transparent overlay.
- No changes to session logic, user data, navigation actions, Health Connect, achievements, image quality or audio.

## Manual tests on Razr 60 Ultra
1. Go to Ajustes → Laboratorio de vidrio and select Franjas + Captura. Verify source preview contains stripes and navigation samples changing colors.
2. Switch to Lente. Slide Refracción slowly from 0 to 100 and inspect the bending of stripes at the inside edge of the capsule. Keep the OLED backdrop active for contrast if preferred.
3. Slide Cuerpo perlado to evaluate the optimal balance between clearly moving content and legible icon labels. Compare in Viola and OLED.
4. Switch to Blur, then return to Lente and verify the current tint/strength resume.
5. Exit to Home and Evolution; verify slider values do not persist in production navigation.
6. Confirm no visual rectangle, lag or clipping on tab selection, landscape and cover-sized windows.
7. Verify all Android and WearOS artifacts build successfully.

Design goal remains pearlescent, slightly opaque, real-time refracting glass. A successful build is not proof the on-device optical effect matches the intended visual.
