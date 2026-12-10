# Day 1: Why Concurrent Programming Is Hard

Before Executors, `CompletableFuture`, Reactive Programming, and Virtual Threads, you must understand:

- Shared memory
- Race conditions
- Visibility problems
- Thread lifecycle
- Synchronization basics
- Why thread safety matters

If you master these, the rest of Java concurrency becomes much easier.

The runnable Java examples are in [`day-1/`](day-1/). Compile them from the repository root with:

```sh
javac day-1/*.java
```

Run an exercise with `java -cp day-1 MultiThreadDemo`, replacing `MultiThreadDemo` with the class you want to run.

## Exercise 1: Observe Multiple Threads

```java
public class MultiThreadDemo {

    public static void main(String[] args) throws InterruptedException {
        Runnable task = () -> {
            String threadName = Thread.currentThread().getName();

            for (int i = 1; i <= 5; i++) {
                System.out.println(threadName + " : " + i);

                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        };

        Thread t1 = new Thread(task, "Worker-1");
        Thread t2 = new Thread(task, "Worker-2");

        t1.start();
        t2.start();

        System.out.println("Main thread continues");

        t1.join();
        t2.join();

        System.out.println("Application Finished");
    }
}
```

### What to Observe

The output from the two workers may be interleaved:

```text
Worker-1 : 1
Worker-2 : 1
Worker-1 : 2
Worker-2 : 2
...
```

The JVM scheduler switches between threads, and their execution order is not guaranteed.

### Learn

- `start()` starts a new thread.
- `join()` waits for a thread to complete.
- Thread execution order is not guaranteed.

## Exercise 2: First Race Condition

This is the most important Day 1 program.

```java
public class RaceConditionDemo {

    private static int counter = 0;

    public static void main(String[] args) throws InterruptedException {
        Runnable task = () -> {
            for (int i = 0; i < 10000; i++) {
                counter++;
            }
        };

        Thread t1 = new Thread(task);
        Thread t2 = new Thread(task);

        t1.start();
        t2.start();

        t1.join();
        t2.join();

        System.out.println(counter);
    }
}
```

### Expected?

Most people expect:

```text
20000
```

The actual output may be:

```text
18433
19782
19994
```

The result can change with each run.

### Why?

`counter++` is **not atomic**. The compiler/JVM effectively executes:

```text
read counter
add 1
write counter
```

For example:

```text
Counter = 5

Thread-1 reads 5
Thread-2 reads 5

Thread-1 writes 6
Thread-2 writes 6
```

The expected result is `7`, but the actual result is `6`. This is a **race condition**.

### Learn

Race conditions are the fundamental problem of multithreading.

## Exercise 3: Fix the Race Condition

```java
public class SynchronizedDemo {

    private static int counter = 0;

    private static synchronized void increment() {
        counter++;
    }

    public static void main(String[] args) throws InterruptedException {
        Runnable task = () -> {
            for (int i = 0; i < 10000; i++) {
                increment();
            }
        };

        Thread t1 = new Thread(task);
        Thread t2 = new Thread(task);

        t1.start();
        t2.start();

        t1.join();
        t2.join();

        System.out.println(counter);
    }
}
```

**Output:**

```text
20000
```

### Learn

`synchronized` provides mutual exclusion: only one thread can enter the critical section at a time.

## Exercise 4: AtomicInteger

Modern Java uses atomics heavily.

```java
import java.util.concurrent.atomic.AtomicInteger;

public class AtomicDemo {

    private static final AtomicInteger counter = new AtomicInteger();

    public static void main(String[] args) throws InterruptedException {
        Runnable task = () -> {
            for (int i = 0; i < 10000; i++) {
                counter.incrementAndGet();
            }
        };

        Thread t1 = new Thread(task);
        Thread t2 = new Thread(task);

        t1.start();
        t2.start();

        t1.join();
        t2.join();

        System.out.println(counter.get());
    }
}
```

**Output:**

```text
20000
```

### Learn

Atomics are important for:

- `ConcurrentHashMap`
- `ForkJoinPool`
- `CompletableFuture` internals
- High-performance systems

They provide thread-safe operations without requiring the same kind of explicit locking as `synchronized`.

## Exercise 5: Visibility Problem

A senior engineer must understand this.

```java
public class VisibilityProblem {

    private static boolean running = true;

    public static void main(String[] args) throws InterruptedException {
        Thread worker = new Thread(() -> {
            while (running) {
                // wait
            }

            System.out.println("Stopped");
        });

        worker.start();

        Thread.sleep(2000);

        running = false;
    }
}
```

### Expected

```text
Stopped
```

Sometimes the worker never stops, depending on JVM optimizations.

### Fix

The runnable fixed version is [`VisibilityProblemFixed.java`](day-1/VisibilityProblemFixed.java). Declare `running` as `volatile`:

```java
private static volatile boolean running = true;
```

### Learn

`volatile` provides visibility, but not atomicity. This distinction is extremely important.

## Exercise 6: Thread States

```java
public class ThreadStateDemo {

    public static void main(String[] args) throws InterruptedException {
        Thread t = new Thread(() -> {
            try {
                Thread.sleep(5000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        System.out.println(t.getState());

        t.start();

        System.out.println(t.getState());

        Thread.sleep(1000);

        System.out.println(t.getState());

        t.join();

        System.out.println(t.getState());
    }
}
```

Typical output:

```text
NEW
RUNNABLE
TIMED_WAITING
TERMINATED
```

## What to Read After Coding

Read about the **Java Memory Model (JMM)**. Understand its three pillars:

- Visibility
- Ordering
- Atomicity

Don't go too deep yet.

## Day 1 Outcome

By the end of today, you should be able to confidently explain:

- ✅ Why `counter++` is unsafe
- ✅ The difference between `volatile` and `synchronized`
- ✅ What a race condition is
- ✅ What `join()` does
- ✅ Why thread execution order is unpredictable
- ✅ Basic thread states
