/** Demonstrates protecting a shared counter with synchronized mutual exclusion. */
public class SynchronizedDemo {

    // Store the value shared by both worker threads.
    private static int counter = 0;

    /** Increments the counter while holding this class's monitor lock. */
    private static synchronized void increment() {
        // The lock ensures no other thread can increment at the same time.
        counter++;
    }

    /** Runs two synchronized increment tasks and prints the final value. */
    public static void main(String[] args) throws InterruptedException {
        // Define a task that calls the synchronized increment method repeatedly.
        Runnable task = () -> {
            // Request ten thousand individually protected increments.
            for (int i = 0; i < 10000; i++) {
                // Each call acquires the class lock before modifying the counter.
                increment();
            }
        };

        // Create two threads that share the same task and counter.
        Thread t1 = new Thread(task);
        Thread t2 = new Thread(task);

        // Start both workers; synchronized protects their updates.
        t1.start();
        t2.start();

        // Wait for both workers before reading the final value.
        t1.join();
        t2.join();

        // Print 20000 because every increment is performed under the lock.
        System.out.println(counter);
    }
}
