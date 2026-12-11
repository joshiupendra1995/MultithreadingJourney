/** Demonstrates that a plain shared flag may not become visible to another thread. */
public class VisibilityIssue {
    // This field is deliberately not volatile, so its updates have no visibility guarantee.
    private static boolean running = true;

    /** Starts a worker and then changes the flag without synchronization. */
    public static void main(String[] args) throws InterruptedException {
        // The worker repeatedly reads the shared flag.
        Thread worker = new Thread(() -> {
            // This loop is allowed to run forever, even after the main thread writes false.
            while (running) {
                // Intentionally empty: there is no synchronization in this loop.
            }
            // This runs only if the worker observes the updated flag.
            System.out.println("Stopped");
        });

        // Start the worker before changing the flag.
        worker.start();
        // Give the worker time to enter its loop; sleep does not establish visibility.
        Thread.sleep(2000);
        // Write the stop flag without a happens-before relationship to the worker's reads.
        running = false;
        // Report the write; this does not synchronize with the worker's loop.
        System.out.println("Main changed flag");
    }
}
