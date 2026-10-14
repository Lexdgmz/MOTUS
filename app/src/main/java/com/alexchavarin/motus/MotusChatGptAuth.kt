package com.alexchavarin.motus

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.math.BigInteger
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.ServerSocket
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.Signature
import java.security.spec.RSAPublicKeySpec
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * OpenAI SIWC dynamic public-client OAuth (OSS/locally controlled Android device).
 * No ChatGPT password, session cookie, OpenAI API key, partner secret or server.
 *
 * OAuth transactions use the system browser, random PKCE/state/nonce, an HTTP
 * 127.0.0.1 listener, signature-verified OIDC ID tokens and locally encrypted
 * rotating access/refresh tokens. Nothing is transmitted until the user taps
 * Connect explicitly. Never put credentials in logs or query strings.
 *
 * Docs: https://developers.openai.com/siwc/token-sharing-open-source/sign-in
 */
internal object MotusChatGptAuth {
    private const val PREF = "motus_siwc_local_v1"
    private const val KEY_ALIAS = "motus_siwc_keystore_v1"
    private const val AUTHORIZE = "https://auth.openai.com/api/accounts/authorize"
    private const val TOKEN_URL = "https://auth.openai.com/api/accounts/oauth/token"
    private const val JWKS_URL = "https://auth.openai.com/.well-known/jwks.json"
    private const val RESOURCE = "https://api.openai.com/v1"
    private const val REQUESTED_SCOPES =
        "openid profile email offline_access resource.invoke chatgpt.tokens.use.direct"
    private val tokenLock = Any()
    @Volatile private var connecting = false

    data class Session(
        val clientId: String,
        val subject: String,
        val email: String,
        val idToken: String,
        val accessToken: String,
        val refreshToken: String,
        val scope: String,
        val expiresAtMs: Long
    ) {
        val hasPlanPermission: Boolean
            get() = scope.split(' ').contains("chatgpt.tokens.use.direct")
    }

