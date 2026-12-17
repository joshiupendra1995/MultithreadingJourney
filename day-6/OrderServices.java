import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;

/** Provides simulated independent service calls shared by the aggregation examples. */
final class OrderServices {
    private OrderServices() {
    }

    /** Simulates fetching the customer. */
    static String fetchCustomer() throws InterruptedException {
        Thread.sleep(1000);
        return "Customer: Rahul";
    }

    /** Simulates fetching the orders. */
    static String fetchOrders() throws InterruptedException {
        Thread.sleep(2000);
        return "Orders: 5";
    }

    /** Simulates fetching the payment status. */
    static String fetchPayment() throws InterruptedException {
        Thread.sleep(1500);
        return "Payment: SUCCESS";
    }

    /** Adapts an interruptible service call to a CompletableFuture supplier. */
    static String call(InterruptibleCall action) {
        try {
            return action.run();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CompletionException("Service call interrupted", e);
        }
    }

    /** Prints a completed aggregation and its elapsed time. */
    static void printSummary(String customer, String orders, String payment, long started) {
        System.out.println(customer);
        System.out.println(orders);
        System.out.println(payment);
        System.out.println("Total time: " + TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started) + " ms");
    }

    /** Represents a service call that can be interrupted. */
    @FunctionalInterface
    interface InterruptibleCall {
        String run() throws InterruptedException;
    }
}
