# MOTUS Alpha 5.1.10 · Glass Dock and GPS

- Navigation: unified frosted rounded dock with uniform five equal slots,
  icons and captions center-aligned, no internal white strokes at caption level,
  and contained active lens. Soft backdrop opacity intentionally increased
  to hide unrelated lines from content that scrolls behind.
- Duration: Confirmar tiempo y continuar restored to the original scroll
  content flow following weather and music. Selection of a numeral scrolls
  toward it automatically. 112 dp safe clearance after CTA keeps it
  accessible above bottom glass navigation.
- Orbit drag only occupies the LEFT numeric rail (170 dp phone / 240 tablet);
  the rest of the screen can scroll freely.
- Live workout: route glass panel expanded by default for WALK, RUN, CYCLE,
  HIKE and GOLF. MapView renders from the beginning even without a GPS fix,
  initially in world overview; never fabricates a location pin.
- GPS: start automatically when outdoor route sport begins if permission is
  already granted. If not, request Android precise location permission once
  per session; denial does not block workout. User can still stop/start GPS.
- Water, supplements, floating mini capsule, session state and Wear OS
  remain unchanged.

Device checks: select 30–240 min, tap another duration, scroll and confirm;
inspect nav captions in all sections; begin each supported outdoor sport,
verify GPS permission and first location marker; test denial and no-GPS.
