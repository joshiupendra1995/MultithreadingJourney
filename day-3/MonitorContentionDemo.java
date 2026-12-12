import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Demonstrates a thread blocked while another thread owns a monitor. */
public class MonitorContentionDemo {
    /** Coordinates a monitor owner and contender, then observes the contender's state. */
    public static void main(String[] args) throws InterruptedException {
        Object lock = new Object();
        // Signal only after the owner has entered the synchronized block.
        CountDownLatch acquired = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        Thread owner = new Thread(() -> {
            synchronized (lock) {
                acquired.countDown();
                try {
                    // Awaiting this latch does not release the object's monitor.
                    release.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }, "Monitor owner");
        Thread contender = new Thread(() -> {
            // This block cannot be entered until the owner releases the monitor.
            synchronized (lock) {
                System.out.println("Contender acquired monitor");
            }
        }, "Monitor contender");

        owner.start();
        try {
            // Bound the setup and observation so a failed demonstration does not hang.
            if (!acquired.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Owner did not acquire the monitor");
            }
            contender.start();
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            while (contender.getState() != Thread.State.BLOCKED && System.nanoTime() < deadline) {
                Thread.sleep(1);
            }
            if (contender.getState() != Thread.State.BLOCKED) {
                throw new IllegalStateException("Contender was not observed blocked");
            }
            System.out.println("Contender state: " + contender.getState());
        } finally {
            // Always release the owner, including if setup or observation fails.
            release.countDown();
            owner.join();
            contender.join();
        }
    }
}
