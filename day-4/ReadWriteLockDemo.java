import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/** Protects a product catalog with separate read and write locks. */
public class ReadWriteLockDemo {
    private final Map<String, Integer> prices = new HashMap<>();
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    /** Updates a price exclusively. */
    public void updatePrice(String product, int price) {
        if (product == null || price < 0) {
            throw new IllegalArgumentException("Product must be non-null and price non-negative");
        }
        lock.writeLock().lock();
        try {
            prices.put(product, price);
        } finally {
            lock.writeLock().unlock();
        }
    }

    /** Reads a price while permitting other readers to proceed. */
    public Integer getPrice(String product) {
        lock.readLock().lock();
        try {
            return prices.get(product);
        } finally {
            lock.readLock().unlock();
        }
    }

    /** Starts three readers after publishing a catalog entry. */
    public static void main(String[] args) throws InterruptedException {
        ReadWriteLockDemo catalog = new ReadWriteLockDemo();
        catalog.updatePrice("Laptop", 75_000);
        Runnable read = () -> System.out.println(Thread.currentThread().getName()
                + " price: " + catalog.getPrice("Laptop"));
        Thread[] readers = {new Thread(read, "Reader-1"), new Thread(read, "Reader-2"),
                new Thread(read, "Reader-3")};
        for (Thread reader : readers) {
            reader.start();
        }
        for (Thread reader : readers) {
            reader.join();
        }
    }
}
