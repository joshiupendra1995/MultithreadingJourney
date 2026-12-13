import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

/** Demonstrates a timed acquisition without relying on thread scheduling order. */
public class TryLockDemo {
    /** Holds a lock until a competing timed attempt has completed. */
    public static void main(String[] args) throws InterruptedException {
        ReentrantLock lock = new ReentrantLock();
        CountDownLatch ownerReady = new CountDownLatch(1);
        CountDownLatch releaseOwner = new CountDownLatch(1);
        Thread owner = new Thread(() -> {
            lock.lock();
            try {
                ownerReady.countDown();
                try {
                    releaseOwner.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    System.err.println("Owner interrupted while waiting for release");
                }
            } finally {
                lock.unlock();
            }
        }, "Owner");
        owner.start();
        try {
            ownerReady.await();
            // The owner retains the lock until this timed attempt completes.
            if (lock.tryLock(200, TimeUnit.MILLISECONDS)) {
                try {
                    throw new IllegalStateException("Lock acquired while owner held it");
                } finally {
                    lock.unlock();
                }
            }
            System.out.println("Timed out waiting for lock");
        } finally {
            releaseOwner.countDown();
            owner.join();
        }
        // A later attempt succeeds after the owner has released the lock.
        if (!lock.tryLock(1, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Lock was not released");
        }
        try {
            System.out.println("Acquired lock after release");
        } finally {
            lock.unlock();
        }
    }
}
