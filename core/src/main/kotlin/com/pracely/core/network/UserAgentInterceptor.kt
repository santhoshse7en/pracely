package com.pracely.core.network

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Adds a minimal User-Agent. Must not attach tracking numbers or notes.
 */
class UserAgentInterceptor(
    private val userAgent: String = NetworkDefaults.USER_AGENT,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request().newBuilder()
            .header("User-Agent", userAgent)
            .build()
        return chain.proceed(request)
    }
}
