/** Contrasts unsafe publication with publication through a volatile flag. */
public class ReorderingDemo {
    // These fields have no synchronization between their writer and reader.
    private int value = 0;
    private boolean initialized = false;
    // This pair uses a volatile flag to publish the preceding ordinary write.
    private int safeValue = 0;
    private volatile boolean safelyInitialized = false;

    /** Takes one concurrent snapshot of both publication examples. */
    public static void main(String[] args) throws InterruptedException {
        // Share one instance between the writer and reader.
        ReorderingDemo demo = new ReorderingDemo();
        // The writer initializes each value before setting its corresponding flag.
        Thread writer = new Thread(() -> {
            demo.value = 42;
            demo.initialized = true;
            demo.safeValue = 42;
            demo.safelyInitialized = true;
        });
        // The reader checks each flag once without waiting for the writer.
        Thread reader = new Thread(() -> {
            // A true plain flag does not guarantee visibility of the value write.
            if (demo.initialized) {
                System.out.println("Plain flag: value = " + demo.value);
            } else {
                System.out.println("Plain flag: not observed");
            }
            // Seeing the volatile write guarantees visibility of the earlier safeValue write.
            if (demo.safelyInitialized) {
                System.out.println("Volatile flag: value = " + demo.safeValue);
            } else {
                System.out.println("Volatile flag: not observed");
            }
        });
        // Starting the writer first does not guarantee it runs before the reader.
        writer.start();
        reader.start();
        // Wait for both snapshots to finish before the program exits.
        writer.join();
        reader.join();
    }
}
