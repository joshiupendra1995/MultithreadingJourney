/** Demonstrates starting, interleaving, and waiting for multiple threads. */
public class MultiThreadDemo {

    /** Starts two workers and waits until both have finished their tasks. */
    public static void main(String[] args) throws InterruptedException {
        // Define work that each worker thread will execute.
        Runnable task = () -> {
            // Read the name of the thread currently executing this task.
            String threadName = Thread.currentThread().getName();

            // Repeat the print-and-pause sequence five times.
            for (int i = 1; i <= 5; i++) {
                // Print the current thread's name and iteration number.
                System.out.println(threadName + " : " + i);

                // Pause this worker so the other thread can also run.
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    // Restore the interrupt status because sleep cleared it.
                    Thread.currentThread().interrupt();
                }
            }
        };

        // Create the first thread and give it a recognizable name.
        Thread t1 = new Thread(task, "Worker-1");
        // Create a second thread that will execute the same task.
        Thread t2 = new Thread(task, "Worker-2");

        // Start each worker; start() schedules execution on a new thread.
        t1.start();
        t2.start();

        // Show that the main thread continues while workers are running.
        System.out.println("Main thread continues");

        // Wait for the first worker to finish before proceeding.
        t1.join();
        // Wait for the second worker to finish before proceeding.
        t2.join();

        // Report that both workers have completed.
        System.out.println("Application Finished");
    }
}
