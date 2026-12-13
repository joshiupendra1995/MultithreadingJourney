import java.util.concurrent.locks.ReentrantLock;

/** Shows how to select a fairness policy for a reentrant lock. */
public class FairLockDemo {
    /** Prints the configured policies; scheduling and acquisition order can still vary. */
    public static void main(String[] args) {
        ReentrantLock defaultLock = new ReentrantLock();
        ReentrantLock fairLock = new ReentrantLock(true);
        System.out.println("Default lock fair: " + defaultLock.isFair());
        System.out.println("Configured lock fair: " + fairLock.isFair());
    }
}
