import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public class Pc {
    // pc.c's bounded buffer: one lock, two conditions, the same while loops.
    static class BoundedBuffer {
        private final int[] buf;
        private int head, count;
        private final ReentrantLock lock = new ReentrantLock();
        private final Condition notFull = lock.newCondition(), notEmpty = lock.newCondition();

        BoundedBuffer(int cap) { buf = new int[cap]; }

        void put(int x) throws InterruptedException {
            lock.lock();
            try {
                while (count == buf.length) notFull.await();     // pthread_cond_wait
                buf[(head + count) % buf.length] = x;
                count++;
                notEmpty.signal();                               // pthread_cond_signal
            } finally {
                lock.unlock();
            }
        }

        int take() throws InterruptedException {
            lock.lock();
            try {
                while (count == 0) notEmpty.await();
                int x = buf[head];
                head = (head + 1) % buf.length;
                count--;
                notFull.signal();
                return x;
            } finally {
                lock.unlock();
            }
        }
    }

    static final int N = 100_000;

    public static void main(String[] args) throws InterruptedException {
        BoundedBuffer b = new BoundedBuffer(4);
        long[] sums = new long[2];
        List<Thread> threads = new ArrayList<>();
        for (int p = 0; p < 2; p++)
            threads.add(Thread.ofVirtual().start(() -> {
                try { for (int i = 1; i <= N; i++) b.put(i); } catch (InterruptedException e) { throw new RuntimeException(e); }
            }));
        for (int c = 0; c < 2; c++) {
            int me = c;
            threads.add(Thread.ofVirtual().start(() -> {
                try { for (int i = 0; i < N; i++) sums[me] += b.take(); } catch (InterruptedException e) { throw new RuntimeException(e); }
            }));
        }
        for (Thread t : threads) t.join();
        long expected = 2L * N * (N + 1) / 2, got = sums[0] + sums[1];
        System.out.println("consumed " + got + ", expected " + expected + ": " + (got == expected ? "ok" : "WRONG"));

        // Virtual threads are user-level threads: many of them take turns on a few OS "carrier" threads.
        Set<String> carriers = ConcurrentHashMap.newKeySet();
        List<Thread> many = new ArrayList<>();
        for (int i = 0; i < 10_000; i++)
            many.add(Thread.ofVirtual().start(() -> {
                try { Thread.sleep(10); } catch (InterruptedException e) { return; }   // blocking unmounts it
                String s = Thread.currentThread().toString();                       // toString names the carrier
                carriers.add(s.substring(s.indexOf('@') + 1));
            }));
        for (Thread t : many) t.join();
        System.out.println("10000 virtual threads ran on " + carriers.size() + " carrier threads (varies by machine)");
    }
}
