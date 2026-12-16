import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Demonstrates CallerRunsPolicy when both the worker and queue are occupied. */
public class CallerRunsDemo {
    /** Forces a saturated executor to run a task on the submitting thread. */
    public static void main(String[] args) throws InterruptedException {
        CountDownLatch workerStarted = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        try (ThreadPoolExecutor executor = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(1), new ThreadPoolExecutor.CallerRunsPolicy())) {
            try {
                executor.execute(() -> {
                    workerStarted.countDown();
                    try {
                        release.await();
                        System.out.println("Worker task: " + Thread.currentThread().getName());
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        System.err.println("Worker interrupted");
                    }
                });
                workerStarted.await();
                // This task fills the only queue slot while the worker is held.
                executor.execute(() -> System.out.println("Queued task: " + Thread.currentThread().getName()));
                // The caller executes this task because the worker and queue are full.
                executor.execute(() -> System.out.println("Caller task: " + Thread.currentThread().getName()));
            } finally {
                release.countDown();
            }
        }
    }
}
