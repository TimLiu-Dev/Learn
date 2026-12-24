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

class Ex15PaymentOutboxTest {

    private val bank = FakeBank()
    private var keyNumber = 0
    private val outbox = PaymentOutbox(bank, newKey = { "key-${++keyNumber}" })

    @Test
    fun `sends waiting payments in order`() {
        outbox.add(500)
        outbox.add(700)
        assertThat(outbox.waitingCount).isEqualTo(2)

        assertThat(outbox.flush()).isEqualTo(2)

        assertThat(bank.charged).containsExactly(entry("key-1", 500), entry("key-2", 700))
        assertThat(outbox.waitingCount).isEqualTo(0)
    }

    @Test
    fun `a retry after a timeout does not charge twice`() {
        outbox.add(500)
        bank.lostAnswers += 1

        assertThat(outbox.flush()).isEqualTo(0)
        assertThat(outbox.waitingCount).isEqualTo(1)
        assertThat(outbox.flush()).isEqualTo(1)

        assertThat(bank.callCount).isEqualTo(2)
        assertThat(bank.charged).containsExactly(entry("key-1", 500))
    }

    @Test
    fun `stops at the first timeout and keeps the rest`() {
        outbox.add(500)
        outbox.add(700)
        outbox.add(900)
        bank.lostAnswers += 2

        assertThat(outbox.flush()).isEqualTo(1)

        assertThat(bank.callCount).isEqualTo(2)
        assertThat(outbox.waitingCount).isEqualTo(2)
    }

    @Test
    fun `a confirmed payment is not sent again`() {
        outbox.add(500)
        outbox.flush()

        assertThat(outbox.flush()).isEqualTo(0)
        assertThat(bank.callCount).isEqualTo(1)
    }

    @Test
    fun `two payments of the same amount are both charged`() {
        outbox.add(500)
        outbox.add(500)

        outbox.flush()

        assertThat(bank.charged).hasSize(2)
    }
}
