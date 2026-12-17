import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;

/** Combines CompletableFuture composition with a virtual-thread executor. */
public class CompletableFutureVirtualDemo {
    /** Fetches two independent values on virtual threads and combines them. */
    public static void main(String[] args) {
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            CompletableFuture<String> customer = CompletableFuture.supplyAsync(
                    () -> OrderServices.call(OrderServices::fetchCustomer), executor);
            CompletableFuture<String> payment = CompletableFuture.supplyAsync(
                    () -> OrderServices.call(OrderServices::fetchPayment), executor);
            System.out.println(customer.thenCombine(payment, (c, p) -> c + " | " + p).join());
        }
    }
}
