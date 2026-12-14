import java.util.concurrent.atomic.AtomicStampedReference;

public class Stamp {
    public static void main(String[] args) {
        AtomicStampedReference<Integer> ref = new AtomicStampedReference<>(1000, 0);
        boolean swapped = ref.compareAndSet(1000, 2000, 0, 1);
        System.out.println(swapped + " " + ref.getReference() + " " + ref.getStamp());
    }
}
