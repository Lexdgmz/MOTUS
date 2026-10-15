# MOTUS 6.0.0 Alpha 6.7.2 · Glass Lab 3

## Source
Observed 3372.mp4 (13.09 seconds, captured 1080x2640). The dock remained a largely white/perl surface while home cards and sport selection scrolled; contrast-heavy image contours were rarely directly behind the floating dock. This is not yet proof of absent refraction.

## Targeted correction
1. Backdrop source moved from the AnimatedContent child to the whole page Row, so it captures page changes and the entire scene while still excluding the floating dock sibling. The source remains based on Backdrop's recorded graphics layer rather than polling screenshots.
2. Glass opacity/refraction retained from Lab 2: no additional blind transparency.
3. New **Ajustes → Laboratorio de vidrio** contains multiple vividly-colored striped and circular cards with crisp boundaries that can slide behind the *same production dock*. This helps visually distinguish missing backdrop capture from insufficient contrasting content.
4. System back, phone navigation active tab mapping and theme changes support the optical lab.
5. No session, notifications, audio, personalization or tracked-data changes.

## Real device verification
- Select Ajustes → Laboratorio de vidrio.
- Swipe vertically until dark/light vertical bands and white/colored circles cross directly underneath the navigation capsule. Observe if bands bend/displace/blur near the glass rim.
- Test when stationary and during a scroll. Switch among tabs, check whether the selection lens remains visually distinct.
- Repeat in Viola and Sicily (white background). Verify readability and frame performance.
- If the stripes remain straight, fix the refraction/capture chain, not the opacity.
- Note: a uniform background cannot demonstrate distortion even if the shader is functioning.

## Scope
Android phone only gets the new screen. Wear builds retain earlier experience. Does not require runtime internet or new permissions.
