package com.alexchavarin.motus

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * User-provided cloud API keys. AES-GCM encryption with Android Keystore:
 * no provider key is embedded in the APK or committed to the repository.
 *
 * Data-sharing consent is independent for each destination/provider.
 */
internal object MotusRemoteAiKeys {
    private const val PREFS = "motus_remote_providers_v6"
    private const val KEY_ALIAS = "motus_provider_secret_v6"

    fun isRemote(choice: MotusAiChoice): Boolean =
        choice == MotusAiChoice.DEEPSEEK ||
        choice == MotusAiChoice.GROK ||
        choice == MotusAiChoice.GROQ ||
        choice == MotusAiChoice.OPENROUTER

    fun label(choice: MotusAiChoice): String = when (choice) {
        MotusAiChoice.DEEPSEEK -> "DeepSeek"
        MotusAiChoice.GROK -> "Grok · xAI"
        MotusAiChoice.GROQ -> "GroqCloud"
        MotusAiChoice.OPENROUTER -> "OpenRouter"
        else -> choice.title
    }

    fun endpoint(choice: MotusAiChoice): String = when (choice) {
        MotusAiChoice.DEEPSEEK -> "https://api.deepseek.com/chat/completions"
        MotusAiChoice.GROK -> "https://api.x.ai/v1/chat/completions"
        MotusAiChoice.GROQ -> "https://api.groq.com/openai/v1/chat/completions"
        MotusAiChoice.OPENROUTER -> "https://openrouter.ai/api/v1/chat/completions"
        else -> error("Este proveedor no admite claves externas.")
    }

    fun defaultModel(choice: MotusAiChoice): String = when (choice) {
        MotusAiChoice.DEEPSEEK -> "deepseek-v4-flash"
        MotusAiChoice.GROK -> "grok-4.7"
        MotusAiChoice.GROQ -> "openai/gpt-oss-20b"
        MotusAiChoice.OPENROUTER -> "openrouter/free"
        else -> ""
    }

    private fun p(ctx: Context) = ctx.applicationContext.getSharedPreferences(
        PREFS, Context.MODE_PRIVATE
    )

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore"
        )
        gen.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    fun save(ctx: Context, provider: MotusAiChoice, apiKey: String) {
        require(isRemote(provider)) { "Proveedor de API no admitido." }
        require(apiKey.trim().isNotBlank()) { "La clave no puede estar vacía." }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val secret = cipher.doFinal(apiKey.trim().toByteArray(Charsets.UTF_8))
        val packageBytes = cipher.iv + secret
        val encoded = Base64.encodeToString(packageBytes, Base64.NO_WRAP)
        check(p(ctx).edit().putString("key_" + provider.name, encoded).commit()) {
            "No se pudo guardar la clave de forma segura."
        }
    }

    fun read(ctx: Context, provider: MotusAiChoice): String {
        if (!isRemote(provider)) return ""
        return runCatching {
            val raw = p(ctx).getString("key_" + provider.name, null)
                ?: return@runCatching ""
            val bytes = Base64.decode(raw, Base64.NO_WRAP)
            require(bytes.size > 12)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                key(),
                GCMParameterSpec(128, bytes.copyOfRange(0, 12))
            )
            String(cipher.doFinal(bytes.copyOfRange(12, bytes.size)), Charsets.UTF_8)
        }.getOrDefault("")
    }

    fun delete(ctx: Context, provider: MotusAiChoice) {
        if (isRemote(provider)) {
            p(ctx).edit().remove("key_" + provider.name).apply()
        }
    }

    fun consent(ctx: Context, provider: MotusAiChoice): Boolean =
        isRemote(provider) &&
            p(ctx).getBoolean("consent_" + provider.name, false)

    fun setConsent(ctx: Context, provider: MotusAiChoice, allowed: Boolean) {
        if (isRemote(provider)) {
            p(ctx).edit().putBoolean("consent_" + provider.name, allowed).apply()
        }
    }

    fun model(ctx: Context, provider: MotusAiChoice): String {
        if (!isRemote(provider)) return ""
        return p(ctx).getString("model_" + provider.name, null)
            ?.takeIf { it.isNotBlank() } ?: defaultModel(provider)
    }

    fun setModel(ctx: Context, provider: MotusAiChoice, model: String) {
        require(isRemote(provider))
        val clean = model.trim()
        require(clean.isNotBlank() && clean.length <= 128 &&
            clean.all { it.isLetterOrDigit() || it in "-_/.:+" }) {
            "Identificador de modelo no válido."
        }
        p(ctx).edit().putString("model_" + provider.name, clean).apply()
    }
}
