import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

/** Reserves limited stock with timed, interruptible lock acquisition. */
public class InventoryReservationDemo {
    /** Distinguishes unavailable stock from failure to acquire the lock in time. */
    public enum Result { SUCCESS, REJECTED, TIMED_OUT }

    private final ReentrantLock lock = new ReentrantLock();
    private int stock = 10;

    /** Attempts to reserve a positive quantity within the specified lock timeout. */
    public Result reserve(int quantity, long timeout, TimeUnit unit) throws InterruptedException {
        if (quantity <= 0 || timeout < 0 || unit == null) {
            throw new IllegalArgumentException("Invalid quantity, timeout, or time unit");
        }
        if (!lock.tryLock(timeout, unit)) {
            return Result.TIMED_OUT;
        }
        try {
            if (stock < quantity) {
                return Result.REJECTED;
            }
            stock -= quantity;
            return Result.SUCCESS;
        } finally {
            lock.unlock();
        }
    }

    /** Returns the current stock under the inventory lock. */
    public int getStock() {
        lock.lock();
        try {
            return stock;
        } finally {
            lock.unlock();
        }
    }

    /** Runs five concurrent requests, including a deliberately timed-out request. */
    public static void main(String[] args) throws InterruptedException, ExecutionException {
        InventoryReservationDemo inventory = new InventoryReservationDemo();
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Result>> results = new ArrayList<>();
        try (var executor = Executors.newFixedThreadPool(5)) {
            // Hold the lock so the first request can demonstrate a controlled timeout.
            inventory.lock.lock();
            try {
                for (int i = 0; i < 5; i++) {
                    final int customer = i + 1;
                    results.add(executor.submit(() -> {
                        start.await();
                        // The first timeout is deliberately shorter than the others.
                        Result result = inventory.reserve(3, customer == 1 ? 200 : 10_000,
                                TimeUnit.MILLISECONDS);
                        System.out.println("Customer-" + customer + ": " + result);
                        return result;
                    }));
                }
                start.countDown();
                if (results.get(0).get() != Result.TIMED_OUT) {
                    throw new IllegalStateException("Expected the first request to time out");
                }
            } finally {
                // Release the other four requests even if submission or waiting fails.
                start.countDown();
                inventory.lock.unlock();
            }
            // Surface any task failures and ensure all requests are complete.
            for (Future<Result> result : results) {
                result.get();
            }
        }
        System.out.println("Remaining stock: " + inventory.getStock());
    }
}
