# MOTUS 6.0.0 alpha2 · MotusAI

**Name:** MotusAI is the official identity of the multi-provider assistant.

**Entry point:** Configuración -> MotusAI. In the workout plan,
`Personalizar con IA` can open MotusAI directly; back returns to the plan.

**Dedicated menu:**
- Central MotusAI overview with active provider + setup status.
- Separate providers/models/connections page, using the existing tested
  ChatGPT and Gemini configuration controls with extensions.
- Privacy page with independent data-sharing consent for each cloud provider.
- Upcoming nutrition scanner, diet import, shopping lists visibly labelled
  upcoming. No dead buttons advertising features that aren't implemented.
- All existing in-app workouts, route service, timers, the approved full-screen
  cover interface and active music controls remain unchanged.
- No AI request during startup, opening settings or changing a provider.
- The app remains usable offline with the default LOCAL provider.

**New selectable API-key providers:**
- DeepSeek (https://api.deepseek.com/chat/completions, deepseek-v4-flash)
- xAI Grok (https://api.x.ai/v1/chat/completions, grok-4.7)
- GroqCloud (https://api.groq.com/openai/v1/chat/completions, openai/gpt-oss-20b)
- OpenRouter (https://openrouter.ai/api/v1/chat/completions, openrouter/free)

These are user-owned API keys protected with AES-GCM via Android Keystore.
The keys do not enter source control or the distributed APK. Model IDs are
editable because catalogs and pricing change. API providers may have free
quotas, paid costs or limited trials; do NOT promise unlimited access.

**Only feature wired in alpha2:** generating a validated gym routine when
user explicitly invokes the AI personalization action.
Routines are validated against the local exercise catalog and the old local
routine is kept on errors. Diets, photo scanning, shopping lists and the
document importer are UI roadmap only in this build.

**Manual QA on device:** Open Settings -> MotusAI, navigate connections,
choose each provider, save key/model, revoke consent, disconnect; generate a
routine with a personal TEST key, check HTTP failures, verify local mode;
start/finish training, music, Razr external display, back navigation, and
unfold/refold during an active workout. Compiling in CI cannot verify live
provider responses or a real OAuth round trip.

**Docs consulted:** official DeepSeek, xAI, GroqCloud and OpenRouter
Chat Completions API documentation, and GitHub 12britz/awesome-free-models
for provider discovery (not a guarantee of current free credits).
