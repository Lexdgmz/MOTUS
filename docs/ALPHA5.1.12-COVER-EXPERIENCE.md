# MOTUS Alpha 5.1.12 · Cover Experience 2.0

Priority: Razr 60 Ultra external display. Based on the stable 5.1.11.

Changes (cover screen ONLY):
- Replaces white form-like cards / pale grey background with luminous pearlescent
  backdrop, moving aqua/lilac light, and navy immersed hero.
- Compact black/white floating tab rail with equal hit areas.
- Home: active workout or friendly greeting in a dark immersive card,
  real sessions count, last available opt-in cached weather; solid green/yellow
  metrics; high-contrast start workout CTA.
- Sport selection: all 12 existing sport modes in bold 2-column brand-colored
  tiles, scrollable on short viewport.
- Duration: native compact high contrast 15-min stepper (30..240), which keeps
  source training behavior and onStart callback.
- Active workout: updated immersive timer and progress arc with pause/next
  controls; the existing internal session state remains the only source of truth.
- Music: existing MotusCoverMusicFullScreen and real Android media sessions
  remain untouched.
- No changes to the main internal phone workout, GPS, overlay capsule, data,
  navigation, or health modules.

Recommended device checks: cover fold open/closed detection, navigation tabs,
start workout and return to session, 30/45/60 min selection, media controls,
close/open phone while active, accessibility tap sizing and system status bars.
