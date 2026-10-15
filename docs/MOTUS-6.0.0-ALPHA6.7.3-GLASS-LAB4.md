# MOTUS 6.0.0 Alpha 6.7.3 · Glass Lab 4

## Input
User video `3394.mp4`, 22.85s, 1080x2640 / 60fps.

## Findings
- Laboratory 3 shows the brightly colored test cards scrolling, but the sampled frames have white or homogeneous space between the lower edge of a card and the navigation dock.
- The dock remains pale, and no reliable contour deformation can be verified from those frames.
- This is NOT yet proof that Backdrop's GPU refraction pipeline has failed: there was not consistently contrasting content behind the capsule.

## Changes
- Same production Glass Engine: no changes to blur, tint or optical shader, preventing confounded tests.
- New lab geometry anchors a contrasting animated 330dp-high color/stripe target to the bottom of the ACTUAL page, permanently below the floating navigation.
- Animated vertical bars cross the dock every 2.6s, even with no touch or scrolling.
- Moving target is a sibling of scrollable test content INSIDE page composition; floating dock remains outside the capture subtree, avoiding self-reflection.
- High-contrast reference text immediately above the dock shows where the target is, so the recorder can compare actual colors with what passes through the capsule.
- Original interactive stripe cards are preserved for touch-driven inspection.
- No user data changes, permissions, music or workout modifications.

## Validation
1. Enter Ajustes → Laboratorio de vidrio. Keep the phone still for 5 seconds.
2. Film the WHOLE bottom of the screen. Animated white/navy/cyan/orange vertical bars should appear *behind* the actual dock.
3. Compare colors and line curvature visible just above versus within the dock. The bar may remain milky but its sampled material should change when bands move.
4. If the dock stays uniformly white despite the anchored pattern, investigate source/backdrop render, coordinate space and shader output. Do NOT blindly reduce opacity.
5. Confirm navigational actions and production screens still work.
