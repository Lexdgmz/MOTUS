package com.alexchavarin.motus

import android.content.Context

/**
 * User-owned provider choice. No silent network calls or automatic provider
 * fallback, especially when an assistant processes personal health data.
 */
internal enum class MotusAiChoice(val title: String) {
    LOCAL("Sin IA"),
    GEMINI("Gemini"),
    CHATGPT("ChatGPT"),
    DEEPSEEK("DeepSeek"),
    GROK("Grok"),
    GROQ("GroqCloud"),
    OPENROUTER("OpenRouter")
}

internal object MotusAiPreferences {
    private const val PREFS = "motus_ai_provider_v6"
    private fun p(ctx: Context) = ctx.applicationContext.getSharedPreferences(
        PREFS, Context.MODE_PRIVATE
    )

    fun choice(ctx: Context): MotusAiChoice = runCatching {
        MotusAiChoice.valueOf(p(ctx).getString("provider", "LOCAL") ?: "LOCAL")
    }.getOrDefault(MotusAiChoice.LOCAL)

    fun select(ctx: Context, provider: MotusAiChoice) =
        p(ctx).edit().putString("provider", provider.name).apply()

    fun hasChatGptDataConsent(ctx: Context) =
        p(ctx).getBoolean("chatgpt_data_consent", false)

    fun setChatGptDataConsent(ctx: Context, allowed: Boolean) =
        p(ctx).edit().putBoolean("chatgpt_data_consent", allowed).apply()

    fun ready(ctx: Context): Boolean = when (choice(ctx)) {
        MotusAiChoice.LOCAL -> false
        MotusAiChoice.GEMINI ->
            LocalKeyVault.read(ctx).isNotBlank() && MotusStore.hasConsent(ctx)
        MotusAiChoice.CHATGPT ->
            MotusChatGptAuth.isConnected(ctx) && hasChatGptDataConsent(ctx)
        MotusAiChoice.DEEPSEEK, MotusAiChoice.GROK,
        MotusAiChoice.GROQ, MotusAiChoice.OPENROUTER ->
            MotusRemoteAiKeys.read(ctx, choice(ctx)).isNotBlank() &&
                MotusRemoteAiKeys.consent(ctx, choice(ctx))
    }

    fun setupHint(ctx: Context): String = when (choice(ctx)) {
        MotusAiChoice.LOCAL -> "Selecciona un proveedor en MotusAI."
        MotusAiChoice.GEMINI -> when {
            LocalKeyVault.read(ctx).isBlank() ->
                "Añade tu clave de prueba de Gemini en MotusAI."
            !MotusStore.hasConsent(ctx) ->
                "Autoriza el envío de datos a Gemini en MotusAI."
            else -> "Gemini está listo."
        }
        MotusAiChoice.CHATGPT -> when {
            !MotusChatGptAuth.isConnected(ctx) ->
                "Conecta tu cuenta de ChatGPT en MotusAI."
            !hasChatGptDataConsent(ctx) ->
                "Autoriza el envío de datos a ChatGPT en MotusAI."
            else -> "ChatGPT está listo."
        }
        MotusAiChoice.DEEPSEEK, MotusAiChoice.GROK,
        MotusAiChoice.GROQ, MotusAiChoice.OPENROUTER -> when {
            MotusRemoteAiKeys.read(ctx, choice(ctx)).isBlank() ->
                "Guarda tu clave personal de " +
                    MotusRemoteAiKeys.label(choice(ctx)) + "."
            !MotusRemoteAiKeys.consent(ctx, choice(ctx)) ->
                "Autoriza compartir datos con " +
                    MotusRemoteAiKeys.label(choice(ctx)) + "."
            else -> MotusRemoteAiKeys.label(choice(ctx)) + " está listo."
        }
    }
}

/** Reuses the validated workouts from the existing local Gym catalogue. */
internal object MotusRoutineAi {
    suspend fun generate(
        context: Context,
        profile: FitnessProfile,
        minutes: Int,
        rest: Int
    ): List<WorkoutExercise> {
        require(MotusAiPreferences.ready(context)) {
            MotusAiPreferences.setupHint(context)
        }
        return when (MotusAiPreferences.choice(context)) {
            MotusAiChoice.LOCAL ->
                error("Selecciona un proveedor de IA primero.")
            MotusAiChoice.GEMINI -> GeminiService.generate(
                profile, minutes, rest, LocalKeyVault.read(context)
            )
            MotusAiChoice.CHATGPT ->
                MotusChatGptRoutine.generate(context, profile, minutes, rest)
            MotusAiChoice.DEEPSEEK, MotusAiChoice.GROK,
            MotusAiChoice.GROQ, MotusAiChoice.OPENROUTER ->
                MotusRemoteAiRoutine.generate(
                    context, MotusAiPreferences.choice(context),
                    profile, minutes, rest
                )
        }
    }
}
