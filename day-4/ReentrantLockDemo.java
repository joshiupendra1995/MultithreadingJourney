import java.util.concurrent.locks.ReentrantLock;

/** Protects a bank balance with an explicitly managed reentrant lock. */
public class ReentrantLockDemo {
    private final ReentrantLock lock = new ReentrantLock();
    private int balance = 10_000;

    /** Withdraws a positive amount if sufficient funds are available. */
    public boolean withdraw(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
        lock.lock();
        try {
            if (balance < amount) {
                return false;
            }
            balance -= amount;
            return true;
        } finally {
            // Every successful lock acquisition must have a matching unlock.
            lock.unlock();
        }
    }

    /** Reads the balance under the same lock used for updates. */
    public int getBalance() {
        lock.lock();
        try {
            return balance;
        } finally {
            lock.unlock();
        }
    }

    /** Runs two competing withdrawals against the same account. */
    public static void main(String[] args) throws InterruptedException {
        ReentrantLockDemo account = new ReentrantLockDemo();
        Runnable task = () -> System.out.println(Thread.currentThread().getName()
                + (account.withdraw(7_000) ? " withdrew 7000" : " insufficient balance"));
        Thread first = new Thread(task, "Customer-A");
        Thread second = new Thread(task, "Customer-B");
        first.start();
        second.start();
        first.join();
        second.join();
        System.out.println("Final balance: " + account.getBalance());
    }
}
