package com.smartclothesline.esntendalapp.utils

/**
 * Decides what HTTP traffic may be logged. Kept free of OkHttp/Android types so
 * the policy itself can be unit-tested on the JVM.
 *
 * - Release builds: nothing is logged (no interceptor is installed).
 * - Debug builds: request line, status and headers only. Bodies are never
 *   logged because they carry passwords (login/register/profile update) and
 *   tokens (login/register responses). Sensitive headers are redacted.
 */
object HttpLogPolicy {

    enum class Level { NONE, HEADERS }

    fun levelFor(isDebugBuild: Boolean): Level = if (isDebugBuild) Level.HEADERS else Level.NONE

    /** Headers that must be redacted even in debug builds. */
    val redactedHeaders: Set<String> get() = LogSanitizer.SENSITIVE_HEADERS
}
