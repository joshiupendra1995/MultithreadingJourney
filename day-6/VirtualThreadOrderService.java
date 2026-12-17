import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;

/** Aggregates independent service calls using a virtual thread per task. */
public class VirtualThreadOrderService {
    /** Retrieves the three task results using ordinary blocking Future.get calls. */
    public static void main(String[] args) throws InterruptedException, ExecutionException {
        long start = System.nanoTime();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var customer = executor.submit(OrderServices::fetchCustomer);
            var orders = executor.submit(OrderServices::fetchOrders);
            var payment = executor.submit(OrderServices::fetchPayment);
            // Future.get propagates service failures instead of reporting a partial success.
            OrderServices.printSummary(customer.get(), orders.get(), payment.get(), start);
        }
    }
}
