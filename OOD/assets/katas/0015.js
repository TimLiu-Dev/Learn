window.KOTLIN_KATAS = window.KOTLIN_KATAS || {};
window.KOTLIN_KATAS['0015'] = {
  starter: String.raw`
class InProgress(key: String) : IllegalStateException("$key is already running")

class Step(val name: String, val execute: () -> Unit, val compensate: () -> Unit)

enum class SagaStatus { SUCCEEDED, COMPENSATED, COMPENSATION_FAILED }
data class SagaResult(val status: SagaStatus, val compensated: List<String>, val stuck: List<String>, val error: String?)

// Same key again: returns the first result without running steps; InProgress if still running.
// A step fails: undo completed steps in reverse. An undo fails: list it in stuck and keep going.
class SagaEngine {
    fun run(key: String, steps: List<Step>): SagaResult = TODO()
}
`,
  solution: String.raw`
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap

class InProgress(key: String) : IllegalStateException("$key is already running")

class Step(val name: String, val execute: () -> Unit, val compensate: () -> Unit)

enum class SagaStatus { SUCCEEDED, COMPENSATED, COMPENSATION_FAILED }
data class SagaResult(val status: SagaStatus, val compensated: List<String>, val stuck: List<String>, val error: String?)

class SagaEngine {
    // Presence of the key is the claim; a completed future is the stored result.
    private val runs = ConcurrentHashMap<String, CompletableFuture<SagaResult>>()

    fun run(key: String, steps: List<Step>): SagaResult {
        val mine = CompletableFuture<SagaResult>()
        val existing = runs.putIfAbsent(key, mine) // atomic: exactly one caller wins
        if (existing != null) return existing.getNow(null) ?: throw InProgress(key)
        return execute(steps).also { mine.complete(it) }
    }

    private fun execute(steps: List<Step>): SagaResult {
        val done = mutableListOf<Step>()
        for (step in steps) {
            val error = runCatching(step.execute).exceptionOrNull()
            if (error != null) return rollBack(done, error)
            done += step
        }
        return SagaResult(SagaStatus.SUCCEEDED, emptyList(), emptyList(), null)
    }

    private fun rollBack(done: List<Step>, cause: Throwable): SagaResult {
        val (ok, stuck) = done.asReversed().partition { runCatching(it.compensate).isSuccess }
        val status = if (stuck.isEmpty()) SagaStatus.COMPENSATED else SagaStatus.COMPENSATION_FAILED
        return SagaResult(status, ok.map { it.name }, stuck.map { it.name }, cause.message)
    }
}
`,
  tests: String.raw`
import java.util.concurrent.atomic.AtomicInteger

fun main() {
    test("Success is stored and replayed without running again") {
        val e = SagaEngine(); var runs = 0
        val steps = listOf(Step("charge", { runs++ }, { }))
        val first = e.run("k", steps)
        expectEquals(SagaStatus.SUCCEEDED, first.status)
        expectEquals(first, e.run("k", steps))
        expectEquals(1, runs)
    }
    test("Failure undoes completed steps in reverse") {
        val trace = mutableListOf<String>()
        val r = SagaEngine().run("k", listOf(
            Step("seat", { trace += "F1" }, { trace += "C1" }),
            Step("card", { trace += "F2" }, { trace += "C2" }),
            Step("ticket", { error("printer") }, { trace += "C3" })))
        expectEquals(listOf("F1", "F2", "C2", "C1"), trace)
        expectEquals(SagaResult(SagaStatus.COMPENSATED, listOf("card", "seat"), emptyList(), "printer"), r)
    }
    test("A stuck undo is reported and the rest still run") {
        val r = SagaEngine().run("k", listOf(
            Step("one", { }, { }), Step("two", { }, { error("refund down") }), Step("three", { error("boom") }, { })))
        expectEquals(SagaResult(SagaStatus.COMPENSATION_FAILED, listOf("one"), listOf("two"), "boom"), r)
    }
    test("Concurrent duplicates never charge twice") {
        repeat(50) {
            val e = SagaEngine(); val charges = AtomicInteger()
            val steps = listOf(Step("charge", { charges.incrementAndGet(); Thread.sleep(1) }, { }))
            race(6) { try { e.run("k", steps) } catch (_: InProgress) { } }
            expectEquals(1, charges.get(), "charges")
        }
    }
}
`
};