    private fun prefs(ctx: Context) =
        ctx.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    private fun hostId(ctx: Context): String {
        val p = prefs(ctx)
        val existing = p.getString("host_id", null)
        if (!existing.isNullOrBlank()) return existing
        val id = "urn:uuid:" + UUID.randomUUID().toString()
        p.edit().putString("host_id", id).apply()
        return id
    }

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore"
        )
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    private fun secureSave(ctx: Context, s: Session) {
        val json = JSONObject().apply {
            put("client_id", s.clientId)
            put("subject", s.subject)
            put("email", s.email)
            put("id_token", s.idToken)
            put("access_token", s.accessToken)
            put("refresh_token", s.refreshToken)
            put("scope", s.scope)
            put("expires_at", s.expiresAtMs)
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val encoded = cipher.doFinal(json.toString().toByteArray(Charsets.UTF_8))
        val pack = Base64.encodeToString(cipher.iv + encoded, Base64.NO_WRAP)
        if (!prefs(ctx).edit().putString("secret", pack).commit()) {
            error("No fue posible proteger la sesión de ChatGPT.")
        }
    }

    fun savedSession(ctx: Context): Session? {
        return try {
        val data = prefs(ctx).getString("secret", null) ?: return null
        val bytes = Base64.decode(data, Base64.NO_WRAP)
        require(bytes.size > 12) { "Token cifrado inválido" }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.DECRYPT_MODE, key(),
            GCMParameterSpec(128, bytes.copyOfRange(0, 12))
        )
        val j = JSONObject(
            String(cipher.doFinal(bytes.copyOfRange(12, bytes.size)), Charsets.UTF_8)
        )
        Session(
            j.getString("client_id"), j.getString("subject"),
            j.optString("email"), j.getString("id_token"),
            j.getString("access_token"), j.getString("refresh_token"),
            j.getString("scope"), j.getLong("expires_at")
        )
    } catch (_: Exception) { null }
    }

    fun isConnected(ctx: Context): Boolean =
        savedSession(ctx)?.hasPlanPermission == true

    fun accountLabel(ctx: Context): String =
        savedSession(ctx)?.email?.takeIf { it.isNotBlank() }
            ?: if (isConnected(ctx)) "Cuenta ChatGPT conectada" else "Sin conectar"

    /** Clear credentials locally. Also instruct users how to revoke remotely. */
    fun disconnect(ctx: Context) {
        prefs(ctx).edit().remove("secret").apply()
    }

    private fun base64Url(bytes: ByteArray): String =
        Base64.encodeToString(bytes, Base64.NO_WRAP or Base64.NO_PADDING or Base64.URL_SAFE)

    private fun random(): String = ByteArray(32).also {
        SecureRandom().nextBytes(it)
    }.let(::base64Url)

    private fun urlEncode(v: String) = URLEncoder.encode(v, "UTF-8")

    private fun form(vararg fields: Pair<String, String>): String =
        fields.joinToString("&") { urlEncode(it.first) + "=" + urlEncode(it.second) }

    private fun readJson(url: String, method: String = "GET", body: String? = null): JSONObject {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15000
            readTimeout = 45000
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            }
        }
        return try {
            if (body != null) conn.outputStream.use {
                it.write(body.toByteArray(StandardCharsets.UTF_8))
            }
            val status = conn.responseCode
            val raw = (if (status in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                // Error text should not include OAuth code, access or refresh tokens.
                throw IllegalStateException(
                    when (status) {
                        400, 401 -> "ChatGPT rechazó la autorización. Intenta conectar de nuevo."
                        403 -> "Esta cuenta no tiene permiso para utilizar su plan en MOTUS."
                        429 -> "ChatGPT alcanzó el límite de solicitudes. Intenta más tarde."
                        else -> "No fue posible conectar con OpenAI (HTTP " + status + ")."
                    }
                )
            }
            JSONObject(raw)
        } finally { conn.disconnect() }
    }

    private fun verifyIdToken(
        token: String, clientId: String, expectedNonce: String,
        existingSubject: String?
    ): JSONObject {
        val parts = token.split('.')
        require(parts.size == 3) { "La identidad de ChatGPT no es válida." }
        val header = JSONObject(
            String(Base64.decode(parts[0], Base64.URL_SAFE or Base64.NO_WRAP))
        )
        require(header.optString("alg") == "RS256") {
            "Firma de autenticación no reconocida."
        }
        val kid = header.optString("kid")
        require(kid.isNotBlank()) { "La identidad no incluye clave de firma." }
        val keys = readJson(JWKS_URL).getJSONArray("keys")
        var matched: JSONObject? = null
        for (i in 0 until keys.length()) {
            val obj = keys.optJSONObject(i) ?: continue
            if (obj.optString("kid") == kid && obj.optString("kty") == "RSA") {
                matched = obj
                break
            }
        }
        val jwk = matched ?: error("No se encontró la clave de verificación de OpenAI.")
        val decoderFlags = Base64.URL_SAFE or Base64.NO_WRAP
        val modulus = BigInteger(1, Base64.decode(jwk.getString("n"), decoderFlags))
        val exponent = BigInteger(1, Base64.decode(jwk.getString("e"), decoderFlags))
        val publicKey = KeyFactory.getInstance("RSA").generatePublic(
            RSAPublicKeySpec(modulus, exponent)
        )
        val verifier = Signature.getInstance("SHA256withRSA")
        verifier.initVerify(publicKey)
        verifier.update((parts[0] + "." + parts[1]).toByteArray(Charsets.UTF_8))
        require(verifier.verify(Base64.decode(parts[2], decoderFlags))) {
            "La firma de identidad de OpenAI es inválida."
        }
        val claims = JSONObject(
            String(Base64.decode(parts[1], decoderFlags), Charsets.UTF_8)
        )
        val now = System.currentTimeMillis() / 1000L
        require(claims.optString("iss") == "https://auth.openai.com") {
            "Emisor de la identidad desconocido."
        }
        val audienceOk = when (val aud = claims.opt("aud")) {
            is String -> aud == clientId
            is org.json.JSONArray -> (0 until aud.length()).any {
                aud.optString(it) == clientId
            }
            else -> false
        }
        require(audienceOk) { "La identidad no pertenece a MOTUS." }
        require(claims.optLong("exp", 0L) > now - 60L &&
                claims.optLong("iat", 0L) <= now + 60L) {
            "La identidad está caducada o tiene una fecha incorrecta."
        }
        require(claims.optString("nonce") == expectedNonce) {
            "La autenticación no coincide con esta solicitud."
        }
        val sub = claims.optString("sub")
        require(sub.isNotBlank()) { "Falta el identificador de cuenta." }
        if (existingSubject != null) require(sub == existingSubject) {
            "Se eligió otra cuenta de ChatGPT. Desconecta antes de cambiar."
        }
        return claims
    }

    /**
     * Call from a user-initiated Compose coroutine. The app launches OpenAI's
     * browser flow then waits on Android's local 127.0.0.1 loopback socket.
     * Do not call during app startup or automatically when entering the screen.
     */
    suspend fun connect(context: Context): String {
        synchronized(tokenLock) {
            check(!connecting) { "Ya hay una autenticación en curso." }
            connecting = true
        }
        val ctx = context.applicationContext
        return try {
            withContext(Dispatchers.IO) {
                val old = savedSession(ctx)
                val state = random()
                val nonce = random()
                val verifier = random()
                val digest = MessageDigest.getInstance("SHA-256").digest(
                    verifier.toByteArray(Charsets.US_ASCII)
                )
                val challenge = base64Url(digest)
                val client = old?.clientId ?: "dynamic_agent_client"
                val server = ServerSocket(
                    0, 3, InetAddress.getByName("127.0.0.1")
                )
                try {
                    server.soTimeout = 180000
                    val callback = "http://127.0.0.1:" +
                        server.localPort + "/auth/callback"
                    val items = mutableListOf(
                        "response_type" to "code",
                        "client_id" to client,
                        "redirect_uri" to callback,
                        "scope" to REQUESTED_SCOPES,
                        "resource" to RESOURCE,
                        "state" to state,
                        "nonce" to nonce,
                        "code_challenge_method" to "S256",
                        "code_challenge" to challenge,
                        "ext_agent_host_id" to hostId(ctx)
                    )
                    if (old == null) {
                        items += "agent_name_hint" to "MOTUS"
                    } else {
                        items += "id_token_hint" to old.idToken
                    }
                    val launchUrl = AUTHORIZE + "?" + form(*items.toTypedArray())
                    withContext(Dispatchers.Main) {
                        ctx.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(launchUrl))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                    var callbackParams: Map<String, String>? = null
                    // Ignore browser favicon/prefetch requests while waiting.
                    while (callbackParams == null) {
                        val socket = server.accept()
                        socket.use { conn ->
                            conn.soTimeout = 8000
                            val reader = conn.getInputStream().bufferedReader()
                            val request = reader.readLine().orEmpty()
                            val path = request.split(' ').getOrNull(1).orEmpty()
                            if (path.startsWith("/auth/callback?")) {
                                val query = path.substringAfter('?')
                                callbackParams = query.split('&').mapNotNull {
                                    val segments = it.split('=', limit = 2)
                                    if (segments.size != 2) null else
                                        URLDecoder.decode(segments[0], "UTF-8") to
                                            URLDecoder.decode(segments[1], "UTF-8")
                                }.toMap()
                            }
                            val ok = callbackParams != null
                            val page = if (ok) "<h2>Regresa a MOTUS</h2>" else
                                "<h2>Esperando autorización</h2>"
                            val bytes = (
                                "<html><head><meta charset='utf-8'></head><body>" +
                                    page + "</body></html>"
                            ).toByteArray(Charsets.UTF_8)
                            conn.getOutputStream().write(
                                ("HTTP/1.1 200 OK\r\nContent-Type: text/html; " +
                                    "charset=utf-8\r\nCache-Control: no-store\r\n" +
                                    "Content-Length: " + bytes.size +
                                    "\r\nConnection: close\r\n\r\n"
                                ).toByteArray(Charsets.UTF_8)
                            )
                            conn.getOutputStream().write(bytes)
                            conn.getOutputStream().flush()
                        }
                    }
                    val params = callbackParams ?: error("Autenticación sin respuesta.")
                    val returnedState = params["state"].orEmpty()
                    require(MessageDigest.isEqual(
                        returnedState.toByteArray(Charsets.UTF_8),
                        state.toByteArray(Charsets.UTF_8)
                    )) { "No coincide la solicitud de autenticación." }
                    if (params.containsKey("error")) {
                        throw IllegalStateException(
                            "No se autorizó el uso de ChatGPT. Puedes volver a intentarlo."
                        )
                    }
                    val code = params["code"].orEmpty()
                    require(code.isNotBlank()) { "Falta el código de autorización." }
                    val issued = params["client_id"] ?: old?.clientId
                        ?: error("ChatGPT no devolvió un identificador de aplicación.")
                    require(issued.isNotBlank() && issued != "dynamic_agent_client") {
                        "La autenticación de la aplicación está incompleta."
                    }
                    if (old != null) require(old.clientId == issued) {
                        "Se cambió la aplicación autorizada inesperadamente."
                    }
                    val response = readJson(
                        TOKEN_URL,
                        "POST",
                        form(
                            "grant_type" to "authorization_code",
                            "client_id" to issued,
                            "code" to code,
                            "code_verifier" to verifier,
                            "redirect_uri" to callback,
                            "resource" to RESOURCE
                        )
                    )
                    val identityToken = response.getString("id_token")
                    val identity = verifyIdToken(
                        identityToken, issued, nonce, old?.subject
                    )
                    val scopes = response.optString("scope")
                    val allowed = scopes.split(' ').contains("chatgpt.tokens.use.direct")
                    require(allowed) {
                        "Cuenta conectada sin permiso para consumir el plan. " +
                        "Concede la autorización correspondiente en ChatGPT."
                    }
                    val refresh = response.optString("refresh_token")
                    require(refresh.isNotBlank()) {
                        "Falta autorización de acceso renovable."
                    }
                    val session = Session(
                        issued, identity.getString("sub"), identity.optString("email"),
                        identityToken, response.getString("access_token"), refresh,
                        scopes, System.currentTimeMillis() +
                            response.optLong("expires_in", 3600L) * 1000L
                    )
                    secureSave(ctx, session)
                    "Cuenta de ChatGPT conectada. Puedes seleccionarla en MOTUS."
                } finally { server.close() }
            }
        } catch (e: java.net.SocketTimeoutException) {
            "El inicio de sesión expiró. Vuelve a intentarlo."
        } finally {
            synchronized(tokenLock) { connecting = false }
        }
    }

    /** Refresh a single account's rotating credentials locally as needed. */
    suspend fun accessToken(context: Context): String = withContext(Dispatchers.IO) {
        synchronized(tokenLock) {
            val s = savedSession(context)
                ?: throw IllegalStateException("Primero conecta tu cuenta de ChatGPT.")
            require(s.hasPlanPermission) {
                "No autorizaste el uso del plan de ChatGPT."
            }
            if (System.currentTimeMillis() + 60000L < s.expiresAtMs) {
                return@synchronized s.accessToken
            }
            val response = readJson(TOKEN_URL, "POST",
                form(
                    "grant_type" to "refresh_token",
                    "client_id" to s.clientId,
                    "refresh_token" to s.refreshToken,
                    "resource" to RESOURCE
                )
            )
            val newScopes = response.optString("scope", s.scope)
            require(newScopes.split(' ').contains("chatgpt.tokens.use.direct")) {
                "ChatGPT retiró el permiso de uso del plan. Vuelve a conectarte."
            }
            val refreshed = s.copy(
                accessToken = response.getString("access_token"),
                refreshToken = response.getString("refresh_token"),
                scope = newScopes,
                expiresAtMs = System.currentTimeMillis() +
                    response.optLong("expires_in", 3600L) * 1000L
            )
            secureSave(context, refreshed)
            refreshed.accessToken
        }
    }
}
