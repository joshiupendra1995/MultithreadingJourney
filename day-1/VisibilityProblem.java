/** Demonstrates the visibility risk of sharing a non-volatile flag between threads. */
public class VisibilityProblem {

    // This ordinary shared field may not become visible to the worker promptly.
    private static boolean running = true;

    /** Starts a worker that waits for the main thread to clear the shared flag. */
    public static void main(String[] args) throws InterruptedException {
        // Create a worker that keeps checking the running flag.
        Thread worker = new Thread(() -> {
            // Without volatile or synchronization, this loop may not observe updates.
            while (running) {
                // Intentionally do no work while waiting for the flag to change.
            }

            // This message is printed only if the worker observes running == false.
            System.out.println("Stopped");
        });

        // Start the worker so it begins checking the flag.
        worker.start();

        // Let the worker run for two seconds before the main thread changes the flag.
        Thread.sleep(2000);

        // Clear the flag; this write is not guaranteed to be visible to the worker.
        running = false;
    }
}
