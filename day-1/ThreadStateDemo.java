/** Demonstrates observing a thread in its NEW, RUNNABLE, waiting, and terminated states. */
public class ThreadStateDemo {

    /** Prints the worker's state at several points in its lifecycle. */
    public static void main(String[] args) throws InterruptedException {
        // Create a thread whose task pauses for five seconds.
        Thread t = new Thread(() -> {
            // Sleep moves the started thread into the timed-waiting state.
            try {
                Thread.sleep(5000);
            } catch (InterruptedException e) {
                // Restore the interrupt status after the sleep was interrupted.
                Thread.currentThread().interrupt();
            }
        });

        // A newly constructed, not-yet-started thread is in the NEW state.
        System.out.println(t.getState());

        // Start the worker, transitioning it to a runnable state.
        t.start();

        // Print the worker's state shortly after it starts.
        System.out.println(t.getState());

        // Give the worker time to enter its timed sleep.
        Thread.sleep(1000);

        // Print the worker's state while it is expected to be sleeping.
        System.out.println(t.getState());

        // Wait until the worker finishes sleeping and terminates.
        t.join();

        // Print the final TERMINATED state.
        System.out.println(t.getState());
    }
}
