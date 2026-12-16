import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/** Processes ten orders with three reusable platform threads. */
public class FixedThreadPoolDemo {
    /** Submits the orders and reports completion only after all tasks succeed. */
    public static void main(String[] args) throws InterruptedException, ExecutionException {
        List<Future<?>> orders = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(3)) {
            for (int i = 1; i <= 10; i++) {
                int orderId = i;
                orders.add(executor.submit(() -> {
                    System.out.println("Processing order " + orderId + " by "
                            + Thread.currentThread().getName());
                    // This sleep simulates an operation that occupies a worker.
                    TimeUnit.SECONDS.sleep(2);
                    return null;
                }));
            }
            // Observe task failures rather than silently discarding their futures.
            for (Future<?> order : orders) {
                order.get();
            }
        }
        System.out.println("All orders completed");
    }
}
