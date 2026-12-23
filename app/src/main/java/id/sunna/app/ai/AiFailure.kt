package id.sunna.app.ai

import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.UnsupportedUserLocationException
import kotlinx.serialization.SerializationException
import java.io.IOException

/**
 * Why a request failed. The SDK drops the HTTP status and keeps only the server's message, so most cases are
 * told apart by text. [code] is shown on screen so a tester's screenshot says what happened.
 */
enum class AiFailure(val code: String) {
    REFUSED("A1"), QUOTA("K1"), BUSY("S1"), LOCATION("L1"), BLOCKED("J1"), TIMEOUT("T1"), OFFLINE("N1"), OTHER("X1");

    companion object {
        private val refused = Regex("(?i)app ?check|app attestation|\\b40[13]\\b")
        private val quota = Regex("(?i)\\b429\\b|quota|RESOURCE_EXHAUSTED")
        private val busy = Regex("(?i)\\b50[0234]\\b|overloaded|high demand|unavailable|internal error|try again later|deadline expired")

        fun of(e: Throwable): AiFailure {
            val chain = generateSequence(e) { it.cause }.take(8).toList()
            val text = chain.joinToString(" ") { it.message.orEmpty() }
            return when {
                chain.any { it is QuotaExceededException } -> QUOTA
                chain.any { it is UnsupportedUserLocationException } -> LOCATION
                chain.any { it is PromptBlockedException || it is ResponseStoppedException || it is SerializationException } -> BLOCKED
                chain.any { it is RequestTimeoutException } -> TIMEOUT
                chain.any { it is IOException } -> OFFLINE
                refused.containsMatchIn(text) -> REFUSED
                quota.containsMatchIn(text) -> QUOTA
                busy.containsMatchIn(text) -> BUSY
                else -> OTHER
            }
        }
    }
}
