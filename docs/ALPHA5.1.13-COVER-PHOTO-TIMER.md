# MOTUS Alpha 5.1.13 · Cover Photo Timer

Extremely narrow update to the Razr external *active workout timer*.

- Reuses exactly the same activity photos as the internal workout from the
  MOTUS-Fondos-12-Deportes.zip injected by the workflow: all 12 sports remain
  mapped to their correct drawable names. No new external assets or downloads.
- External timer card uses its selected activity photo cropped edge-to-edge,
  with a translucent dark overlay for contrast. Other screens' hero cards
  keep their approved gradient; no photo added anywhere else.
- Replace the tiny circular ring: a wide, 180-degree elliptical progress
  sweep, scaled to the card's width (79%) and 126dp timer height.
- Show time as `4:57 / 5:00`, without extra leading zero.
- Leave internal workout engine, native phone timer, workouts, GPS, media,
  local stores, cover selection screen and home unchanged.

Manual test: Start Gym then Walking, Cycling, Swim, Boxing; inspect the
photo matches its sport and the arc grows while seconds decrease. Exercise
background must also remain correct if the phone unfolds/refolds mid-session.
