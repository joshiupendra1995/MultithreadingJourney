import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/** Demonstrates dependent composition and combining independent futures. */
public class CompletableFutureChainingDemo {
    /** Fetches an example customer ID asynchronously. */
    private static CompletableFuture<Integer> fetchCustomerId(Executor executor) {
        return CompletableFuture.supplyAsync(() -> 101, executor);
    }

    /** Fetches orders for the supplied customer asynchronously. */
    private static CompletableFuture<String> fetchOrders(int customerId, Executor executor) {
        return CompletableFuture.supplyAsync(() -> "Orders for customer " + customerId, executor);
    }

    /** Runs a dependent chain and combines two independently supplied values. */
    public static void main(String[] args) {
        try (var executor = Executors.newFixedThreadPool(3)) {
            CompletableFuture<String> response = fetchCustomerId(executor)
                    // Compose flattens the future returned by the dependent operation.
                    .thenCompose(customerId -> fetchOrders(customerId, executor))
                    // Apply transforms the result without creating a nested future.
                    .thenApply(orders -> "Response: " + orders);
            CompletableFuture<String> customer = CompletableFuture.supplyAsync(() -> "Customer: Rahul", executor);
            CompletableFuture<String> payment = CompletableFuture.supplyAsync(() -> "Payment: SUCCESS", executor);
            CompletableFuture<String> combined = customer.thenCombine(payment, (c, p) -> c + " | " + p);
            System.out.println(response.join());
            System.out.println("Combined: " + combined.join());
        }
    }
}
