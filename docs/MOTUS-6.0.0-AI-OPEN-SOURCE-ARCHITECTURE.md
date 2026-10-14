# MOTUS 6.0.0 · Open-source AI providers (Phase 0)

## Confirmed product decision
MOTUS offers three user-selected modes: Offline (default), Gemini, and ChatGPT.
No background or automatic AI invocation. Every request originates from a
deliberate user action. Existing workouts, stored routines, nutrition records,
timers, cover UI and grocery lists remain usable without a provider.

## OpenAI: Sign in with ChatGPT
Official reference:
- https://developers.openai.com/siwc/quickstart
- https://developers.openai.com/cookbook/articles/sign-in-with-chatgpt
- https://openai.com/policies/sign-in-with-chatgpt-terms/

Open-source client sign-in uses the **official** registration and OAuth flow,
with an optional, separately authorized plan-usage grant for eligible accounts.
Never collect ChatGPT passwords/cookies or scrape the ChatGPT website.
Store tokens locally under user control using Android security facilities.
Do not hardcode client secrets. Never claim ChatGPT conversations or memory
are accessible through SIWC. Follow current SIWC terms for usage limits,
eligible inference endpoints, and background requests. Registration and
end-to-end authentication are not yet wired in this commit.

## Gemini
Keep the existing user-supplied-key GeminiService during migration.
Respect the free tier's model, quota and regional eligibility constraints.
Do not embed shared private API keys in an open-source APK. Do not claim
free Gemini use is unlimited.

## Provider architecture
`MotusAiProviders.kt` defines:
- MotusAiProvider: NONE / GEMINI / CHATGPT
- MotusAiFeature: coach routine import, diet import, routine generation,
  meal plan generation, meal photo analysis, workout explanations, weekly review
- MotusAiRequest / MotusAiResult
- MotusAiEngine (suspend) and MotusAiRouter (explicit selection, no fallback)

This commit lays a **compilable provider-neutral foundation only**. It does not
add a working ChatGPT login button, network implementation, settings screen,
nutrition scanner, or an APK called MOTUS 6.0.0. Those require their own
implementation and device tests. Keep the 5.1.15 release stable.

## Planned follow-ups
1. Persistent per-user provider selection and permissions screen.
2. Gemini adapter backed by the existing GeminiService, keeping IO off main.
3. OpenAI open-source client registration and PKCE/OAuth implementation
   following the official SIWC docs; encrypted on-device token storage.
4. Connect structured import workflows, with user review before saving.
5. Tests: no provider => offline, provider unavailable => explicit error,
   never auto-switch provider, no network calls without user interaction.
