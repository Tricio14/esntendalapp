package com.smartclothesline.esntendalapp.utils

/**
 * Masks credentials and secrets in any text before it is written to Logcat.
 *
 * Pure Kotlin (no Android dependencies) so it can be unit-tested on the JVM.
 * It is a defence-in-depth layer: HTTP bodies are never logged in the first
 * place (see [HttpLogPolicy]), but every debug log line still passes through here.
 */
object LogSanitizer {

    const val MASK = "[REDACTED]"

    /** JSON / form field names whose values must never appear in logs (case-insensitive). */
    val SENSITIVE_KEYS: Set<String> = setOf(
        "password", "password1", "password2", "old_password", "new_password",
        "pass", "pwd", "token", "access", "refresh", "access_token", "refresh_token",
        "secret", "api_key", "apikey", "pairing_code", "pin", "authorization",
    )

    /** HTTP headers whose values must never appear in logs (case-insensitive). */
    val SENSITIVE_HEADERS: Set<String> = setOf(
        "Authorization", "Proxy-Authorization", "Cookie", "Set-Cookie", "X-CSRFToken",
    )

    private val keyAlternation = SENSITIVE_KEYS.joinToString("|") { Regex.escape(it) }

    // "password": "value"  /  "token":null is left alone
    private val jsonString = Regex(
        "(\"(?:$keyAlternation)\"\\s*:\\s*)\"(?:[^\"\\\\]|\\\\.)*\"",
        RegexOption.IGNORE_CASE,
    )

    // password=value&...   (form bodies, query strings)
    private val formField = Regex(
        "(?<![A-Za-z0-9_])((?:$keyAlternation)=)[^&\\s]*",
        RegexOption.IGNORE_CASE,
    )

    // Authorization: Token abc...
    private val header = Regex(
        "^(\\s*(?:${SENSITIVE_HEADERS.joinToString("|") { Regex.escape(it) }})\\s*:\\s*).*$",
        setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE),
    )

    // Bare "Token <value>" / "Bearer <value>" anywhere in a message
    private val authScheme = Regex("\\b(Token|Bearer)\\s+[A-Za-z0-9._~+/=\\-]{8,}", RegexOption.IGNORE_CASE)

    fun sanitize(message: String): String =
        message
            .replace(jsonString) { "${it.groupValues[1]}\"$MASK\"" }
            .replace(formField) { "${it.groupValues[1]}$MASK" }
            .replace(header) { "${it.groupValues[1]}$MASK" }
            .replace(authScheme) { "${it.groupValues[1]} $MASK" }
}
