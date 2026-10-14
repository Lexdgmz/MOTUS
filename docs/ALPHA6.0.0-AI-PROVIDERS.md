# MOTUS 6.0.0 · Alpha 1 | Intelligence foundations

## Scope of this build
- Version 6.0.0-alpha1 based on stable 5.1.15 UI and the recovered 5.1.11
  workout engine.
- MOTUS Intelligence settings: **Local**, **Gemini**, **ChatGPT** choice, persisted
  on this device; default **Local**, never silently invokes cloud AI.
- Gemini stays functional with existing Google AI Studio per-user API key, saved
  using the existing Android Keystore feature. Free-tier quotas and availability
  are Google's responsibility. No embedded shared Gemini key; Firebase AI Logic
  setup remains pending (requires owner's Firebase project/app config).
- **Continue with ChatGPT** dynamic open-source OAuth sign-in:
  127.0.0.1 loopback browser callback, PKCE S256, state, nonce, local host ID,
  issued dynamic client ID, RS256 JWKS ID-token validation, access scope check,
  rotating refresh token and encrypted local storage (AES-GCM Android Keystore).
  No user-supplied OpenAI API key, browser cookie, or ChatGPT password.
- ChatGPT use via official https://api.openai.com/v1/models and
  https://api.openai.com/v1/responses with required store=false, stream=true.
  It consumes eligible personal-plan usage only after the user separately
  authorizes it, subject to the plan and account's available models and limits.
- Explicit per-provider profile-data consent, separately stored for Gemini
  and ChatGPT. No access to chat history or ChatGPT memories.
- Workout plan now begins with the normal local routine every time.
  Cloud generation only happens on **Personalizar con IA**; provider chosen in
  Configuración. Network failures leave the local workout intact.
- Original 5.1.15 Flip and immersive external screen left unchanged.

## OSS approach
An MIT software-source license has been added. The repository remains
**private** while code/resources are audited; do not make it public before
reviewing third-party photograph usage, signing test keystores, and other
assets. No personal OAuth token or key is committed. Signing and consent
run on the end user's local Android runtime.

## Device QA
1. Upgrade over 5.1.15 without uninstalling; verify Home and Flip Cover.
2. Gym > choose time > accept > local routine > start/finish, no crash.
3. Default AI mode is Local; no prompt automatically invokes Gemini.
4. In Configuración choose Gemini, enter own key and consent; use
   Personalizar con IA and verify output is editable and persisted.
5. Choose ChatGPT; Continue with ChatGPT opens a real system browser.
   Authorize with OAuth and separate plan usage; verify the browser returns to
   127.0.0.1 and the app displays connected status.
6. Consent to sending physical profile; tap Personalizar con IA; verify a
   validated routine appears, and responses respect usage limits.
7. Cancel/deny consent and verify no session is saved.
8. Clear local ChatGPT tokens (and optionally revoke from ChatGPT Settings),
   verify local workouts remain available.
9. No shared secret in APK, no token in logs/network URL and no silent uploads.

Important: CI validates compilation but it does not test a real OAuth
round-trip on Motorola/other Android browsers. Users should not be told that
ChatGPT login is fully working until this device QA succeeds.

## Roadmap, NOT included in this alpha
Custom routines (manual/editor/coach PDFs), imported diets, daily nutrition
log, AI-assisted food photo estimates, weekly shopping lists, yoga, meditation,
Firebase-backed Gemini option without a per-user API key.
These will be shipped in independently tested 6.0.x increments.

Official OpenAI documentation:
https://developers.openai.com/siwc/token-sharing-open-source/sign-in
https://developers.openai.com/siwc/token-sharing-open-source/models-and-inference
