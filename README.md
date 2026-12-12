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

- Why `counter++` is unsafe
- The difference between `volatile` and `synchronized`
- What a race condition is
- What `join()` does
- Why thread execution order is unpredictable
- Basic thread states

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

# Day 3: Synchronized Internals

## Run the examples

Compile the examples from the repository root with Java 9 or later:

```sh
javac day-3/*.java
java -cp day-3 MonitorDemo
java -cp day-3 MonitorContentionDemo
java -cp day-3 DeadlockDemo
java -cp day-3 LockOrderingDemo
```

## Object monitors and synchronized

Every Java object has an associated monitor. A `synchronized` block acquires the monitor of the specified object, executes its body, and releases the monitor on exit, including when an exception is thrown. An instance synchronized method uses its receiver (`this`); a static synchronized method uses the declaring class's `Class` object. Different lock objects do not protect each other.

[`MonitorDemo`](day-3/MonitorDemo.java) uses one private lock for all accesses to a shared counter. Two workers each increment it 10,000 times, producing `Count: 20000`. It also demonstrates **reentrancy**: a thread can acquire a monitor it already holds, provided it releases it once for each acquisition. The example verifies the monitors held by instance and static synchronized methods with `Thread.holdsLock`.

Unlocking a monitor happens-before a later lock of the same monitor. This ensures both mutual exclusion and visibility when all access to the shared state follows the same locking protocol. `volatile` alone does not provide mutual exclusion.

### Monitor enter and exit

The compiler emits `monitorenter` and `monitorexit` bytecode for synchronized blocks. Synchronized methods instead use the `ACC_SYNCHRONIZED` method flag; the JVM acquires and releases their monitors as part of invocation. Inspect the example with:

```sh
javap -c -p -v -classpath day-3 MonitorDemo
```

The bytecode shows the language-level mechanism, not necessarily every optimization used by the JIT at runtime.

## Contention and thread states

[`MonitorContentionDemo`](day-3/MonitorContentionDemo.java) holds a monitor in one thread while a second thread attempts to enter it. The program waits until it observes the contender in `BLOCKED`, then releases the owner so both threads can finish. `BLOCKED` specifically describes waiting to enter an intrinsic monitor; sleeping and waiting for a latch have different thread states.

Contention can reduce throughput or increase latency. Keep critical sections appropriately small, but do not move operations outside a lock if doing so breaks an invariant. `Thread.sleep()` and `CountDownLatch.await()` do not release an already held monitor; `Object.wait()` releases the monitor it is waiting on and reacquires it before returning.

## Lock implementation and history

The JVM may use different implementation strategies for uncontended and contended monitors. Terms such as lightweight locking and lock inflation describe implementation techniques, not Java language guarantees. Exact mechanisms and transitions depend on the JVM and its version; do not assume that every contended acquisition immediately inflates a lock or that a specific object-header layout applies everywhere.

Biased locking was an optimization in older HotSpot releases for locks typically acquired by one thread. It was disabled by default in JDK 15 and later removed in JDK 18. It is historical context, not a feature to rely on in Java 25.

## Deadlocks and prevention

[`DeadlockDemo`](day-3/DeadlockDemo.java) deliberately creates a circular wait: each worker holds one monitor and attempts to acquire the other. It uses `ThreadMXBean.findMonitorDeadlockedThreads()` to detect the deadlock. The workers are daemon threads so the demonstration process can exit after reporting it; production deadlocks can prevent an application from making progress. Monitor acquisition is not interruptible.

[`LockOrderingDemo`](day-3/LockOrderingDemo.java) avoids that cycle by requiring both workers to acquire the same two monitors in the same order. A consistent global lock order is one way to prevent circular waits; it must apply to all code that acquires those locks.

## Assignments

1. Run `MonitorDemo` and explain which monitor protects the counter and why a different lock would not protect it.
2. Inspect the bytecode and locate `monitorenter`, `monitorexit`, and `ACC_SYNCHRONIZED`.
3. Run `MonitorContentionDemo` and explain why the contender becomes `BLOCKED` and when it can proceed.
4. Compare the lock orders in `DeadlockDemo` and `LockOrderingDemo`. Explain why only the first creates a circular wait.

## Day 3 outcome

You should be able to explain:

- Object monitors, synchronized blocks, instance and static synchronized methods, and reentrancy.
- Monitor acquisition and release, including the associated happens-before guarantee.
- The difference between Java's synchronization guarantees and JVM-specific locking optimizations.
- What contention and deadlock are, and how consistent lock ordering can prevent a deadlock.
