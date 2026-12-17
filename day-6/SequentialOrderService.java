/** Runs the three simulated order-summary calls sequentially. */
public class SequentialOrderService {
    /** Measures the sum of the three service delays. */
    public static void main(String[] args) throws InterruptedException {
        long start = System.nanoTime();
        String customer = OrderServices.fetchCustomer();
        String orders = OrderServices.fetchOrders();
        String payment = OrderServices.fetchPayment();
        OrderServices.printSummary(customer, orders, payment, start);
    }
}
