import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/** Provides an illustrative, non-JMH comparison of atomic and synchronized counters. */
public class CounterBenchmark {
    // Keep the workload identical for both counter implementations.
    private static final int THREADS = 2;
    private static final int INCREMENTS_PER_THREAD = 200000;
    private static final int WARMUP_ROUNDS = 2;
    private static final int MEASURED_ROUNDS = 4;

    /** Defines the operations needed by the benchmark. */
    private interface Counter {
        void increment();
        int get();
    }

    /** Implements the counter using an atomic read-modify-write operation. */
    private static class AtomicCounter implements Counter {
        // Store the shared value in an atomic variable.
        private final AtomicInteger value = new AtomicInteger();

        /** Adds one atomically. */
        public void increment() {
            value.incrementAndGet();
        }

        /** Returns the current atomic value. */
        public int get() {
            return value.get();
        }
    }

    /** Implements the same counter using the instance's monitor. */
    private static class SynchronizedCounter implements Counter {
        // Protect access to this value with the counter object's monitor.
        private int value;

        /** Adds one while holding the monitor. */
        public synchronized void increment() {
            value++;
        }

        /** Reads the value while holding the same monitor. */
        public synchronized int get() {
            return value;
        }
    }

    /** Runs a fresh counter with two workers and returns elapsed nanoseconds. */
    private static long run(Counter counter) throws InterruptedException {
        // Ensure both workers are ready before starting the timer.
        CountDownLatch ready = new CountDownLatch(THREADS);
        // Release both workers together to encourage contention.
        CountDownLatch start = new CountDownLatch(1);
        // Record an interrupted worker so it cannot produce a misleading result.
        AtomicReference<InterruptedException> failure = new AtomicReference<>();
        // Keep thread references so the main thread can join them.
        Thread[] workers = new Thread[THREADS];

        // Construct and start each worker before the timed section.
        for (int i = 0; i < workers.length; i++) {
            workers[i] = new Thread(() -> {
                // Signal readiness and wait for the shared start signal.
                ready.countDown();
                try {
                    start.await();
                } catch (InterruptedException e) {
                    // Preserve the interrupt and report the failure to the main thread.
                    Thread.currentThread().interrupt();
                    failure.compareAndSet(null, e);
                    return;
                }
                // Perform the same number of increments for each counter type.
                for (int j = 0; j < INCREMENTS_PER_THREAD; j++) {
                    counter.increment();
                }
            });
            workers[i].start();
        }

        try {
            // Wait until every worker is ready, then time the contested work and joins.
            ready.await();
            long startTime = System.nanoTime();
            start.countDown();
            for (Thread worker : workers) {
                worker.join();
            }
            long elapsed = System.nanoTime() - startTime;
            // Fail explicitly if a worker was interrupted or any increments were lost.
            if (failure.get() != null) {
                throw new IllegalStateException("A benchmark worker was interrupted", failure.get());
            }
            int expected = THREADS * INCREMENTS_PER_THREAD;
            int actual = counter.get();
            if (actual != expected) {
                throw new IllegalStateException("Expected " + expected + " increments, got " + actual);
            }
            return elapsed;
        } finally {
            // Never strand workers at the start gate if the main thread is interrupted.
            start.countDown();
        }
    }

    /** Warms up both implementations, then prints timings for alternating rounds. */
    public static void main(String[] args) throws InterruptedException {
        // Alternate the order to reduce systematic first-run bias.
        for (int round = 0; round < WARMUP_ROUNDS + MEASURED_ROUNDS; round++) {
            boolean atomicFirst = round % 2 == 0;
            long atomicTime;
            long synchronizedTime;
            if (atomicFirst) {
                atomicTime = run(new AtomicCounter());
                synchronizedTime = run(new SynchronizedCounter());
            } else {
                synchronizedTime = run(new SynchronizedCounter());
                atomicTime = run(new AtomicCounter());
            }
            // Do not include warmup rounds in the reported measurements.
            if (round >= WARMUP_ROUNDS) {
                System.out.printf("Round %d: atomic %.3f ms, synchronized %.3f ms; count %d each%n",
                        round - WARMUP_ROUNDS + 1, atomicTime / 1_000_000.0,
                        synchronizedTime / 1_000_000.0, THREADS * INCREMENTS_PER_THREAD);
            }
        }
    }
}
