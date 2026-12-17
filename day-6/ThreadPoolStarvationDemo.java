import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Reproduces thread-pool starvation with timeouts so the process can terminate. */
public class ThreadPoolStarvationDemo {
    /** Runs two parents that wait for children queued to their own occupied pool. */
    public static void main(String[] args) throws InterruptedException, ExecutionException, TimeoutException {
        CountDownLatch childrenSubmitted = new CountDownLatch(2);
        CountDownLatch parentsTimedOut = new CountDownLatch(2);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var parent = (java.util.concurrent.Callable<String>) () -> {
                String name = Thread.currentThread().getName();
                Future<String> child = executor.submit(() -> "Child completed");
                childrenSubmitted.countDown();
                if (!childrenSubmitted.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Parents did not both submit children");
                }
                try {
                    return child.get(2, TimeUnit.SECONDS);
                } catch (TimeoutException e) {
                    // Keep both workers occupied until each parent has timed out.
                    child.cancel(false);
                    System.out.println(name + " timed out waiting for child");
                    parentsTimedOut.countDown();
                    if (!parentsTimedOut.await(5, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Both parents did not time out");
                    }
                    return "timed out";
                }
            };
            // Do not shut down until both parents have submitted their children.
            Future<String> first = executor.submit(parent);
            Future<String> second = executor.submit(parent);
            String firstResult = first.get(10, TimeUnit.SECONDS);
            String secondResult = second.get(10, TimeUnit.SECONDS);
            if (!"timed out".equals(firstResult) || !"timed out".equals(secondResult)) {
                throw new IllegalStateException("Expected both parents to time out");
            }
            System.out.println("Both parents timed out; queued children were cancelled");
        }
    }
}
