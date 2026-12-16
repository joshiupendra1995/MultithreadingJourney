import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/** Compares a fixed platform pool and virtual threads for simulated waiting. */
public class ExecutorComparisonDemo {
    private static final int TASKS = 100;

    /** Submits the same 100 one-second waits and verifies task completion. */
    private static long run(ExecutorService executor) throws InterruptedException, ExecutionException {
        long start = System.nanoTime();
        try (executor) {
            List<Future<?>> tasks = new ArrayList<>();
            for (int i = 0; i < TASKS; i++) {
                tasks.add(executor.submit(() -> {
                    TimeUnit.SECONDS.sleep(1);
                    return null;
                }));
            }
            for (Future<?> task : tasks) {
                task.get();
            }
        }
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
    }

    /** Runs the fixed-pool and virtual-thread experiments. */
    public static void main(String[] args) throws InterruptedException, ExecutionException {
        long platform = run(Executors.newFixedThreadPool(10));
        long virtual = run(Executors.newVirtualThreadPerTaskExecutor());
        System.out.printf("Fixed pool: %d tasks in %d ms%n", TASKS, platform);
        System.out.printf("Virtual threads: %d tasks in %d ms%n", TASKS, virtual);
    }
}
