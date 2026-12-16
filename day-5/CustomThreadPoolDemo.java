import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Demonstrates bounded queue saturation and the executor's worker creation policy. */
public class CustomThreadPoolDemo {
    /** Submits eight tasks, or twenty with the optional argument 20. */
    public static void main(String[] args) throws InterruptedException {
        if (args.length > 1 || (args.length == 1 && !args[0].equals("20"))) {
            throw new IllegalArgumentException("Usage: CustomThreadPoolDemo [20]");
        }
        int taskCount = args.length == 0 ? 8 : 20;
        ThreadPoolExecutor executor = new ThreadPoolExecutor(2, 4, 30, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(2), new ThreadPoolExecutor.AbortPolicy());
        CountDownLatch release = new CountDownLatch(1);
        AtomicInteger completed = new AtomicInteger();
        AtomicInteger interrupted = new AtomicInteger();
        int accepted = 0;
        int rejected = 0;
        long start = System.nanoTime();
        try {
            for (int i = 1; i <= taskCount; i++) {
                int taskId = i;
                try {
                    executor.execute(() -> {
                        try {
                            // Keep workers occupied until all submissions have been attempted.
                            release.await();
                            System.out.println("Task " + taskId + " running on "
                                    + Thread.currentThread().getName());
                            TimeUnit.SECONDS.sleep(3);
                            completed.incrementAndGet();
                        } catch (InterruptedException e) {
                            interrupted.incrementAndGet();
                            Thread.currentThread().interrupt();
                            System.err.println("Task " + taskId + " interrupted");
                        }
                    });
                    accepted++;
                } catch (RejectedExecutionException e) {
                    rejected++;
                    System.out.println("Task " + taskId + " rejected");
                }
            }
            System.out.printf("Accepted: %d, rejected: %d, largest pool size: %d, queued: %d%n",
                    accepted, rejected, executor.getLargestPoolSize(), executor.getQueue().size());
        } finally {
            // Release workers and shut down even if submission fails unexpectedly.
            release.countDown();
            executor.shutdown();
            try {
                if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                    int neverStarted = executor.shutdownNow().size();
                    if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Executor did not terminate");
                    }
                    throw new IllegalStateException("Executor timed out; tasks never started: " + neverStarted);
                }
            } catch (InterruptedException e) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
                throw e;
            }
        }
        if (interrupted.get() != 0 || completed.get() != accepted) {
            throw new IllegalStateException("Not all accepted tasks completed successfully");
        }
        System.out.printf("Completed: %d, elapsed: %d ms%n",
                completed.get(), TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start));
    }
}
