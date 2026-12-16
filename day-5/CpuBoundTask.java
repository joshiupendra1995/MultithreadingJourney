/** Illustrates computation that primarily consumes CPU time. */
public class CpuBoundTask {
    /** Computes a sum without simulating any external wait. */
    public static void main(String[] args) {
        long result = 0;
        for (long i = 0; i < 100_000_000L; i++) {
            result += i;
        }
        System.out.println("Sum: " + result);
    }
}
