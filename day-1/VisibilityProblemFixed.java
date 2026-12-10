/** Demonstrates using volatile to make a shared stop flag visible between threads. */
public class VisibilityProblemFixed {

    // Volatile makes writes to this flag visible to other threads that read it.
    private static volatile boolean running = true;

    /** Starts a worker, clears its volatile stop flag, then waits for it to exit. */
    public static void main(String[] args) throws InterruptedException {
        // Create a worker that polls the shared volatile flag.
        Thread worker = new Thread(() -> {
            // Volatile ensures each loop check observes the latest flag value.
            while (running) {
                // Hint that this loop is a spin-wait, allowing runtime optimization.
                Thread.onSpinWait();
            }

            // Report that the worker observed the stop signal.
            System.out.println("Stopped");
        });

        // Start the worker so it begins polling the flag.
        worker.start();

        // Keep the worker active briefly before requesting it to stop.
        Thread.sleep(2000);

        // Publish the stop request to the worker through the volatile field.
        running = false;
        // Wait for the worker to observe the request and terminate.
        worker.join();
    }
}
