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

# Day 4: Advanced Locking, Deadlocks, and ReentrantLock

## Recap

| Day | Topic | Key learning |
| --- | --- | --- |
| 1 | Race conditions | Shared mutable state can cause lost updates. |
| 2 | Java Memory Model | Visibility, atomicity, and ordering require appropriate guarantees. |
| 3 | `synchronized` | Monitors provide mutual exclusion and happens-before relationships. |
| 4 | Advanced locking | Consider deadlocks, explicit locks, timeouts, fairness, and contention. |

## Run the examples

Compile with JDK 25 from the repository root. Each day's classes are in the default package, so compile and run one day at a time:

```sh
javac day-4/*.java
java -cp day-4 BankDeadlockDemo
java -cp day-4 BankTransferDemo
java -cp day-4 ReentrantLockDemo
java -cp day-4 TryLockDemo
java -cp day-4 FairLockDemo
java -cp day-4 ReadWriteLockDemo
java -cp day-4 InventoryReservationDemo
java -cp day-4 VirtualThreadContentionDemo
java -cp day-4 Day4Checks
```

## Deadlocks and lock ordering

Suppose one transaction locks account A then B while another locks B then A. Each can hold one lock and wait indefinitely for the other. The four necessary Coffman conditions are mutual exclusion, hold and wait, no preemption, and circular wait.

[`BankDeadlockDemo`](day-4/BankDeadlockDemo.java) coordinates two transactions to reproduce this cycle and detects it using `ThreadMXBean`. The workers are daemon platform threads, so the default run reports the deadlock and exits. [`BankTransferDemo`](day-4/BankTransferDemo.java) instead locks accounts by unique ascending ID, regardless of transfer direction. With 10,000 in each account, transfers of 5,000 from A to B and 3,000 from B to A finish with 8,000 and 12,000 respectively. The same lock order must be followed everywhere that takes both locks.

## ReentrantLock and timeouts

[`ReentrantLockDemo`](day-4/ReentrantLockDemo.java) protects a 10,000 balance from two competing withdrawals of 7,000. Exactly one succeeds and the final balance is 3,000. Pair every successful `lock()` with `unlock()` in a `finally` block. `ReentrantLock` is reentrant and its successful lock and unlock operations provide monitor-like memory synchronization.

[`TryLockDemo`](day-4/TryLockDemo.java) coordinates an owner and a timed contender: the first attempt times out, then another succeeds after release. Timed `tryLock` is interruptible; only unlock if acquisition succeeded. Timeouts can avoid indefinite waiting if the caller also releases any other locks it holds and handles failure appropriately. They do not automatically eliminate deadlocks.

| Feature | `synchronized` | `ReentrantLock` |
| --- | --- | --- |
| Mutual exclusion and reentrancy | Yes | Yes |
| Release on scope exit | Automatic | Explicit `unlock()` |
| Timed or interruptible acquisition | No | Yes |
| Optional fairness policy | No | Yes |
| Waiting conditions | One intrinsic wait set per monitor | Multiple `Condition` objects |
| Mechanism | Intrinsic object monitor | Explicit lock, not the object's intrinsic monitor |

Prefer `synchronized` for straightforward critical sections. Choose `ReentrantLock` when timeouts, interruptible acquisition, multiple conditions, or explicit lock management are required. Neither is universally faster.

## Fairness

[`FairLockDemo`](day-4/FairLockDemo.java) shows that the default lock is non-fair and `new ReentrantLock(true)` selects fairness. Under contention, fair locks generally favor the longest-waiting thread; non-fair locks can allow barging. Fairness may reduce starvation risk and increase predictability, but can reduce throughput. It does not guarantee fair thread scheduling or strict FIFO in every circumstance: untimed `tryLock()` can barge even on a fair lock.

## Read-write locks

[`ReadWriteLockDemo`](day-4/ReadWriteLockDemo.java) guards a catalog with a `ReentrantReadWriteLock`: multiple readers can hold its read lock at once, while a writer requires exclusive access. It can help a sufficiently read-heavy, contended workload, but its overhead may outweigh the benefit. Measure the actual workload. Avoid attempting to upgrade from a held read lock to the write lock; `ReentrantReadWriteLock` does not support that upgrade.

## Inventory reservation

[`InventoryReservationDemo`](day-4/InventoryReservationDemo.java) starts with 10 units and five concurrent customers requesting three units each. It uses timed `tryLock` and reports `SUCCESS`, `REJECTED` (insufficient stock), and `TIMED_OUT` separately. The demo holds the lock until the first request times out, then releases the other requests; normally three succeed, one is rejected, and one times out, leaving one unit. The longer attempts also have a finite timeout, so extreme scheduling delays can change the outcomes. Interrupted requests propagate interruption instead of being reported as success.

