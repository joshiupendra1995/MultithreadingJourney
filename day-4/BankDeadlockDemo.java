import java.lang.management.ManagementFactory;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Reproduces an account-lock deadlock using daemon platform threads. */
public class BankDeadlockDemo {
    /** Acquires account monitors in the caller's order, creating a circular wait. */
    private static void transfer(Object first, Object second, CountDownLatch acquired) {
        synchronized (first) {
            System.out.println(Thread.currentThread().getName() + " acquired first account");
            acquired.countDown();
            try {
                acquired.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            System.out.println(Thread.currentThread().getName() + " waiting for second account");
            synchronized (second) {
                throw new IllegalStateException("Unexpectedly acquired both locks");
            }
        }
    }

    /** Detects the deadlock and optionally holds the process open for a thread dump. */
    public static void main(String[] args) throws InterruptedException {
        if (args.length > 1 || (args.length == 1 && !args[0].equals("--inspect"))) {
            throw new IllegalArgumentException("Usage: BankDeadlockDemo [--inspect]");
        }
        Object accountA = new Object();
        Object accountB = new Object();
        CountDownLatch acquired = new CountDownLatch(2);
        Thread first = new Thread(() -> transfer(accountA, accountB, acquired), "Transaction-1");
        Thread second = new Thread(() -> transfer(accountB, accountA, acquired), "Transaction-2");
        // Daemon threads let this illustrative process exit despite the deadlock.
        first.setDaemon(true);
        second.setDaemon(true);
        first.start();
        second.start();
        var bean = ManagementFactory.getThreadMXBean();
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            long[] ids = bean.findMonitorDeadlockedThreads();
            if (ids != null && ids.length >= 2) {
                System.out.println("Deadlock detected between transactions");
                if (args.length == 1) {
                    // Allow time for jcmd to capture the running process.
                    System.out.println("PID: " + ProcessHandle.current().pid() + " (available for 30 seconds)");
                    Thread.sleep(30_000);
                }
                return;
            }
            Thread.sleep(10);
        }
        throw new IllegalStateException("Deadlock was not detected within five seconds");
    }
}
