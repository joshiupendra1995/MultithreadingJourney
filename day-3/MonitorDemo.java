/** Demonstrates synchronized blocks, methods, and reentrant monitor acquisition. */
public class MonitorDemo {
    // Both workers protect this counter with the same private monitor.
    private final Object lock = new Object();
    private int count;

    /** Increments the counter while holding the private monitor. */
    private void increment() {
        // Enter the monitor associated with this specific lock object.
        synchronized (lock) {
            // Acquiring the same monitor again is safe because Java monitors are reentrant.
            synchronized (lock) {
                count++;
            }
        }
        // Both monitor acquisitions are released as their blocks exit.
    }

    /** Reads the counter under the same monitor that protects writes. */
    private int getCount() {
        synchronized (lock) {
            return count;
        }
    }

    /** Shows that an instance synchronized method locks its receiver. */
    private synchronized boolean holdsInstanceMonitor() {
        return Thread.holdsLock(this);
    }

    /** Shows that a static synchronized method locks the class object. */
    private static synchronized boolean holdsClassMonitor() {
        return Thread.holdsLock(MonitorDemo.class);
    }

    /** Runs two workers and reports their protected count and monitor ownership. */
    public static void main(String[] args) throws InterruptedException {
        MonitorDemo demo = new MonitorDemo();
        // Share the same task and lock between both workers.
        Runnable task = () -> {
            for (int i = 0; i < 10000; i++) {
                demo.increment();
            }
        };
        Thread first = new Thread(task, "First");
        Thread second = new Thread(task, "Second");
        first.start();
        second.start();
        // Wait for both workers to finish before reporting the result.
        first.join();
        second.join();
        System.out.println("Count: " + demo.getCount());
        System.out.println("Instance monitor held: " + demo.holdsInstanceMonitor());
        System.out.println("Class monitor held: " + holdsClassMonitor());
    }
}
