# MOTUS Alpha 5.1.15: Universal Flip Cover

## Goal
The approved full-screen workout UI must not be locked to Motorola Razr.
Keep the approved Alpha 5.1.14 design and workout behavior unchanged.

## What changed
- MainActivity now checks the *current compact display window dimensions*
  instead of `Build.MANUFACTURER == Motorola` and `Build.MODEL contains razr`.
- The classifier lives in `MotusCoverWindow.kt`: a measured window whose two
  dp dimensions are <= 600 is treated as cover-sized. Invalid (0) dimensions
  are excluded. It is deliberately not a manufacturer or model whitelist.
- Brand-specific function/file `MotusRazrCover.kt` is renamed to generic
  `MotusFlipCover.kt` / `MotusFlipCoverScreen`.
- Session's existing immersive background, arc, tabs, actual clock,
  music controls and pause/next actions are unchanged.
- Fold/unfold should recalculate the current window mode via
  LocalConfiguration without resetting session state.
- A non-Flip very small floating/freeform Android window will also use the
  compact cover layout; this is intentional, and avoids unreliable
  manufacturer-specific APIs.

## Device compatibility reality
Whether a specific foldable's firmware allows normal third-party Android apps
to *launch on* its cover screen is controlled by the manufacturer/launcher.
MOTUS cannot override that permission or launcher policy. Older tiny displays
may require further micro-layout refinement; the approved 5.1.14 composition
is intentionally left untouched in this release.

## Checks
Dimensions: (360,308), (300,280), (400,410), (240,240) => cover.
(415,890), (900,450), (840,1100), (0,300) => full/invalid.
Test: Razr 60 Ultra cover and inner, other Flip cover and inner if available,
open/close during active workout, pause/resume, music and navigate home.
Compiled in GitHub Actions but physical non-Motorola compatibility needs testing.
