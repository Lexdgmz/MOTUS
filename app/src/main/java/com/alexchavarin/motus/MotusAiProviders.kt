package com.alexchavarin.motus

/**
 * MOTUS 6.0.0 provider-neutral AI contract.
 *
 * Local routines, nutrition records and workout timers never depend on
 * authentication or a remote AI provider.
 *
 * This file intentionally does not fake an OpenAI sign-in session:
 * Sign in with ChatGPT requires the official OAuth client registration
 * and user-granted ChatGPT plan usage scope before inference can work.
 */
internal enum class MotusAiProvider {
    NONE,
    GEMINI,
    CHATGPT,
    DEEPSEEK,
    GROK,
    GROQ,
    OPENROUTER
}

internal enum class MotusAiFeature {
    IMPORT_COACH_ROUTINE,
    IMPORT_DIET,
    GENERATE_ROUTINE,
    GENERATE_MEAL_PLAN,
    ANALYZE_MEAL_PHOTO,
    EXPLAIN_WORKOUT,
    WEEKLY_REVIEW
}

internal data class MotusAiRequest(
    val feature: MotusAiFeature,
    val userPrompt: String,
    val attachmentMimeType: String? = null,
    val attachmentBytes: ByteArray? = null
)

internal sealed class MotusAiResult {
    data class Success(val text: String) : MotusAiResult()
    data class NotConnected(val provider: MotusAiProvider) : MotusAiResult()
    data class Unavailable(val reason: String) : MotusAiResult()
    data class Failure(val message: String) : MotusAiResult()
}

internal interface MotusAiEngine {
    val provider: MotusAiProvider

    /**
     * This is only invoked after an explicit user action.
     * Implementations must perform network I/O off the main thread.
     */
    suspend fun execute(request: MotusAiRequest): MotusAiResult
}

/**
 * Safe default for new installations and offline operation.
 */
internal object MotusOfflineAi : MotusAiEngine {
    override val provider: MotusAiProvider = MotusAiProvider.NONE

    override suspend fun execute(request: MotusAiRequest): MotusAiResult =
        MotusAiResult.Unavailable("La IA está desactivada. Las funciones locales siguen disponibles.")
}

/**
 * The app never auto-switches to a different AI account after failure.
 * Provider changes require an explicit user selection.
 */
internal class MotusAiRouter(
    private val engines: Map<MotusAiProvider, MotusAiEngine>,
    initialProvider: MotusAiProvider = MotusAiProvider.NONE
) {
    var selectedProvider: MotusAiProvider = initialProvider
        private set

    fun select(provider: MotusAiProvider) {
        selectedProvider = provider
    }

    suspend fun execute(request: MotusAiRequest): MotusAiResult {
        if (selectedProvider == MotusAiProvider.NONE) {
            return MotusOfflineAi.execute(request)
        }
        val engine = engines[selectedProvider]
            ?: return MotusAiResult.NotConnected(selectedProvider)
        return engine.execute(request)
    }
}
