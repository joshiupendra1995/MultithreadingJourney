/** Demonstrates that volatile does not make a compound increment atomic. */
public class VolatileCounter {
    // Individual reads and writes are volatile, but counter++ is still a compound operation.
    private static volatile int counter = 0;

    /** Runs two concurrent increment tasks and prints their shared result. */
    public static void main(String[] args) throws InterruptedException {
        // Define the work that both threads will perform.
        Runnable task = () -> {
            // Each worker attempts ten thousand increments.
            for (int i = 0; i < 10000; i++) {
                // Another worker can update the counter between this read and write.
                counter++;
            }
        };
        // Create the two workers sharing the same volatile counter.
        Thread t1 = new Thread(task);
        Thread t2 = new Thread(task);
        // Run both workers concurrently.
        t1.start();
        t2.start();
        // Wait for their writes before inspecting the final value.
        t1.join();
        t2.join();
        // Lost updates may make this less than 20000, but 20000 is also possible.
        System.out.println(counter);
    }
}
