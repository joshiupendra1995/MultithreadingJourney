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

# Day 2: Visibility, Atomicity, and Happens-Before

## Run the examples

From the repository root, compile the Day 2 examples with a JDK (Java 9 or later):

```sh
javac day-2/*.java
java -cp day-2 JoinDemo
```

Replace `JoinDemo` with the class you want to run. `BrokenSingleton` is an intentionally unsafe code example rather than a standalone program.

## Mental model: what really happens

Threads execute on processors that have registers, caches, and other hardware resources:

```text
                  Main memory
                  /         \
          CPU core 1       CPU core 2
            cache             cache
          Thread A          Thread B
```

This is a teaching model, not Java's required hardware layout: threads can move between cores, caches are normally coherent, and the JIT compiler can also keep values in registers or optimize reads. Without a Java Memory Model (JMM) happens-before relationship, a thread is not guaranteed to observe another thread's update. Do not assume that a stale read must mean a physically stale CPU cache.

## 1. Visibility

Run [`VisibilityIssue`](day-2/VisibilityIssue.java):

```sh
java -cp day-2 VisibilityIssue
```

The main thread clears a plain `running` flag while the worker loops on it. The program may print `Stopped`, or the worker may fail to observe the change and run forever. The behavior depends on the runtime and is not guaranteed to reproduce; interrupt the process with Ctrl+C if it does not exit. `Thread.sleep()` alone does not establish a happens-before relationship.

Run [`VisibilityIssueFixed`](day-2/VisibilityIssueFixed.java) to use a `volatile` flag:

```sh
java -cp day-2 VisibilityIssueFixed
```

A volatile write happens-before subsequent reads of the **same** volatile field. When the worker sees the stop request, preceding writes by the main thread are visible too. The two printed lines can appear in either order because printing is not ordered by the flag assignment.

## 2. Volatile is not a race-condition cure

Run [`VolatileCounter`](day-2/VolatileCounter.java) repeatedly:

```sh
java -cp day-2 VolatileCounter
```

Each thread increments a volatile integer 10,000 times. The expected count is 20,000, but the result can be lower because `counter++` is a read, a calculation, and a write. Two threads can read the same value and overwrite each other's updates. The result can also be 20,000: a correct-looking run does not prove that the operation is safe.

Volatile provides visibility and ordering for accesses around the volatile field, but does not make a compound read-modify-write atomic. An atomic operation is indivisible with respect to other threads; it is not a guarantee that a group of separate operations is atomic.

## 3. Atomic versus synchronized

[`CounterBenchmark`](day-2/CounterBenchmark.java) implements both an `AtomicInteger` counter and a synchronized counter. Each round runs two workers with 200,000 increments each, checks that the result is 400,000, and reports elapsed time after warmup. The execution order alternates between rounds.

```sh
java -cp day-2 CounterBenchmark
```

This is an illustrative comparison, **not a rigorous benchmark**: timing includes starting the workers from a gate and joining them, and depends on JIT compilation, scheduling, contention, hardware, and other activity. Results do not establish that one approach is always faster. Use JMH and multiple independent JVM forks for reliable measurements.

## 4. Happens-before

A happens-before relationship guarantees visibility and ordering of actions between threads; it does not necessarily mean one action physically executes immediately before the other.

- Actions before `Thread.start()` happen-before actions in the started thread.
- All actions in a thread happen-before another thread successfully returns from `join()` on it.
- A write to a volatile field happens-before subsequent reads of that same field.
- Unlocking a monitor happens-before a subsequent lock of that same monitor.

Run [`JoinDemo`](day-2/JoinDemo.java). Its worker writes `42`; after `join()` returns, the main thread is guaranteed to print `42`, even though the field is not volatile.

## 5. Reordering and safe publication

Compilers and CPUs can optimize execution as long as they preserve the behavior required by the JMM. Without appropriate synchronization, another thread can observe writes in a different order from the source code. For example, it may observe an ordinary `initialized` flag as true while still seeing the old value of `value`.

[`ReorderingDemo`](day-2/ReorderingDemo.java) takes one snapshot of both plain and volatile publication. The plain version has a data race; the surprising result is allowed but may never appear during your runs. In the volatile version, if the reader observes the flag as true, it must see the preceding write of `42`. Either flag can still be reported as not observed if the reader runs first.

[`BrokenSingleton`](day-2/BrokenSingleton.java) shows unsafe lazy initialization: concurrent callers can create multiple instances, and the reference is not safely published. Do not use it in production. A holder idiom, an enum, or correctly implemented locking and safe publication can avoid these issues.

## Assignments

1. Run `VisibilityIssue` and `VisibilityIssueFixed`; explain why their behavior can differ.
2. Run `VolatileCounter` multiple times and explain why visibility alone does not prevent lost increments.
3. Run `CounterBenchmark` and compare the atomic and synchronized results, keeping the measurement limitations in mind.
4. Draw the memory and cache model above. Explain how happens-before relationships established by volatile fields, locks, thread start, and join provide visibility guarantees.

## Day 2 outcome

You should be able to explain:

- What a race condition is and how lost updates occur.
- What a visibility problem is.
- What a happens-before relationship guarantees.
- The difference between atomicity and visibility.
- Why volatile fixes some problems but not compound increments.
- How CPUs, caches, and compiler optimizations relate to multithreading without assuming a specific hardware implementation.

The three concepts driving these exercises are **atomicity, visibility, and ordering**. The JMM defines the guarantees Java programs can rely on.

## Next: Day 3

Explore `synchronized` internals: object monitors, monitor enter/exit, lock inflation, biased locking history, lightweight versus heavyweight locks, contention, and deadlocks. JVM locking implementations vary by version.
