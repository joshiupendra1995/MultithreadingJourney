/** Demonstrates a volatile flag that safely communicates a stop request. */
public class VisibilityIssueFixed {
    // A volatile write happens-before subsequent reads of this same field.
    private static volatile boolean running = true;

    /** Starts a worker, publishes a stop request, and waits for it to finish. */
    public static void main(String[] args) throws InterruptedException {
        // The worker repeatedly reads the volatile flag.
        Thread worker = new Thread(() -> {
            // Exit when the worker observes the volatile write of false.
            while (running) {
                // Hint that the thread is deliberately spinning.
                Thread.onSpinWait();
            }
            // Report that the worker observed the stop request.
            System.out.println("Stopped");
        });

        // Start the worker before publishing the stop request.
        worker.start();
        // Let the worker spin briefly; sleep itself does not provide synchronization.
        Thread.sleep(2000);
        // Publish the flag change to subsequent volatile reads.
        running = false;
        // This line and the worker's message can appear in either order.
        System.out.println("Main changed flag");
        // Wait until the worker has finished.
        worker.join();
    }
}
