/** Illustrates an intentionally unsafe lazy singleton; do not use in production. */
public class BrokenSingleton {
    // Neither volatile nor a lock protects publication of this instance.
    private static BrokenSingleton instance;

    // Prevent callers from constructing the singleton directly.
    private BrokenSingleton() {
    }

    /** Returns an instance without safely coordinating concurrent callers. */
    public static BrokenSingleton getInstance() {
        // Multiple threads can all observe null and create separate instances.
        if (instance == null) {
            // This assignment also does not safely publish the constructed object.
            instance = new BrokenSingleton();
        }
        // Return whichever reference this thread observes.
        return instance;
    }
}
