import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/** Runs dependency-free checks for the Day 4 shared-state examples. */
public class Day4Checks {
    /** Checks that competing withdrawals and reservations preserve their invariants. */
    public static void main(String[] args) throws Exception {
        ReentrantLockDemo account = new ReentrantLockDemo();
        InventoryReservationDemo inventory = new InventoryReservationDemo();
        CountDownLatch start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(10)) {
            List<Future<Boolean>> withdrawals = new ArrayList<>();
            List<Future<InventoryReservationDemo.Result>> reservations = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                withdrawals.add(executor.submit(() -> {
                    start.await();
                    return account.withdraw(7_000);
                }));
                reservations.add(executor.submit(() -> {
                    start.await();
                    return inventory.reserve(3, 10, TimeUnit.SECONDS);
                }));
            }
            start.countDown();
            int successfulWithdrawals = 0;
            int successfulReservations = 0;
            int rejectedReservations = 0;
            for (Future<Boolean> withdrawal : withdrawals) {
                if (withdrawal.get()) {
                    successfulWithdrawals++;
                }
            }
            for (Future<InventoryReservationDemo.Result> reservation : reservations) {
                switch (reservation.get()) {
                    case SUCCESS -> successfulReservations++;
                    case REJECTED -> rejectedReservations++;
                    case TIMED_OUT -> throw new AssertionError("Unexpected reservation timeout");
                }
            }
            if (successfulWithdrawals != 1 || account.getBalance() != 3_000
                    || successfulReservations != 3 || rejectedReservations != 2 || inventory.getStock() != 1) {
                throw new AssertionError("Concurrent balance or inventory invariant violated");
            }
        }
        ReadWriteLockDemo catalog = new ReadWriteLockDemo();
        catalog.updatePrice("Laptop", 75_000);
        if (!Integer.valueOf(75_000).equals(catalog.getPrice("Laptop"))
                || catalog.getPrice("Missing") != null) {
            throw new AssertionError("Catalog read/write failed");
        }
        System.out.println("Day 4 invariant checks passed");
    }
}
