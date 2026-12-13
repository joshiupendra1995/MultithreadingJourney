import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

/** Illustrates contention between virtual threads using three counter implementations. */
public class VirtualThreadContentionDemo {
    private static final int TASKS = 1_000;
    private static final int INCREMENTS = 100;
    private static final int WARMUP_ROUNDS = 1;
    private static final int MEASURED_ROUNDS = 3;

    /** Exposes the counter operations needed by the demonstration. */
    private interface Counter {
        void increment();
        int get();
    }

    /** Protects a counter with its intrinsic monitor. */
    private static final class MonitorCounter implements Counter {
        private int value;
        public synchronized void increment() { value++; }
        public synchronized int get() { return value; }
    }

    /** Protects the same operation with an explicit reentrant lock. */
    private static final class LockCounter implements Counter {
        private final ReentrantLock lock = new ReentrantLock();
        private int value;
        public void increment() {
            lock.lock();
            try {
                value++;
            } finally {
                lock.unlock();
            }
        }
        public int get() {
            lock.lock();
            try {
                return value;
            } finally {
                lock.unlock();
            }
        }
    }

    /** Performs atomic counter updates without an explicit lock. */
    private static final class AtomicCounter implements Counter {
        private final AtomicInteger value = new AtomicInteger();
        public void increment() { value.incrementAndGet(); }
        public int get() { return value.get(); }
    }

    /** Creates virtual tasks, waits for their completion, and checks the result. */
    private static long run(Counter counter) throws InterruptedException, ExecutionException {
        long start = System.nanoTime();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<?>> tasks = new ArrayList<>(TASKS);
            for (int i = 0; i < TASKS; i++) {
                tasks.add(executor.submit(() -> {
                    for (int j = 0; j < INCREMENTS; j++) {
                        counter.increment();
                    }
                }));
            }
            // Future.get ensures task exceptions cannot be mistaken for success.
            for (Future<?> task : tasks) {
                task.get();
            }
        }
        long elapsed = System.nanoTime() - start;
        int expected = TASKS * INCREMENTS;
        if (counter.get() != expected) {
            throw new IllegalStateException("Expected " + expected + ", got " + counter.get());
        }
        return elapsed;
    }

    /** Warms up and reports repeated timings in rotating order. */
    public static void main(String[] args) throws InterruptedException, ExecutionException {
        for (int round = 0; round < WARMUP_ROUNDS + MEASURED_ROUNDS; round++) {
            long[] times = new long[3];
            for (int index = 0; index < times.length; index++) {
                int kind = (index + round) % times.length;
                Counter counter = switch (kind) {
                    case 0 -> new MonitorCounter();
                    case 1 -> new LockCounter();
                    default -> new AtomicCounter();
                };
                times[kind] = run(counter);
            }
            if (round >= WARMUP_ROUNDS) {
                System.out.printf("Round %d: synchronized %.3f ms, ReentrantLock %.3f ms, "
                                + "AtomicInteger %.3f ms; count %d each%n",
                        round - WARMUP_ROUNDS + 1, times[0] / 1_000_000.0,
                        times[1] / 1_000_000.0, times[2] / 1_000_000.0, TASKS * INCREMENTS);
            }
        }
    }
}
