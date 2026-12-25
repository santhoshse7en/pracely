package com.pracely.courier.live

import com.pracely.domain.model.TrackingSnapshot
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import java.net.UnknownHostException

/** The last thing a courier's server answered, or why it couldn't be reached. */
data class Reply(
    val code: Int? = null,
    val body: String = "",
    val failure: IOException? = null,
)

enum class Health {
    /** The courier still answers the way Pracely expects. */
    OK,

    /** Pracely would misread this answer. Someone needs to look. */
    CHANGED,

    /** Refused or offline from here, which says nothing about the format. */
    NOT_CHECKED,
}

data class Verdict(val health: Health, val reason: String)

/** Keeps the last reply, so a check can look at more than what the mapper made of it. */
class ReplyRecorder : Interceptor {
    var last: Reply = Reply()
        private set

    override fun intercept(chain: Interceptor.Chain): Response =
        try {
            chain.proceed(chain.request()).also { response ->
                last = Reply(code = response.code, body = response.peekBody(MAX_BODY_BYTES).string())
            }
        } catch (e: IOException) {
            last = Reply(failure = e)
            throw e
        }

    private companion object {
        const val MAX_BODY_BYTES = 512L * 1024
    }
}

object CourierFormatCheck {

    /**
     * Judges the answer to a made-up tracking number. The mappers read most unfamiliar
     * answers as "not found", so [expected] has to be in the raw reply as well.
     */
    fun judge(outcome: Outcome<TrackingSnapshot>, reply: Reply, expected: Regex): Verdict {
        val error = (outcome as? Outcome.Failure)?.error
        return noAnswer(reply) ?: if (error is DomainError.NotFound && expected.containsMatchIn(reply.body)) {
            Verdict(Health.OK, "says a made-up number isn't found")
        } else {
            unexpected(reply, "read as ${outcomeName(outcome)}")
        }
    }

    /** Judges the puzzle Xpressbees hands out before a lookup, without solving it. */
    fun judgePuzzle(reply: Reply): Verdict {
        noAnswer(reply)?.let { return it }
        val puzzle = runCatching { Json.parseToJsonElement(reply.body) }.getOrNull() as? JsonObject
        return if (puzzle != null && puzzle.keys.containsAll(PUZZLE_FIELDS)) {
            Verdict(Health.OK, "still offers its puzzle in the known form (lookups aren't checked)")
        } else {
            unexpected(reply, "not the known puzzle")
        }
    }

    private fun noAnswer(reply: Reply): Verdict? = when {
        reply.failure is UnknownHostException ->
            Verdict(Health.CHANGED, "the address no longer exists")
        reply.failure != null ->
            Verdict(Health.NOT_CHECKED, "couldn't connect (${reply.failure.javaClass.simpleName})")
        reply.code in REFUSED || (reply.code ?: 0) >= SERVER_ERROR ->
            Verdict(Health.NOT_CHECKED, "answered HTTP ${reply.code}")
        else -> null
    }

    private fun unexpected(reply: Reply, readAs: String) =
        Verdict(Health.CHANGED, "unexpected answer: HTTP ${reply.code}, $readAs, ${shapeOf(reply.body)}")

    /** Field names and types only. Values never reach a log. */
    fun shapeOf(body: String): String {
        val text = body.trim()
        if (text.isEmpty()) return "empty"
        if (text.startsWith("<")) return "a web page"
        val root = runCatching { Json.parseToJsonElement(text) }.getOrNull()
        return if (root is JsonObject || root is JsonArray) "JSON ${shapeOf(root)}" else "plain text"
    }

    private fun shapeOf(element: JsonElement): String = when (element) {
        is JsonObject -> element.entries.joinToString(prefix = "{", postfix = "}") { (key, value) ->
            "$key: ${shapeOf(value)}"
        }
        is JsonArray -> element.firstOrNull()?.let { "[${shapeOf(it)}]" } ?: "[]"
        JsonNull -> "null"
        is JsonPrimitive -> if (element.isString) "text" else "value"
    }

    private fun outcomeName(outcome: Outcome<TrackingSnapshot>): String = when (outcome) {
        is Outcome.Success -> "a real package"
        is Outcome.Failure -> outcome.error.javaClass.simpleName
    }

    private val PUZZLE_FIELDS = setOf("algorithm", "challenge", "salt", "signature")
    private val REFUSED = setOf(401, 403, 429)
    private const val SERVER_ERROR = 500
}
