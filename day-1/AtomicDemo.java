import java.util.concurrent.atomic.AtomicInteger;

/** Demonstrates thread-safe counter updates using AtomicInteger. */
public class AtomicDemo {

    // Keep an atomic counter shared by both worker threads.
    private static final AtomicInteger counter = new AtomicInteger();

    /** Runs two atomic increment tasks and prints the final value. */
    public static void main(String[] args) throws InterruptedException {
        // Define a task that atomically increments the shared counter.
        Runnable task = () -> {
            // Perform ten thousand atomic increments from each worker.
            for (int i = 0; i < 10000; i++) {
                // Atomically add one and return the updated value.
                counter.incrementAndGet();
            }
        };

        // Create two threads that share the same atomic counter.
        Thread t1 = new Thread(task);
        Thread t2 = new Thread(task);

        // Start both workers so their atomic increments run concurrently.
        t1.start();
        t2.start();

        // Wait until both workers have completed.
        t1.join();
        t2.join();

        // Read and print the final counter value safely.
        System.out.println(counter.get());
    }
}
