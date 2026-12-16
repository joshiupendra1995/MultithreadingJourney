import java.util.concurrent.TimeUnit;

/** Simulates waiting for an external service; no actual I/O is performed. */
public class IoBoundTask {
    /** Sleeps briefly to represent waiting for a response. */
    public static void main(String[] args) throws InterruptedException {
        System.out.println("Calling external service (simulated)");
        TimeUnit.SECONDS.sleep(2);
        System.out.println("Response received (simulated)");
    }
}
