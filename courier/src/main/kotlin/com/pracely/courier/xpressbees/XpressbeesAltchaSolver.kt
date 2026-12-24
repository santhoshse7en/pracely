package com.pracely.courier.xpressbees

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.security.MessageDigest
import java.util.Base64

/**
 * Solves the public ALTCHA proof-of-work challenge that Xpressbees puts in front
 * of `POST /api/tracking` — the same PoW the browser widget solves. No API keys.
 *
 * Spec: https://altcha.org/docs/protocol/ (SHA-256 over `salt + number`).
 */
internal object XpressbeesAltchaSolver {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    /**
     * @return Base64-encoded ALTCHA payload for `altchaPayload`, or null if the
     * challenge JSON is unusable / unsolvable within [maxIterationsCap].
     */
    @Suppress("ReturnCount") // Guard clauses reject unusable challenges.
    fun solveChallengeJson(challengeJson: String, maxIterationsCap: Int = DEFAULT_MAX_CAP): String? {
        val root = runCatching { json.parseToJsonElement(challengeJson).jsonObject }.getOrNull()
            ?: return null
        val algorithm = root.string("algorithm") ?: return null
        if (!algorithm.equals("SHA-256", ignoreCase = true)) return null
        val challenge = root.string("challenge") ?: return null
        val salt = root.string("salt") ?: return null
        val signature = root.string("signature") ?: return null
        val maxNumber = root["maxnumber"]?.jsonPrimitive?.contentOrNull?.toIntOrNull()
            ?: return null
        val limit = minOf(maxNumber, maxIterationsCap)
        val started = System.currentTimeMillis()
        val digest = MessageDigest.getInstance("SHA-256")
        for (number in 0..limit) {
            digest.reset()
            val hash = digest.digest("$salt$number".toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
            if (hash.equals(challenge, ignoreCase = true)) {
                val took = (System.currentTimeMillis() - started).toInt().coerceAtLeast(1)
                val payload = buildJsonObject {
                    put("algorithm", algorithm)
                    put("challenge", challenge)
                    put("number", number)
                    put("salt", salt)
                    put("signature", signature)
                    put("took", took)
                }
                return Base64.getEncoder().encodeToString(payload.toString().toByteArray(Charsets.UTF_8))
            }
        }
        return null
    }

    private fun JsonObject.string(key: String): String? =
        this[key]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }

    const val DEFAULT_MAX_CAP = 500_000
}
