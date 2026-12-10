/** Demonstrates how unsynchronized increments can lose updates between threads. */
public class RaceConditionDemo {

    // Both worker threads access this shared, non-thread-safe counter.
    private static int counter = 0;

    /** Runs two concurrent increment tasks and prints their shared result. */
    public static void main(String[] args) throws InterruptedException {
        // Define a task that increments the shared counter repeatedly.
        Runnable task = () -> {
            // Perform ten thousand increments from each worker.
            for (int i = 0; i < 10000; i++) {
                // This read-modify-write operation is not atomic.
                counter++;
            }
        };

        // Create two threads that will race to update the same counter.
        Thread t1 = new Thread(task);
        Thread t2 = new Thread(task);

        // Start both increments concurrently.
        t1.start();
        t2.start();

        // Wait until both threads have completed their increments.
        t1.join();
        t2.join();

        // Print the result, which may be less than 20000 due to lost updates.
        System.out.println(counter);
    }
}
