package proof;
import org.openjdk.jmh.annotations.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.*;
@State(Scope.Benchmark) @BenchmarkMode(Mode.Throughput) @OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 2, time = 1) @Measurement(iterations = 3, time = 1) @Fork(1)
public class Counters {
  final AtomicLong atomic = new AtomicLong(); final LongAdder adder = new LongAdder(); long plain;
  @Benchmark public long atomicLong() { return atomic.incrementAndGet(); }
  @Benchmark public void longAdder() { adder.increment(); }
  @Benchmark public synchronized long locked() { return ++plain; }
}
