import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Creates and detects an intentional intrinsic-monitor deadlock using daemon threads. */
public class DeadlockDemo {
    /** Acquires two monitors in the supplied order after both workers hold their first. */
    private static void acquireLocks(Object first, Object second, CountDownLatch firstLocks) {
        synchronized (first) {
            // Wait until each worker owns one of the two monitors.
            firstLocks.countDown();
            try {
                firstLocks.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            // Opposite acquisition orders make both workers block here.
            synchronized (second) {
                System.out.println("Both locks acquired");
            }
        }
    }

    /** Creates a deadlock, identifies it, and exits without leaving live user threads. */
    public static void main(String[] args) throws InterruptedException {
        Object firstLock = new Object();
        Object secondLock = new Object();
        CountDownLatch firstLocks = new CountDownLatch(2);
        Thread first = new Thread(() -> acquireLocks(firstLock, secondLock, firstLocks), "Deadlock-A");
        Thread second = new Thread(() -> acquireLocks(secondLock, firstLock, firstLocks), "Deadlock-B");
        // Daemon workers allow the demonstration process to exit once main returns.
        first.setDaemon(true);
        second.setDaemon(true);
        first.start();
        second.start();

        ThreadMXBean threads = ManagementFactory.getThreadMXBean();
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        // Give the workers time to enter their monitor deadlock.
        while (System.nanoTime() < deadline) {
            long[] ids = threads.findMonitorDeadlockedThreads();
            if (ids != null) {
                ThreadInfo[] details = threads.getThreadInfo(ids);
                boolean foundFirst = false;
                boolean foundSecond = false;
                for (ThreadInfo detail : details) {
                    if (detail != null) {
                        foundFirst |= detail.getThreadName().equals(first.getName());
                        foundSecond |= detail.getThreadName().equals(second.getName());
                    }
                }
                if (foundFirst && foundSecond) {
                    System.out.println("Deadlock detected: Deadlock-A and Deadlock-B");
                    return;
                }
            }
            Thread.sleep(10);
        }
        throw new IllegalStateException("Monitor deadlock was not detected within five seconds");
    }
}
