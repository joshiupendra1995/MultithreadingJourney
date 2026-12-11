/** Demonstrates the happens-before relationship established by a successful join. */
public class JoinDemo {
    // This plain field is safely read after joining the worker that writes it.
    private static int number = 0;

    /** Writes a value in a worker and reads it after the worker completes. */
    public static void main(String[] args) throws InterruptedException {
        // Create a worker that writes the shared value.
        Thread worker = new Thread(() -> {
            // This write happens-before the successful return from join below.
            number = 42;
        });
        // Start the worker.
        worker.start();
        // Wait for completion, making the worker's preceding actions visible here.
        worker.join();
        // Print 42; volatile is not needed for this read after join.
        System.out.println(number);
    }
}
