import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Shows how task failures differ between execute and submit. */
public class ExecuteSubmitDemo {
    /** Observes an execute failure via a handler and a submit failure via Future.get. */
    public static void main(String[] args) throws InterruptedException {
        CountDownLatch observed = new CountDownLatch(1);
        // An execute task's uncaught exception can reach the worker's handler.
        try (var executor = Executors.newSingleThreadExecutor(task -> {
            Thread worker = new Thread(task, "executor-worker");
            worker.setUncaughtExceptionHandler((thread, error) -> {
                System.out.println("execute failure: " + error.getMessage());
                observed.countDown();
            });
            return worker;
        })) {
            executor.execute(() -> {
                throw new IllegalStateException("execute task failed");
            });
            observed.await();
            // submit captures the failure in the returned Future instead.
            Future<?> result = executor.submit(() -> {
                throw new IllegalStateException("submit task failed");
            });
            try {
                result.get();
                throw new IllegalStateException("Expected submit task to fail");
            } catch (ExecutionException e) {
                System.out.println("submit failure: " + e.getCause().getMessage());
            }
        }
    }
}
