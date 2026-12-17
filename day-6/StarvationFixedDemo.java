import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;

/** Avoids nested worker blocking by composing dependent tasks asynchronously. */
public class StarvationFixedDemo {
    /** Schedules two parent stages and composes their children on the same small pool. */
    public static void main(String[] args) {
        try (var executor = Executors.newFixedThreadPool(2)) {
            CompletableFuture<String> first = CompletableFuture.supplyAsync(() -> "Parent 1", executor)
                    .thenCompose(parent -> CompletableFuture.supplyAsync(() -> parent + " child completed", executor));
            CompletableFuture<String> second = CompletableFuture.supplyAsync(() -> "Parent 2", executor)
                    .thenCompose(parent -> CompletableFuture.supplyAsync(() -> parent + " child completed", executor));
            // Only the main thread waits; no pool worker blocks for its child.
            CompletableFuture.allOf(first, second).join();
            System.out.println(first.join());
            System.out.println(second.join());
        }
    }
}
