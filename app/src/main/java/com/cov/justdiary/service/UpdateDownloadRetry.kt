package com.cov.justdiary.service

import kotlinx.coroutines.CancellationException

/** Tries download sources in priority order; cancellation is never treated as a retryable failure. */
internal suspend fun <T> firstSuccessfulSource(
    sources: List<String>,
    attempt: suspend (String) -> T,
): T {
    require(sources.isNotEmpty()) { "Release has no download URL" }
    var lastError: Exception? = null
    for (source in sources) {
        try {
            return attempt(source)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            lastError = error
        }
    }
    throw IllegalStateException(
        "APK download failed from all ${sources.size} source(s): ${lastError?.message ?: "unknown error"}",
        lastError,
    )
}