## Virtual threads and contention

[`VirtualThreadContentionDemo`](day-4/VirtualThreadContentionDemo.java) runs 1,000 virtual-thread tasks for each of three counters (`synchronized`, `ReentrantLock`, and `AtomicInteger`), with 100 increments per task. It warms up, rotates execution order over three measured rounds, and verifies 100,000 increments per counter. Timings include task creation, scheduling, and completion, so this is an illustration, not a rigorous benchmark. Use JMH and multiple JVM forks for performance conclusions.

Java 25 includes [JEP 491](https://openjdk.org/jeps/491), which removes monitor-related virtual-thread pinning in most cases. Other pinning cases, such as blocking while executing native code, remain. Virtual threads make it cheaper to manage many blocking tasks; they do not remove exclusive critical sections, contention, deadlocks, or the need for safe shared state. An atomic operation also contends on shared memory even though it does not use an explicit lock.

## Diagnosing deadlocks

For a platform-thread example, keep the intentionally deadlocked demo available for 30 seconds:

```sh
java -cp day-4 BankDeadlockDemo --inspect
```

In another terminal, use the displayed process ID (or find it with `jps -l`) and capture a dump:

```sh
jcmd <PID> Thread.print -l
```

Inspect blocked threads, lock ownership, and circular dependencies. For virtual threads, use virtual-thread-aware diagnostics such as `jcmd <PID> Thread.dump_to_file -format=json <file>` and Java Flight Recorder. Traditional thread dumps and `ThreadMXBean` deadlock detection do not cover all virtual-thread deadlocks; a missing report is not proof that there is no deadlock.

## Day 4 outcome

You should be able to explain:

- The four necessary conditions for deadlock, how to investigate one, and how consistent ordering prevents circular waits.
- When `ReentrantLock`, timed or interruptible acquisition, fairness, and read-write locks are useful.
- Why unlocking belongs in `finally` and why timed acquisition needs a recovery policy.
- Why virtual threads do not remove lock contention or deadlock.
- Why performance depends on workload and should be measured rather than assumed.

More threads do not necessarily mean more throughput: one exclusive critical section still admits only one thread at a time.

# Day 5: Executors, Thread Pools, and Virtual Threads

## Run the examples

Compile with JDK 25 from the repository root:

```sh
javac day-5/*.java
java -cp day-5 FixedThreadPoolDemo
java -cp day-5 CustomThreadPoolDemo
java -cp day-5 CallerRunsDemo
java -cp day-5 CpuBoundTask
java -cp day-5 IoBoundTask
java -cp day-5 VirtualThreadExecutorDemo
java -cp day-5 ExecutorComparisonDemo
java -cp day-5 CustomThreadPoolDemo 20
java -cp day-5 ExecuteSubmitDemo
```

The examples use the Java 25 `ExecutorService` try-with-resources support: closing an executor initiates orderly shutdown and waits for submitted tasks to finish. The examples that use `submit` also inspect their returned futures so task failures do not look like successful completion.

## Fixed thread pools

[`FixedThreadPoolDemo`](day-5/FixedThreadPoolDemo.java) submits 10 two-second simulated orders to three reusable workers. Initially up to three can run; the others wait for available workers. In an idealized run, four waves take about eight seconds; scheduling and overhead add variation.

`Executors.newFixedThreadPool(3)` uses a shared unbounded `LinkedBlockingQueue`. If arrivals persistently exceed processing capacity, tasks and their retained data can accumulate, causing high latency and potentially exhausting memory. A fixed number of workers is not the same as a bounded backlog.

## Custom ThreadPoolExecutor and saturation

[`CustomThreadPoolDemo`](day-5/CustomThreadPoolDemo.java) configures two core workers, four maximum workers, a queue capacity of two, a 30-second keep-alive for excess idle workers, and `AbortPolicy`. Its latch holds workers until submission finishes, making the saturation sequence reproducible:

| Tasks | Normal behavior in this example |
| --- | --- |
| 1-2 | Create the two core workers. |
| 3-4 | Enter the bounded queue. |
| 5-6 | Create workers beyond the core size because the queue is full. |
| Remaining | Are rejected because the queue and worker capacity are full. |

The default eight-task run accepts six and rejects two. The `20` argument accepts six and rejects fourteen; the demo reports the largest pool size, queue size, completed count, and elapsed time. Each accepted task sleeps for three seconds after submission; the four workers then process six tasks in roughly six seconds. Real systems are not held behind a latch, so task completion and submission timing can change the counts.

In normal operation, `ThreadPoolExecutor` first creates workers up to the core size, then attempts to queue work, then grows toward the maximum when the queue is full, and finally invokes its rejection handler when it cannot accept work or has been shut down. An unbounded queue normally prevents growth beyond the core size. Shutdown rejects new work; `shutdown()` lets accepted work finish, while `shutdownNow()` attempts interruption and returns tasks that never started.

## Rejection policies

| Policy | Behavior |
| --- | --- |
| `AbortPolicy` | Throws `RejectedExecutionException`. |
| `CallerRunsPolicy` | Runs the task on the submitting thread unless the executor is shut down, in which case it discards it. |
| `DiscardPolicy` | Silently discards the rejected task. |
| `DiscardOldestPolicy` | Unless shut down, discards the queue head and retries submission. |

[`CallerRunsDemo`](day-5/CallerRunsDemo.java) deliberately fills one worker and one queue slot, then shows the rejected task executing on `main`. This slows submission and can provide backpressure, but can also block an HTTP handler or other latency-sensitive caller. Silent discard policies can lose work; with `submit`, silently discarded tasks can leave callers waiting on futures that never complete. Select a policy and monitoring strategy deliberately.

## CPU-bound and I/O-bound work

[`CpuBoundTask`](day-5/CpuBoundTask.java) computes a sum; its work competes for CPU time. [`IoBoundTask`](day-5/IoBoundTask.java) uses sleep to simulate waiting, during which its platform thread remains occupied. Sleep is not real I/O: evaluate production systems with representative HTTP, database, or other downstream workloads.

For CPU-bound tasks, start sizing around the number of available processors, allowing for other workloads and measurement. For blocking tasks, required concurrency depends on arrival rate, latency, CPU usage, memory, and downstream limits. Load-test and monitor throughput, latency, queue depth, rejection, and resource utilization; there is no universal pool-size formula.

## Virtual thread executor and comparison

[`VirtualThreadExecutorDemo`](day-5/VirtualThreadExecutorDemo.java) submits 10,000 two-second simulated waits to `newVirtualThreadPerTaskExecutor()`, which creates a new virtual thread for each task rather than pooling virtual workers. Sleeping virtual threads can unmount from carriers, allowing waits to overlap. Actual time and capacity depend on the JVM and machine; 10,000 real database calls are still constrained by connections and downstream services.

[`ExecutorComparisonDemo`](day-5/ExecutorComparisonDemo.java) runs 100 one-second simulated waits first on a fixed pool of 10 platform threads, then on virtual threads. Under favorable conditions, expect roughly 10 seconds versus roughly one second plus overhead. These are demonstrations, not guaranteed timings or production benchmarks.

Do not pool virtual threads merely to reuse them: they are designed to be inexpensive, task-scoped threads. Limit access to scarce resources separately, for example with a connection pool, semaphore, or admission control. Virtual threads do not make CPU-bound work faster by themselves or eliminate the need for capacity planning.

## execute versus submit

[`ExecuteSubmitDemo`](day-5/ExecuteSubmitDemo.java) demonstrates that `execute(Runnable)` returns no future; an uncaught task exception can reach the worker thread's uncaught-exception handler. `submit` returns a `Future` and captures task failure, which `get()` reports via `ExecutionException`. `submit` can also return a result or be cancelled. Submitting and ignoring the future can hide failures.

## Day 5 outcome

You should be able to explain:

- How core size, maximum size, and queue capacity determine executor behavior.
- Why bounded queues and explicit rejection handling matter.
- How rejection policies affect callers and potential work loss.
- The difference between `execute` and `submit`, including failure reporting.
- Why CPU-bound and blocking work require different concurrency strategies.
- Why virtual threads are usually created per task rather than pooled, and why downstream concurrency still needs limits.

# Day 6: CompletableFuture, Asynchronous Programming, and Thread Pool Starvation

## Run the examples

Compile the Day 6 sources with JDK 25 from the repository root:

```sh
javac day-6/*.java
java -cp day-6 SequentialOrderService
java -cp day-6 CompletableFutureDemo
java -cp day-6 CompletableFutureChainingDemo
java -cp day-6 CompletableFutureExceptionDemo
java -cp day-6 ThreadPoolStarvationDemo
java -cp day-6 StarvationFixedDemo
java -cp day-6 VirtualThreadOrderService
java -cp day-6 CompletableFutureVirtualDemo
```

These are standalone simulations of an order-summary workflow, not an HTTP endpoint. The shared [`OrderServices`](day-6/OrderServices.java) simulates independent customer, order, and payment calls with sleeps of one, two, and one and a half seconds respectively. All three aggregation examples print the same summary and elapsed time.

## Sequential and concurrent aggregation

[`SequentialOrderService`](day-6/SequentialOrderService.java) calls each service in turn. Its simulated latency is approximately 4.5 seconds, plus overhead.

[`CompletableFutureDemo`](day-6/CompletableFutureDemo.java) submits all three calls using `supplyAsync` and a three-thread platform pool. `allOf` completes after all supplied futures finish, including on exceptional completion; `join()` then retrieves the results or throws an unchecked `CompletionException`. Under favorable conditions, elapsed time approaches the slowest call, around two seconds. Each sleep still occupies a platform worker: an asynchronous API does not automatically mean non-blocking I/O.

[`VirtualThreadOrderService`](day-6/VirtualThreadOrderService.java) submits the same calls to a virtual-thread-per-task executor and obtains their results with `Future.get()`. It can also finish in approximately two seconds. Virtual threads make large numbers of blocking tasks cheaper to manage; they do not inherently make one request faster or remove downstream capacity limits. Actual timings depend on scheduling and are not benchmark guarantees.

## Completion stages and execution

[`CompletableFutureChainingDemo`](day-6/CompletableFutureChainingDemo.java) uses:

- `thenCompose` for a dependent operation returning a future, flattening `CompletableFuture<CompletableFuture<T>>` into `CompletableFuture<T>`.
- `thenApply` to transform a completed value.
- `thenCombine` to combine the results of two independent futures.

Non-async continuations such as `thenApply` may run on a thread completing the previous stage or another caller completing it; they are not guaranteed to use a separate worker. Async variants schedule execution using their supplied executor, or normally the `ForkJoinPool.commonPool()` if none is supplied. `supplyAsync` without an executor also normally uses the common pool; do not assume it is suitable for blocking service calls.

`join()` reports failure with an unchecked `CompletionException`. `get()` reports it with a checked `ExecutionException` and also supports interruption. [`CompletableFutureVirtualDemo`](day-6/CompletableFutureVirtualDemo.java) demonstrates that completion stages can use a virtual-thread executor: these tools can complement each other.

## Handling failures

[`CompletableFutureExceptionDemo`](day-6/CompletableFutureExceptionDemo.java) simulates a failed payment lookup:

- `exceptionally` logs the cause and supplies an explicitly labeled `Payment: UNKNOWN` fallback.
- `handle` transforms either a successful result or a failure.
- `whenComplete` observes the outcome and normally preserves it; if its action throws, it can also affect the resulting stage.

An unknown status may be suitable for a read-only summary, but it is not proof of payment and must not be treated as successful authorization or settlement. Choose recovery according to business requirements and surface failures explicitly.

## Thread pool starvation

[`ThreadPoolStarvationDemo`](day-6/ThreadPoolStarvationDemo.java) starts two parent tasks on a two-worker pool. Each submits a child to the same pool, then waits for it. Both workers remain occupied by parents, so neither queued child can run. Timeouts prevent an indefinite hang; a coordination latch keeps both workers occupied until both have timed out, and the queued children are cancelled. Without a timeout or another way to free capacity, the dependency can deadlock.

[`StarvationFixedDemo`](day-6/StarvationFixedDemo.java) uses `thenCompose` to schedule child work without blocking pool workers while awaiting the children. The main thread waits for the results instead. Separate, appropriately sized execution resources can be another solution, but must be managed and bounded according to workload. Blocking inside completion stages or request handlers can exhaust a shared pool even when the API is called asynchronous.

## Practice and interview questions

1. Compare the three aggregation programs and record their elapsed times. Explain why the two concurrent versions can overlap simulated waits.
2. Run the failure-handling demo. Explain which stages recover and which preserve the failed outcome.
3. Run both starvation examples. Explain why submitted child tasks cannot start in the first example and why composition permits progress in the second.
4. Explain `thenApply` versus `thenCompose`, non-async versus async stages, `join()` versus `get()`, and the default executor for `supplyAsync`.
5. Explain when to use completion-stage composition, virtual threads, or both, and why neither automatically makes a service call non-blocking.

## Day 6 outcome

You should be able to compose independent and dependent tasks, handle failures without disguising critical business errors, reproduce and prevent a pool-starvation dependency, and compare completion stages with virtual-thread execution for blocking workloads.

Asynchronous programming does not automatically mean non-blocking execution, and virtual threads do not automatically make individual operations faster.
