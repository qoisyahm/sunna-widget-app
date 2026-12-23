package id.sunna.app.ai

import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.UnknownHostException

class AiFailureTest {
    private fun of(message: String) = AiFailure.of(RuntimeException(message))

    @Test fun overloadedServerIsNotAConnectionProblem() {
        assertEquals(AiFailure.BUSY, of("This model is currently experiencing high demand. Spikes in demand are usually temporary. Please try again later."))
        assertEquals(AiFailure.BUSY, of("The model is overloaded. Please try again later."))
        assertEquals(AiFailure.BUSY, of("Internal error encountered."))
    }

    @Test fun refusedInstall() = assertEquals(AiFailure.REFUSED, of("Firebase App Check token is invalid."))

    @Test fun quota() = assertEquals(AiFailure.QUOTA, of("You exceeded your current quota. Please try again later."))

    @Test fun offlineIsFoundInTheCause() =
        assertEquals(AiFailure.OFFLINE, AiFailure.of(RuntimeException("Something unexpected happened.", UnknownHostException("x"))))

    @Test fun anythingElse() = assertEquals(AiFailure.OTHER, of("Something unexpected happened."))
}
