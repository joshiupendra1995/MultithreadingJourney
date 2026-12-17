import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executors;

/** Demonstrates observing and handling a failed payment lookup. */
public class CompletableFutureExceptionDemo {
    /** Returns the underlying exception when a completion wrapper is present. */
    private static Throwable cause(Throwable failure) {
        return failure instanceof CompletionException && failure.getCause() != null
                ? failure.getCause() : failure;
    }

    /** Compares exceptionally, handle, and whenComplete on a failed lookup. */
    public static void main(String[] args) {
        try (var executor = Executors.newFixedThreadPool(2)) {
            CompletableFuture<String> payment = CompletableFuture.supplyAsync(() -> {
                throw new IllegalStateException("Payment service unavailable");
            }, executor);

            // Observe the outcome without replacing the failure.
            CompletableFuture<String> observed = payment.whenComplete((value, error) -> {
                if (error != null) {
                    System.out.println("whenComplete observed: " + cause(error).getMessage());
                }
            });
            try {
                observed.join();
                throw new IllegalStateException("Expected payment lookup to fail");
            } catch (CompletionException e) {
                System.out.println("whenComplete preserved failure: " + cause(e).getMessage());
            }

            // This fallback explicitly labels an unavailable read-only payment status.
            String fallback = payment.exceptionally(error -> {
                System.out.println("exceptionally observed: " + cause(error).getMessage());
                return "Payment: UNKNOWN";
            }).join();
            System.out.println("exceptionally result: " + fallback);

            // handle receives both the value and error, so it can transform either outcome.
            String handledFailure = payment.handle((value, error) ->
                    error == null ? value : "Payment lookup failed: " + cause(error).getMessage()).join();
            String handledSuccess = CompletableFuture.completedFuture("Payment: SUCCESS")
                    .handle((value, error) -> error == null ? value : "Payment lookup failed").join();
            System.out.println("handle failure: " + handledFailure);
            System.out.println("handle success: " + handledSuccess);
        }
    }
}
