import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;

/** Aggregates independent service calls concurrently on three platform workers. */
public class CompletableFutureDemo {
    /** Waits for every service result and reports the combined summary. */
    public static void main(String[] args) {
        long start = System.nanoTime();
        try (var executor = Executors.newFixedThreadPool(3)) {
            CompletableFuture<String> customer = CompletableFuture.supplyAsync(
                    () -> OrderServices.call(OrderServices::fetchCustomer), executor);
            CompletableFuture<String> orders = CompletableFuture.supplyAsync(
                    () -> OrderServices.call(OrderServices::fetchOrders), executor);
            CompletableFuture<String> payment = CompletableFuture.supplyAsync(
                    () -> OrderServices.call(OrderServices::fetchPayment), executor);

            // allOf completes only after all three operations have completed.
            CompletableFuture.allOf(customer, orders, payment).join();
            OrderServices.printSummary(customer.join(), orders.join(), payment.join(), start);
        }
    }
}
