/** Avoids deadlock by acquiring shared monitors in the same order in both threads. */
public class LockOrderingDemo {
    /** Acquires both monitors in a consistent order and reports completion. */
    private static void doWork(Object first, Object second) {
        synchronized (first) {
            synchronized (second) {
                System.out.println(Thread.currentThread().getName() + " acquired both locks");
            }
        }
    }

    /** Runs two workers that use the same lock order. */
    public static void main(String[] args) throws InterruptedException {
        Object firstLock = new Object();
        Object secondLock = new Object();
        // Both workers must use firstLock before secondLock.
        Thread first = new Thread(() -> doWork(firstLock, secondLock), "Worker-A");
        Thread second = new Thread(() -> doWork(firstLock, secondLock), "Worker-B");
        first.start();
        second.start();
        // Wait for both workers to complete their critical sections.
        first.join();
        second.join();
        System.out.println("Both workers finished");
    }
}
