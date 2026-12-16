import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/** Runs 10,000 simulated waits with a new virtual thread for each task. */
public class VirtualThreadExecutorDemo {
    /** Waits for every task and reports elapsed time. */
    public static void main(String[] args) throws InterruptedException, ExecutionException {
        long start = System.nanoTime();
        List<Future<?>> tasks = new ArrayList<>();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 10_000; i++) {
                tasks.add(executor.submit(() -> {
                    if (!Thread.currentThread().isVirtual()) {
                        throw new IllegalStateException("Expected a virtual thread");
                    }
                    TimeUnit.SECONDS.sleep(2);
                    return null;
                }));
            }
            // Future.get exposes failures and ensures every task completed.
            for (Future<?> task : tasks) {
                task.get();
            }
        }
        System.out.printf("Completed %d virtual tasks in %d ms%n", tasks.size(),
                TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start));
    }
}
