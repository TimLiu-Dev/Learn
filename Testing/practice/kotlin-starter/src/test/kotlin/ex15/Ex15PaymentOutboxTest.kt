package ex15

import java.net.SocketTimeoutException
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.entry
import org.junit.jupiter.api.Test

/** A fake server that charges each key once, like the real one. */
class FakeBank : PaymentApi {
    val charged = mutableMapOf<String, Int>()
    var callCount = 0

    /** Numbers of the calls that are charged but whose answer gets lost on the way back. 1 is the first call. */
    val lostAnswers = mutableSetOf<Int>()

    override fun charge(idempotencyKey: String, amountCents: Int) {
        callCount++
        charged.putIfAbsent(idempotencyKey, amountCents)
        if (callCount in lostAnswers) throw SocketTimeoutException("no answer")
    }
}

/** Exercise 15. The code under test: production/src/main/kotlin/ex15/PaymentOutbox.kt */
class Ex15PaymentOutboxTest {

    private val bank = FakeBank()
    private var keyNumber = 0
    private val outbox = PaymentOutbox(bank, newKey = { "key-${++keyNumber}" })

    // Worked example: look at what the bank charged, not at which methods were called.
    @Test
    fun `sends a waiting payment`() {
        outbox.add(500)

        outbox.flush()

        assertThat(bank.charged).containsExactly(entry("key-1", 500))
    }

    // TODO
    //  - a retry after a timeout does not charge twice: bank.lostAnswers += 1, then flush two times
    //  - with three payments and a lost answer for the second one, flush returns 1,
    //    the third is not sent yet and two are still waiting
    //  - a confirmed payment is not sent again by the next flush
    //  - two payments of the same amount are two payments: both are charged
    //  Check the number that flush returns and waitingCount too.
}
