package com.solarflare.app.util

import kotlinx.coroutines.delay
import java.io.IOException

object NetworkUtils {

    /**
     * Retries a suspend block with exponential backoff.
     */
    suspend fun <T> retryIO(
        times: Int = 1, // NO RETRIES
        initialDelay: Long = 100, 
        maxDelay: Long = 100,    
        factor: Double = 2.0,
        block: suspend () -> T
    ): T {
        var currentDelay = initialDelay
        repeat(times - 1) { attempt ->
            try {
                return block()
            } catch (e: IOException) {
                android.util.Log.w("NetworkUtils", "IO Exception on attempt ${attempt + 1}, retrying in $currentDelay ms", e)
            } catch (e: retrofit2.HttpException) {
                // Only retry on server errors (5xx)
                if (e.code() in 500..599) {
                    android.util.Log.w("NetworkUtils", "HTTP ${e.code()} on attempt ${attempt + 1}, retrying in $currentDelay ms", e)
                } else {
                    throw e
                }
            }
            delay(currentDelay)
            currentDelay = (currentDelay * factor).toLong().coerceAtMost(maxDelay)
        }
        return block() // Last attempt
    }
}
