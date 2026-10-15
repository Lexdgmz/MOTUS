# MOTUS Alpha 6.7.1 · Glass Lab 2

## Why
User video `3368.mp4` of Alpha 6.7 showed the optical dock blending into a broad, almost solid white/pearl strip when the page was scrolled. The active lens and tab icons remained legible, but motion and refraction were not perceptible in the captured light-toned background.

## Adjustments
- Replace the opaque uniform fallback foundation of the recorded Compose backdrop with the actual MOTUS theme gradient. The screenshot's bottom region is still lightly colored when page elements are absent, not an unchanging solid swatch.
- Light-theme glass tint alpha 0.66 -> 0.34; dark-theme 0.47 -> 0.32. It must be discernibly milky, **not** fully transparent.
- Main dock backdrop blur reduced from 12dp to 8dp, lens height 15dp -> 21dp, refraction amount 18dp -> 27dp.
- Selection pill blur 4dp -> 3dp, lens height 11dp -> 16dp, refraction 13dp -> 22dp, tint alpha 0.24 -> 0.15. Chromatic aberration preserved on the selected lens.
- Reduce additive glow tint from 0.06 to 0.025; slightly brighten specular rim. No artificial fixed bitmap is substituted for the true backdrop.
- No change to screens, routes, user profiles, training data or audio.

## How to test on Razr
1. In Resultados visibles scroll *a photograph visibly under the bottom dock* and look for distortion of visible contours inside the pill. Blank page regions cannot prove optical refraction.
2. Repeat in Evolución with cards/graphs moving behind. Compare Lab 1 and Lab 2 under the same theme.
3. Verify the floating bar still reads clearly on a nearly white page and in Viola dark.
4. Observe GPU responsiveness, animations and haptics during rapid scroll.
5. If material is still flat, inspect actual recorded layer coordinates and whether content overlaps dock, rather than lowering opacity indefinitely.

Grounding: earlier user-supplied recording `3368.mp4`, inspected visually during this build.
