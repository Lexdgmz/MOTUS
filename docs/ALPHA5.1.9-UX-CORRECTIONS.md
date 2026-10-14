# MOTUS Alpha 5.1.9 · UX Corrections

Review material: Motorola screen recording 2932.mp4.

Changes:
1. Bottom dock: remove two nested Surface/Canvas drawRect overlays that drew
   white square artifacts and white horizontal strips across labels. Retain
   one clipped rounded glass surface and one properly clipped lens.
2. Workout pause/continue and secondary glass controls: remove rectangular
   Canvas paint layers inside rounded Surface buttons. Border, haptics and
   actions are unchanged.
3. Duration selection: float Confirmar tiempo y continuar as a permanently
   visible CTA 91dp above dock within the duration stage. Orbit gestures
   stay confined to the picker; lower weather/music content scrolls behind.
4. Android persistent overlay capsule is ~112x36dp (old 210x58), showing
   symbol + mm:ss. On drag it starts attracting within 60dp of either edge;
   on release it animates to the nearest edge over 255ms and remembers Y.
5. Session timer remains x:yy / x:yy with morph fade animation and no extra
   leading minutes zero. Foreground service permission remains opt-in.

Validation on device: check selection at all values 30 min through 4h,
tap sticky confirmation without scrolling, nav labels after changing tabs,
no square in pause button, overlay drag and near-edge attraction outside MOTUS.
