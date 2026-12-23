package proof;
import org.openjdk.jcstress.annotations.*;
import org.openjdk.jcstress.infra.results.II_Result;
import static org.openjdk.jcstress.annotations.Expect.*;
@JCStressTest @State
@Outcome(id = {"0, 1", "1, 0", "1, 1"}, expect = ACCEPTABLE, desc = "Normal interleaving")
@Outcome(id = "0, 0", expect = ACCEPTABLE_INTERESTING, desc = "Both reads missed the other write")
public class VolatileStoreBuffer {
  volatile int x, y;
  @Actor public void a(II_Result r) { x = 1; r.r1 = y; }
  @Actor public void b(II_Result r) { y = 1; r.r2 = x; }
}
