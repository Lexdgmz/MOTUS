# MOTUS 6.0.0 Alpha 3 · Rutinas personales y Alimentación
## Base
Build on the pre-existing MOTUS 6 Alpha 2 MotusAI Hub. Native Kotlin Compose,
one appId and debug signing identity. Nothing removes a saved 5.1.x profile,
completed workout history or external screen experience.

## Included and testable without internet
- New home access tiles "Mis rutinas" and "Mi alimentación", available on phone
  and tablet. Gym sport chooser and gym plan preview also open "Mi propia rutina".
- Routine library stored in app-private JSON (SharedPreferences):
  create, edit, delete, coach name, weekday and named routines with series,
  repetitions, work and rest times. Freeform custom exercise names accepted.
- Import coach text by pasting or choosing a .txt file. Structured input:
  `Ejercicio | Series | Repeticiones | Trabajo segundos | Descanso segundos`.
  Parses deterministic data and shows editable review before saving.
- Pick "Mi propia rutina" then run the standard app plan/start session path.
  Legacy MotusStore.getWorkout now safely reloads bounded custom exercise names
  instead of silently dropping unknown catalog IDs on process recreation.
- Diet: plan individual meals for Monday-Sunday with meal type, title and
  ingredient quantities. Supports paste / .txt import:
  `Lunes | Desayuno | Avena | Avena: 80 g, Leche: 250 ml`.
- Groceries: consolidate same ingredient and unit across the entered weekly
  plan; mark complete by week and copy to clipboard. Unrecognized quantities
  explicitly read "Cantidad por definir"; no fabricated nutrition facts.
- Existing MotusAI provider selector and user-controlled connections remain
  unchanged. Its feature descriptions reflect local import and groceries.

## Deferred intentionally
- Yoga and meditation custom modes with guided content (follow-up build).
- PDF/photo parsing, calorie scanner, AI-generated diet and AI-calculated
  nutritional values require explicit opt-in, provider support, validation and
  measured portions. No inactive "Scan" button masquerades as working.
- No ChatGPT account is silently authenticated; existing official SIWC code
  and Gemini BYOK remain independent.
- Shopping list is a repeatable 7-day plan and not a live store inventory.

## Device acceptance checks
1. Upgrade from prior Alpha without uninstalling; profile/session history stays.
2. Create routine with custom exercise title; save, reopen, edit, select,
   launch workout, pause and resume, force close then relaunch.
3. Paste coach rows and confirm 3-column validation. Reject malformed rows.
4. Add meals on different weekdays with "Pollo: 200 g"; aggregate shopping
   quantities, check items, copy list, reopen.
5. Verify 5.1.15 Flip cover, music player and floating capsule untouched.
6. Missing internet and no AI accounts must not affect offline CRUD.

## Privacy
Personal routines and meals stay on-device until the user expressly requests
an AI provider feature. This alpha does not auto-upload food/coach information.
The GitHub repository is private at writing time: publishing it as open source
requires a separate owner decision about license and repository visibility.
