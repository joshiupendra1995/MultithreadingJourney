/** Prevents transfer deadlock by acquiring account locks in a stable order. */
public class BankTransferDemo {
    /** Holds an immutable ordering key and a balance guarded by the account monitor. */
    private static final class Account {
        private final int id;
        private int balance;

        private Account(int id, int balance) {
            this.id = id;
            this.balance = balance;
        }
    }

    /** Transfers between distinct accounts while always locking the lower ID first. */
    private static void transfer(Account from, Account to, int amount) {
        if (from == to || from.id == to.id || amount <= 0) {
            throw new IllegalArgumentException("Accounts must be distinct with unique IDs; amount must be positive");
        }
        Account first = from.id < to.id ? from : to;
        Account second = from.id < to.id ? to : from;
        synchronized (first) {
            synchronized (second) {
                if (from.balance < amount) {
                    throw new IllegalStateException("Insufficient funds");
                }
                // Calculate first so overflow cannot leave a partial transfer.
                int newBalance = Math.addExact(to.balance, amount);
                from.balance -= amount;
                to.balance = newBalance;
            }
        }
    }

    /** Performs opposite-direction transfers without reversing the lock order. */
    public static void main(String[] args) throws InterruptedException {
        Account accountA = new Account(1, 10_000);
        Account accountB = new Account(2, 10_000);
        // Future.get propagates task failures rather than silently printing a successful result.
        try (var executor = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> transfer(accountA, accountB, 5_000));
            var second = executor.submit(() -> transfer(accountB, accountA, 3_000));
            try {
                first.get();
                second.get();
            } catch (java.util.concurrent.ExecutionException e) {
                throw new IllegalStateException("Transfer failed", e.getCause());
            }
        }
        System.out.println("Account A: " + accountA.balance);
        System.out.println("Account B: " + accountB.balance);
        System.out.println("Both transfers completed");
    }
}
