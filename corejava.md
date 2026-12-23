# Core Java Interview Guide

## 1. Explain JVM architecture in detail (Heap, Stack, Metaspace, GC)

---

## Quick Answer
The JVM architecture consists of several memory regions:
- **Heap**: Shared memory for object allocation, managed by garbage collector
- **Stack**: Thread-local memory for method calls and local variables, automatically free
- **Metaspace**: 
- Class structure info (class name, modifiers, superclass, interfaces)
  Method metadata (signatures, descriptors, access flags)
  Field metadata
  Runtime constant pool (per class)
  Annotation metadata
  ClassLoader-related metadata
  Internal JVM metadata needed to link/verify classes
- **GC**: Automatic memory management removing unreferenced objects from Heap

---

## 2. How does Garbage Collection work? Which GC is best and why?
---

## Quick Answer
**Garbage Collection** is automatic memory management that identifies and removes objects no longer referenced by the application. The "best" GC depends on your use case:
- **G1GC**: Best for large heaps (4GB-100GB) with predictable pause times
- **ZGC**: Best for very large heaps (100GB-16TB) with ultra-low pause times (<10ms)
- **Parallel GC**: Best for high throughput batch jobs
- **Note**: CMS is deprecated since Java 9.

---

## GC Algorithms

1. **Mark-and-Sweep**: Mark reachable objects, sweep unreachable ones
2. **Copy**: Partition heap, copy live objects to new space
3. **Generational**: Optimize for young/old objects with different collection rates
4. **Concurrent**: Runs alongside application threads (G1GC, ZGC)

---

## GC Comparison Table

| Aspect | Serial | Parallel | G1GC | ZGC | Shenandoah |
|--------|--------|----------|------|-----|-----------|
| **Pause Time** | High (100ms+) | High (100ms+) | Medium (10-50ms) | Ultra-Low (<10ms) | Ultra-Low (<10ms) |
| **Throughput** | Low (~60%) | High (~95%) | High (~90%) | High (~85-90%) | High (~85-90%) |
| **Heap Size** | Small (<1GB) | Medium (1-4GB) | Large (4GB-100GB) | Very Large (8GB-16TB) | Large (4GB-1TB) |
| **Concurrent** | ❌ No | ❌ No | ✅ Partial | ✅ Full | ✅ Full |
| **Java Version** | All | All | 9+ (Default in 9+) | 11+ (Production in 15+) | 12+ |
| **Best For** | Single-thread apps | Batch jobs, high throughput | General purpose, balanced | Ultra-low latency, huge heaps | Low-latency apps |

---

## GC Tuning Example

```java
// High throughput (Parallel GC)
java -XX:+UseParallelGC -XX:ParallelGCThreads=8 MyApp

// Low latency (G1GC with max pause time)
java -XX:+UseG1GC -XX:MaxGCPauseMillis=200 MyApp

// Extreme low latency (ZGC)
java -XX:+UnlockExperimentalVMOptions -XX:+UseZGC MyApp
```

---

## Common Interview Questions on GC

**Q: How would you detect if an application has GC issues?**
- High GC CPU usage (>10%)
- Frequent Full GC pauses
- Young generation promotion spikes
- Use: `jstat -gc <PID> 1000`

**Q: Explain GC overhead and how to reduce it?**
- Adjust heap size appropriately
- Choose right GC algorithm
- Reduce object allocation in hot paths
- Use object pooling for high-frequency objects

---

## 3. Difference between ConcurrentHashMap vs HashMap

---

## Quick Answer
- **HashMap**: Non-thread-safe, no synchronization, faster for single-threaded
- **ConcurrentHashMap**: Thread-safe, uses node-level locking (Java 8+), allows concurrent reads

---

## Detailed Comparison

| Feature | HashMap | ConcurrentHashMap |
|---------|---------|-------------------|
| **Thread Safety** | ❌ Not thread-safe | ✅ Thread-safe |
| **Synchronization** | None | Node-level locks (Java 8+) |
| **Concurrency Level** | N/A | Segment-based (default 16) |
| **Performance** | ⚡ Fast (single-thread) | ⚡ Fast (multi-thread) |
| **Null Keys/Values** | ✅ Allowed | ❌ Not allowed |
| **Iterator Type** | Fail-fast | Weakly consistent |
| **Size Operation** | O(1) | Estimated (lock-free) |
| **Best Use Case** | Single-threaded | Multi-threaded caching |

---

## Implementation Evolution

**Java 7**: Segment-based locking (16 segments by default, each locked independently)
```
ConcurrentHashMap
  ├─ Segment 0 (locked)
  ├─ Segment 1 (can be locked independently)
  └─ ...Segment 15
```

**Java 8+**: Node-level locking with CAS operations
```java
// Java 8+ approach: Lock individual nodes
synchronized(node) {
    // Modify node atomically
}
```

---

## Code Examples

```java
// HashMap - NOT thread-safe
HashMap<String, Integer> map = new HashMap<>();
// Multiple threads: RACE CONDITION!
map.put("key", 1);  // Thread 1
map.get("key");     // Thread 2 - may fail

// ConcurrentHashMap - Thread-safe
ConcurrentHashMap<String, Integer> cmap = new ConcurrentHashMap<>();
// Multiple threads: SAFE!
cmap.put("key", 1);  // Thread 1
cmap.get("key");     // Thread 2 - always safe

// Atomic operations
Integer value = cmap.putIfAbsent("counter", 0);
cmap.compute("counter", (k, v) -> v == null ? 1 : v + 1);

// Iteration with ConcurrentHashMap (weakly consistent)
for (Map.Entry<String, Integer> entry : cmap.entrySet()) {
    System.out.println(entry);  // Safe even if other threads modify
}
```

---

## Interview Gotchas

**Q: Can ConcurrentHashMap have null keys/values?**
- ❌ No - will throw `NullPointerException`
- Reason: Null would break the contract (distinguishing between "not found" and "null value")

**Q: Is iteration on ConcurrentHashMap thread-safe?**
- ✅ Weakly consistent - may see updates from other threads
- ❌ But not guaranteed to see all concurrent updates
- Different from HashMap's fail-fast iterator

**Q: What's better: synchronized HashMap or ConcurrentHashMap?**
```java
// WRONG - defeats purpose of concurrency
Collections.synchronizedMap(new HashMap<>());  // Global lock

// RIGHT - allows concurrent access
ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();
```

**Q: When would you use HashMap over ConcurrentHashMap?**
- Single-threaded code (faster due to no sync overhead)
- Immutable map that won't be modified
- Local variables (thread-confined)

---

## 4. Explain Java Memory Model (JMM) and happens-before relationship

---

## Quick Answer
**Java Memory Model (JMM)** is a specification that defines how threads interact through memory. **Happens-before relationship** ensures that memory writes by one thread are visible to subsequent reads by another thread.

---

## Key Happens-Before Rules

1. **Program Order Rule**: Actions in a thread happen-before subsequent actions in that thread
2. **Monitor Lock Rule**: Unlock happens-before next lock on same object
3. **Volatile Field Rule**: Write to volatile happens-before read of same volatile
4. **Thread Start Rule**: Actions before start() happen-before thread executes
5. **Thread Join Rule**: All actions in thread happen-before join() returns

---

## Visibility Problem Without Proper Synchronization

```java
// PROBLEM: Without synchronization, change may not be visible
class VisibilityProblem {
    private int value = 0;  // NOT volatile
    
    void writer() {
        value = 42;         // Thread 1 writes
    }
    
    void reader() {
        System.out.println(value);  // Thread 2 might see 0 (cached in CPU)
    }
}

// SOLUTION 1: Use volatile
class VolatileSolution {
    private volatile int value = 0;
    
    void writer() {
        value = 42;  // Flush to main memory immediately
    }
    
    void reader() {
        System.out.println(value);  // Always reads from main memory
    }
}

// SOLUTION 2: Use synchronization
class SynchronizedSolution {
    private int value = 0;
    
    synchronized void writer() {
        value = 42;  // Monitor lock ensures visibility
    }
    
    synchronized void reader() {
        System.out.println(value);  // Unlock-lock establishes happens-before
    }
}
```

---

## Happens-Before in Action

```java
class HappensBeforeExample {
    static int x = 0, y = 0;
    
    static void threadA() {
        x = 1;          // Action A1
        y = 2;          // Action A2
    }
    
    static void threadB() {
        System.out.println("y=" + y);  // Action B1
        System.out.println("x=" + x);  // Action B2
    }
}

// Program Order: A1 → A2 and B1 → B2 (within each thread)
// But NO happens-before between A1/A2 and B1/B2
// Possible outputs: y=0,x=0 or y=2,x=1 or y=2,x=0 (reordering!)

// FIX: Use volatile or synchronization to establish happens-before
```

---

## Interview Questions on JMM

**Q: Why is `volatile int count;` not enough for `count++`?**
- Volatile ensures visibility, NOT atomicity
- `count++` is 3 operations: read, increment, write
- Two threads can both read same value → increment → write back
- Result: Lost updates!

**Q: What's the difference between volatile and synchronized on visibility?**
```java
// volatile: ONLY affects that one variable
volatile int x = 0;
int y = 0;  // y still has visibility issues!

// synchronized: Affects ALL variables in critical section
synchronized void method() {
    x = 1;  // visibility guaranteed
    y = 2;  // visibility guaranteed
}
```

---

## 5. What are ClassLoaders? Custom class loader use case?

---

## Quick Answer
**ClassLoader** is a Java runtime component that loads Java classes during execution. It reads `.class` bytecode files and converts them into Class objects. You can create custom class loaders for specialized requirements.

---

## ClassLoader Hierarchy

```
Bootstrap ClassLoader (java.lang.*, java.util.*)
       ↓ Parent
Extension ClassLoader (javax.* packages)
       ↓ Parent
Application ClassLoader (Your application classes)
```

---

## Parent Delegation Model

```java
class URLClassLoader implements ClassLoader {
    private ClassLoader parent;
    
    public Class<?> loadClass(String name) {
        // Step 1: Ask parent first
        try {
            return parent.loadClass(name);
        } catch (ClassNotFoundException e) {
            // Step 2: If parent fails, load myself
            return findClass(name);
        }
    }
}

// Result: Bootstrap loads System classes
//         Extension loads javax.* classes
//         Application loads your code
```

---

## Custom ClassLoader Use Cases

1. **Dynamic Class Loading from Network**: Load classes from remote servers
2. **Encrypted Class Files**: Load and decrypt classes for security
3. **Plugin Architecture**: Load third-party plugins dynamically
4. **Version Management**: Load version-specific class implementations

---

## Custom ClassLoader Implementation

```java
// Example: Load encrypted classes
public class EncryptedClassLoader extends ClassLoader {
    private String encryptedClassPath;
    
    public EncryptedClassLoader(String path) {
        this.encryptedClassPath = path;
    }
    
    @Override
    protected Class<?> findClass(String name) throws ClassNotFoundException {
        try {
            // Read encrypted bytecode
            byte[] encryptedBytes = readFile(encryptedClassPath + "/" + name + ".encrypted");
            
            // Decrypt bytecode
            byte[] decryptedBytes = decrypt(encryptedBytes);
            
            // Define class from decrypted bytecode
            return defineClass(name, decryptedBytes, 0, decryptedBytes.length);
        } catch (IOException e) {
            throw new ClassNotFoundException("Class " + name + " not found", e);
        }
    }
    
    private byte[] decrypt(byte[] encrypted) {
        // Decryption logic here
        return encrypted;
    }
}

// Usage
ClassLoader loader = new EncryptedClassLoader("/path/to/encrypted");
Class<?> clazz = loader.loadClass("com.example.SecureClass");
```

---

## Interview Questions on ClassLoaders

**Q: Can you load same class with different ClassLoaders?**
- ✅ Yes - they become different classes!
- Different instances even if bytecode is identical
- Security benefit: Plugins can't access each other's classes

**Q: What happens if child ClassLoader loads same class as parent?**
- Parent delegation model prevents this
- Parent is asked first, so parent's version is always used
- Prevents security bypasses

**Q: Why parent delegation matters:**
- ✅ Security: System classes can't be overridden
- ✅ Consistency: Only one version of each system class
- ❌ Can be bypassed by breaking the contract (not recommended)

---

## 6. Difference between String vs StringBuffer vs StringBuilder

---

## Quick Answer
- **String**: Immutable, thread-safe, slower for concatenation
- **StringBuffer**: Mutable, thread-safe (synchronized), slower due to locks
- **StringBuilder**: Mutable, NOT thread-safe, fastest for string manipulation

---

## Detailed Comparison

| Feature | String | StringBuffer | StringBuilder |
|---------|--------|--------------|---------------|
| **Mutability** | ❌ Immutable | ✅ Mutable | ✅ Mutable |
| **Thread-Safe** | ✅ Yes | ✅ Yes | ❌ No |
| **Performance** | 🐢 Slow | Medium | ⚡ Fast |
| **Concatenation** | Creates new | Appends | Appends |
| **Memory** | High | Low | Low |
| **Use Case** | Constants | Multi-thread | Single-thread |

---

## Performance Example

```java
// String in loop (SLOW - creates 1000 objects)
String result = "";
for (int i = 0; i < 1000; i++) {
    result += i;  // Creates new String each time
}

// StringBuilder (FAST - single object)
StringBuilder sb = new StringBuilder();
for (int i = 0; i < 1000; i++) {
    sb.append(i);
}
String result = sb.toString();
```

**Result**: StringBuilder ~100x faster than String!

---

## When to Use Each

```
Fixed/Display/Constants?
    → Use String
    
Single-threaded loops?
    → Use StringBuilder (FASTEST)
    
Multi-threaded environment?
    → Use StringBuffer (THREAD-SAFE)
    
Immutability required?
    → Use String
```

---

## 7. synchronized vs ReentrantLock

---

## Quick Answer
- **synchronized**: Keyword, simpler, automatic release, no flexibility
- **ReentrantLock**: Class, more features, manual locking, flexible, better performance

---

## Detailed Comparison

| Feature | synchronized | ReentrantLock |
|---------|-------------|---------------|
| **Type** | Keyword | Class |
| **Acquisition** | Automatic | Manual (lock()) |
| **Release** | Automatic | Manual (unlock()) |
| **Timeout** | ❌ No | ✅ Yes (tryLock) |
| **Condition Variables** | ❌ Limited | ✅ Yes |
| **Interruptible** | ❌ No | ✅ Yes |
| **Performance** | Good | Better |
| **Fair Lock** | ❌ No | ✅ Optional |

---

## Code Examples

```java
// synchronized - Simple but limited
synchronized void incrementCounter() {
    counter++;  // Automatic lock/unlock
}  // Lock automatically released

// ReentrantLock - Manual but flexible
private ReentrantLock lock = new ReentrantLock();

void incrementCounter() {
    lock.lock();
    try {
        counter++;
    } finally {
        lock.unlock();  // MUST use try-finally
    }
}

// ReentrantLock with timeout
boolean tryIncrement() {
    try {
        if (lock.tryLock(2, TimeUnit.SECONDS)) {
            try {
                counter++;
                return true;
            } finally {
                lock.unlock();
            }
        }
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
    }
    return false;
}

// ReentrantLock with Condition variables
private ReentrantLock lock = new ReentrantLock();
private Condition notEmpty = lock.newCondition();
private Queue<String> queue = new LinkedList<>();

void put(String item) throws InterruptedException {
    lock.lock();
    try {
        queue.add(item);
        notEmpty.signalAll();  // Wake waiting threads
    } finally {
        lock.unlock();
    }
}

String take() throws InterruptedException {
    lock.lock();
    try {
        while (queue.isEmpty()) {
            notEmpty.await();  // Wait for item
        }
        return queue.poll();
    } finally {
        lock.unlock();
    }
}

// Fair vs Non-fair locking
ReentrantLock fairLock = new ReentrantLock(true);   // Fair
ReentrantLock unfairLock = new ReentrantLock(false); // Non-fair (default)
```

---

## Interview Gotchas

**Q: Why use try-finally with ReentrantLock?**
```java
// WRONG - if exception occurs, lock never released
lock.lock();
doSomething();  // Exception here?
lock.unlock();  // Never executed!

// RIGHT - lock always released
lock.lock();
try {
    doSomething();
} finally {
    lock.unlock();  // Always executed
}
```

**Q: When should you use synchronized vs ReentrantLock?**
- Use **synchronized**: Simple cases, no advanced features needed
- Use **ReentrantLock**: Need timeout, interruptibility, or multiple conditions

**Q: What's "reentrant" mean?**
- Same thread can acquire lock multiple times
- Lock count is maintained
- Must unlock same number of times to fully release

```java
ReentrantLock lock = new ReentrantLock();
lock.lock();     // Count = 1
lock.lock();     // Count = 2 (same thread, allowed)
lock.unlock();   // Count = 1
lock.unlock();   // Count = 0 (fully released)
```

---

## 9. volatile vs Atomic

---

## Quick Answer
- **volatile**: Ensures visibility and ordering, no atomicity for compound operations
- **Atomic**: Provides visibility, ordering, AND atomicity using CAS (Compare-And-Swap)

---

## Detailed Comparison

| Feature | volatile | Atomic |
|---------|----------|--------|
| **Visibility** | ✅ Yes | ✅ Yes |
| **Ordering** | ✅ Yes | ✅ Yes |
| **Atomicity** | ❌ No | ✅ Yes |
| **Performance** | ⚡ Faster | Medium |
| **Use Case** | Flags, state | Counters, IDs |

---

## Code Examples - The Problem

```java
// PROBLEM: volatile counter++ is NOT atomic
class VolatileCounter {
    private volatile int count = 0;
    
    void increment() {
        count++;  // NOT atomic! Three operations:
        // 1. Read count (say value is 5)
        // 2. Increment (5 + 1 = 6)
        // 3. Write back (6)
    }
}

// Race condition with 2 threads:
// Thread 1: Read (5) → Increment → Write (6)
// Thread 2: Read (5) → Increment → Write (6)  [reads before Thread 1 writes]
// Result: count = 6 instead of 7!

// SOLUTION: Use AtomicInteger
class AtomicCounter {
    private AtomicInteger count = new AtomicInteger(0);
    
    void increment() {
        count.incrementAndGet();  // Atomic operation
    }
}
```

---

## CAS (Compare-And-Swap) Implementation

### What is CAS?

**CAS (Compare-And-Swap)** is a CPU-level atomic instruction that enables lock-free thread-safe operations. It's the foundation of all `java.util.concurrent.atomic` classes.

### How CAS Works (3 Parameters)

```
CAS(memory_location, expected_value, new_value)

1. Read current value at memory_location
2. Compare it with expected_value
3. If EQUAL → update to new_value (SUCCESS)
   If NOT EQUAL → do nothing (FAILURE)
4. Return: true (success) or false (failure)

ALL 3 STEPS HAPPEN AS ONE ATOMIC CPU INSTRUCTION!
```

### Visual Example

```
Initial: counter = 5

Thread 1: CAS(counter, 5, 6)     Thread 2: CAS(counter, 5, 6)
          ↓                                ↓
    Read: 5                          Read: 5
    Compare: 5 == 5? YES            Compare: 5 == 5? YES
    Update: 6                        (But Thread 1 already changed it!)
    Return: TRUE                     Compare: 5 == 6? NO
                                     Return: FALSE (retry!)

Thread 2 retries:
    CAS(counter, 6, 7)
    Read: 6
    Compare: 6 == 6? YES
    Update: 7
    Return: TRUE

Final: counter = 7 ✅ (Both increments succeeded!)
```

### Java Implementation (Simplified)

```java
// How AtomicInteger works internally (conceptual)
class AtomicCounter {
    private volatile int value = 0;
    
    // CAS operation: atomic read-compare-write
    // In reality, this calls sun.misc.Unsafe.compareAndSwapInt()
    // which maps to CPU instruction: CMPXCHG (x86) or LDREX/STREX (ARM)
    public boolean compareAndSet(int expect, int update) {
        // This is ONE atomic CPU instruction - not synchronized!
        return Unsafe.compareAndSwapInt(this, VALUE_OFFSET, expect, update);
    }
    
    // Increment using CAS with retry loop
    public void increment() {
        int current;
        int next;
        do {
            current = value;           // 1. Read current value
            next = current + 1;        // 2. Calculate new value
        } while (!compareAndSet(current, next));  // 3. Try to update, retry if failed
    }
}
```

### Why CAS is Better Than Locks?

| Aspect | synchronized/Lock | CAS |
|--------|-------------------|-----|
| **Blocking** | Yes (thread waits) | No (retry instead) |
| **Context Switch** | Yes (expensive) | No |
| **Deadlock Risk** | Yes | No |
| **Performance** | Lower (lock overhead) | Higher (no lock) |
| **Starvation** | Possible | Possible (under high contention) |

### Actual Usage with AtomicInteger

```java
AtomicInteger counter = new AtomicInteger(0);

// These all use CAS internally:
counter.incrementAndGet();        // ++counter (returns new value)
counter.getAndIncrement();        // counter++ (returns old value)
counter.addAndGet(5);             // counter += 5
counter.getAndSet(10);            // Set to 10, return old value
counter.compareAndSet(10, 11);    // CAS: if 10, set to 11

// Advanced: compute with function
counter.updateAndGet(x -> x * 2);           // Double the value atomically
counter.accumulateAndGet(5, (x, y) -> x + y); // Add 5 atomically
```

### ABA Problem (Advanced Interview Topic)

```
CAS has a subtle bug called "ABA Problem":

1. Thread 1: Read value = A
2. Thread 1: (gets preempted)
3. Thread 2: Changes A → B → A
4. Thread 1: CAS(A, A, C) → SUCCESS! (but value was modified!)

Thread 1 doesn't know the value changed and came back!

Solution: Use AtomicStampedReference (adds version number)
```

```java
// AtomicStampedReference solves ABA problem
AtomicStampedReference<String> ref = new AtomicStampedReference<>("A", 0);

int[] stampHolder = new int[1];
String current = ref.get(stampHolder);  // Get value AND stamp
int stamp = stampHolder[0];

// CAS with stamp - detects ABA!
ref.compareAndSet(current, "B", stamp, stamp + 1);
```

---

## Atomic Types Available

```java
// Primitive atomics
AtomicInteger count = new AtomicInteger(0);
AtomicLong bigCount = new AtomicLong(0);
AtomicBoolean flag = new AtomicBoolean(false);

// Reference atomics
AtomicReference<String> ref = new AtomicReference<>("initial");

// Array atomics
AtomicIntegerArray array = new AtomicIntegerArray(10);
array.getAndIncrement(5);  // Atomic operations on array elements

// Field updaters (for existing fields)
AtomicIntegerFieldUpdater<MyClass> updater = 
    AtomicIntegerFieldUpdater.newUpdater(MyClass.class, "value");
```

---

## Interview Questions

**Q: When is volatile enough and when do you need Atomic?**
```java
// volatile is ENOUGH for:
volatile boolean flag = false;
volatile String status = "";

// Atomic is NEEDED for:
int counter;        // counter++ not atomic
synchronized int value;  // Can't use volatile keyword on sync

// Use Atomic for compound operations
counter++;          // ❌ volatile not enough
counter = counter + 5;  // ❌ volatile not enough
if (counter == 0) counter = 1;  // ❌ volatile not enough
```

**Q: Performance: volatile vs Atomic?**
- **volatile**: Cheaper - just visibility/ordering guarantee
- **Atomic**: More expensive - must retry CAS on contention
- Use volatile for simple flags, Atomic for counters

---

## 10. How do you debug memory leaks in Java?

---

## Quick Answer
Use tools like JProfiler, VisualVM, Eclipse MAT to capture heap dumps, analyze object retention, and identify objects that aren't garbage collected due to unreleased references.

---

## Common Memory Leak Causes

1. **Static Collections**: Never cleaned, keeps growing
2. **Unclosed Resources**: Files, streams not closed on exception
3. **Listener Leaks**: Listeners added but never removed
4. **Inner Class References**: Inner class holds outer class reference
5. **ThreadLocal Leaks**: ThreadLocal not cleaned up in thread pool

---

## Code Examples of Memory Leaks

```java
// LEAK 1: Static collection never cleared
class Cache {
    static List<String> cache = new ArrayList<>();  // Never cleared!
    
    void addToCache(String item) {
        cache.add(item);  // Keeps growing forever
    }
}

// FIX: Use bounded cache or clear periodically
class BoundedCache {
    static final int MAX_SIZE = 1000;
    static List<String> cache = new ArrayList<>();
    
    void addToCache(String item) {
        if (cache.size() >= MAX_SIZE) {
            cache.clear();  // Prevent unbounded growth
        }
        cache.add(item);
    }
}

// LEAK 2: Unclosed resources
class ResourceLeak {
    void processFile(String filename) throws IOException {
        FileInputStream fis = new FileInputStream(filename);
        BufferedReader reader = new BufferedReader(new InputStreamReader(fis));
        String line = reader.readLine();
        System.out.println(line);
        // LEAK! If exception occurs, streams never closed
    }
}

// FIX: Try-with-resources
class ResourceFixed {
    void processFile(String filename) throws IOException {
        try (FileInputStream fis = new FileInputStream(filename);
             BufferedReader reader = new BufferedReader(new InputStreamReader(fis))) {
            String line = reader.readLine();
            System.out.println(line);
        }  // Auto-closed, even on exception
    }
}

// LEAK 3: Listener leak
class UIComponent {
    private List<Listener> listeners = new ArrayList<>();
    
    void addListener(Listener l) {
        listeners.add(l);
    }
    
    // LEAK! Listener never removed
}

// FIX: Remove listener when no longer needed
class UIComponentFixed {
    void removeListener(Listener l) {
        listeners.remove(l);  // Must be called
    }
}

// LEAK 4: Inner class holding outer reference
class OuterClass {
    byte[] bigArray = new byte[10 * 1024 * 1024];  // 10MB
    
    class InnerClass {
        void process() {
            System.out.println(bigArray.length);  // Holds reference to outer
        }
    }
}

// When InnerClass instance kept, OuterClass never garbage collected!

// LEAK 5: ThreadLocal in thread pool
class ThreadLocalLeak {
    static ThreadLocal<Connection> connTL = new ThreadLocal<>();
    
    void getConnection() {
        Connection conn = createConnection();
        connTL.set(conn);  // LEAK if not removed!
    }
}

// FIX: Always clean up in finally or try-with-resources
class ThreadLocalFixed {
    static ThreadLocal<Connection> connTL = new ThreadLocal<>();
    
    void getConnection() {
        try {
            Connection conn = createConnection();
            connTL.set(conn);
            // Use connection
        } finally {
            connTL.remove();  // MUST clean up
        }
    }
}
```

---

## Debugging Tools

### 1. JMap - Capture heap dump
```bash
# Get process ID
jps

# Capture heap dump
jmap -dump:live,format=b,file=heap.bin <PID>

# Analyze (basic)
jmap -heap <PID>
```

### 2. JStat - Monitor GC in real-time
```bash
# Monitor GC every 1000ms
jstat -gc <PID> 1000

# Output columns:
# S0C: Survivor 0 capacity
# S1C: Survivor 1 capacity
# EC: Eden capacity
# OC: Old generation capacity
# FGC: Full GC count
```

### 3. VisualVM - GUI tool
```bash
# Launch VisualVM
jvisualvm

# Features:
# - Real-time heap monitoring
# - Heap dump capture
# - Thread monitoring
# - CPU profiling
```

### 4. Eclipse MAT - Deep analysis
```bash
# Download from: https://www.eclipse.org/mat/
# Import heap dump
# Analyze:
# - Leak suspects report
# - Dominator tree
# - Path to GC roots
```

---

## Interview Questions on Memory Leaks

**Q: How do you detect if your app has memory leak?**
- Monitor heap size over time (should stabilize after GC)
- Full GC frequency should be low
- Use: `jstat -gc <PID> 1000 | tail -20` (watch OC and FGC columns)

**Q: What's the difference between memory leak and high memory usage?**
- **Memory leak**: Heap grows indefinitely (even after GC)
- **High memory usage**: Large heap by design (can be normal)

**Q: Best practice to avoid memory leaks?**
- Use try-with-resources for all resources
- Always remove listeners when done
- Clean ThreadLocal in finally blocks
- Use SoftReference/WeakReference for caches
- Avoid strong references in static collections

---

## 11. Explain thread pool internals (ExecutorService)

---

## Quick Answer
ThreadPool (ExecutorService) manages a pool of reusable threads to efficiently execute tasks. Instead of creating new threads for each task, it uses existing threads from the pool, reducing overhead and improving performance.

---

## ThreadPool Lifecycle

```
Task Submitted
    ↓
Is active threads < core pool size?
    ↙ YES           ↘ NO
  Create thread   Queue full?
    ↓               ↙ YES    ↘ NO
  Execute        Reject   Add to queue
                 task
```

---

## Creating ThreadPools

```java
// Fixed Thread Pool (core = max = N)
ExecutorService pool = Executors.newFixedThreadPool(4);

// Cached Thread Pool (core = 0, max = unlimited)
ExecutorService pool = Executors.newCachedThreadPool();

// Single Thread Executor (core = max = 1)
ExecutorService pool = Executors.newSingleThreadExecutor();

// Scheduled Thread Pool (for delayed/periodic tasks)
ScheduledExecutorService pool = Executors.newScheduledThreadPool(4);

// Work-stealing pool (for parallel tasks)
ExecutorService pool = Executors.newWorkStealingPool();
```

---

## Executor Types Comparison

| Type | Core | Max | Queue | Best For |
|------|------|-----|-------|----------|
| **Fixed** | N | N | Unbounded | General purpose |
| **Cached** | 0 | Unbounded | SynchronousQueue | Short-lived tasks |
| **Single** | 1 | 1 | Unbounded | Sequential tasks |
| **Scheduled** | N | N | Delayed | Scheduled tasks |
| **Work-Stealing** | N | N | Per-thread | Parallel tasks |

---

## Code Examples

```java
// Example 1: Basic usage
ExecutorService pool = Executors.newFixedThreadPool(4);

// Submit task
Future<Integer> future = pool.submit(() -> {
    System.out.println("Task running in thread: " + Thread.currentThread().getName());
    return 42;
});

// Get result
Integer result = future.get();  // Blocks until done
System.out.println("Result: " + result);

// Proper shutdown
pool.shutdown();  // No new tasks accepted
if (!pool.awaitTermination(10, TimeUnit.SECONDS)) {
    pool.shutdownNow();  // Force shutdown
}

// Example 2: Custom ThreadPoolExecutor with rejection policy
ThreadPoolExecutor executor = new ThreadPoolExecutor(
    2,                                    // core pool size
    4,                                    // max pool size
    60, TimeUnit.SECONDS,                 // keep-alive time
    new LinkedBlockingQueue<>(100),       // queue
    new ThreadPoolExecutor.CallerRunsPolicy()  // rejection policy
);

// When queue full and max threads reached, run task in caller thread

// Example 3: Scheduled tasks
ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

// Run once after 5 seconds
scheduler.schedule(() -> System.out.println("Hello"), 5, TimeUnit.SECONDS);

// Run repeatedly every 5 seconds
ScheduledFuture<?> future = scheduler.scheduleAtFixedRate(
    () -> System.out.println("Repeating task"),
    0,           // initial delay
    5,           // period
    TimeUnit.SECONDS
);

// Example 4: Batch processing with CountDownLatch
ExecutorService pool = Executors.newFixedThreadPool(4);
CountDownLatch latch = new CountDownLatch(10);  // Wait for 10 tasks

for (int i = 0; i < 10; i++) {
    pool.submit(() -> {
        try {
            processTask();
        } finally {
            latch.countDown();  // Decrement counter
        }
    });
}

latch.await();  // Wait for all tasks to complete
pool.shutdown();
```

---

## Rejection Policies

When queue is full and max threads reached, what to do?

```java
ThreadPoolExecutor executor;

// 1. CallerRunsPolicy - Run task in caller thread
executor = new ThreadPoolExecutor(2, 2, 60, TimeUnit.SECONDS,
    new LinkedBlockingQueue<>(10),
    new ThreadPoolExecutor.CallerRunsPolicy()
);

// 2. AbortPolicy - Throw exception (default)
executor = new ThreadPoolExecutor(2, 2, 60, TimeUnit.SECONDS,
    new LinkedBlockingQueue<>(10),
    new ThreadPoolExecutor.AbortPolicy()
);

// 3. DiscardPolicy - Silently discard task
executor = new ThreadPoolExecutor(2, 2, 60, TimeUnit.SECONDS,
    new LinkedBlockingQueue<>(10),
    new ThreadPoolExecutor.DiscardPolicy()
);

// 4. DiscardOldestPolicy - Discard oldest task in queue
executor = new ThreadPoolExecutor(2, 2, 60, TimeUnit.SECONDS,
    new LinkedBlockingQueue<>(10),
    new ThreadPoolExecutor.DiscardOldestPolicy()
);

// 5. Custom policy
executor = new ThreadPoolExecutor(2, 2, 60, TimeUnit.SECONDS,
    new LinkedBlockingQueue<>(10),
    new RejectedExecutionHandler() {
        @Override
        public void rejectedExecution(Runnable r, ThreadPoolExecutor executor) {
            System.out.println("Task rejected: " + r);
            // Custom handling
        }
    }
);
```

---

## Interview Questions on ThreadPools

**Q: What's the difference between submit() and execute()?**
```java
ExecutorService pool = Executors.newFixedThreadPool(4);

// execute() - returns void
pool.execute(() -> System.out.println("Task"));

// submit() - returns Future
Future<?> future = pool.submit(() -> System.out.println("Task"));
Integer result = (Integer) future.get();  // Can get result
```

**Q: How do you properly shutdown a ThreadPool?**
```java
// Recommended approach:
pool.shutdown();  // Stop accepting new tasks
try {
    if (!pool.awaitTermination(60, TimeUnit.SECONDS)) {
        pool.shutdownNow();  // Force shutdown
        if (!pool.awaitTermination(10, TimeUnit.SECONDS)) {
            System.err.println("Pool did not terminate");
        }
    }
} catch (InterruptedException e) {
    pool.shutdownNow();
    Thread.currentThread().interrupt();
}
```

**Q: What happens if you don't shutdown the pool?**
- Threads keep running (memory leak)
- Application may not exit (threads prevent JVM shutdown)
- Resources held indefinitely

**Q: How to handle task exceptions in thread pool?**
```java
// With execute() - exception is logged but not visible
pool.execute(() -> {
    throw new RuntimeException("Error");  // Silently caught
});

// With submit() - can handle explicitly
Future<?> future = pool.submit(() -> {
    throw new RuntimeException("Error");
});

try {
    future.get();  // Throws ExecutionException wrapping cause
} catch (ExecutionException e) {
    e.getCause();  // Original exception
}
```

---

## BONUS: Additional Interview Questions

### General JVM & Memory Questions

**Q: What's the difference between Stack and Heap?**
- Stack: Thread-local, method calls, local variables, automatically freed, smaller size
- Heap: Shared, objects, managed by GC, larger size, slower access

**Q: Explain the difference between OutOfMemoryError and StackOverflowError?**
- **OutOfMemoryError**: Heap exhausted (too many objects)
- **StackOverflowError**: Stack exhausted (infinite recursion, too many method calls)

**Q: How do you find the cause of a memory leak?**
1. Capture heap dump: `jmap -dump:live,format=b,file=heap.bin <PID>`
2. Open with Eclipse MAT
3. Run "Leak Suspects" report
4. Analyze "Path to GC Root"

---

### Concurrency Edge Cases

**Q: What's the difference between wait() and sleep()?**
```java
// sleep() - Thread still holds lock
synchronized void method() {
    Thread.sleep(1000);  // Other threads still blocked!
}

// wait() - Thread releases lock
synchronized void method() {
    wait(1000);  // Other threads can acquire lock
    notify();    // Wake waiting thread
}
```

**Q: Can you explain Double-Checked Locking?**
```java
class Singleton {
    private static volatile Singleton instance;  // MUST be volatile
    
    static Singleton getInstance() {
        if (instance == null) {                 // Check 1 (no lock)
            synchronized(Singleton.class) {
                if (instance == null) {         // Check 2 (with lock)
                    instance = new Singleton();
                }
            }
        }
        return instance;
    }
}
```

**Q: What's the benefit of ConcurrentHashMap over Hashtable?**
- Hashtable: Global lock (1 lock for entire table)
- ConcurrentHashMap: Node-level locks (16 segments can be accessed concurrently)

---

### String & Performance

**Q: Why is String immutable?**
- Security: Strings used for passwords, keys
- Performance: Can be cached and reused
- Thread-safety: No synchronization needed
- Hash codes: Can be cached

**Q: What's String interning?**
```java
String s1 = "Hello";      // Created in String pool
String s2 = "Hello";      // Reused from pool
String s3 = new String("Hello");  // New object in heap
System.out.println(s1 == s2);     // true (same reference)
System.out.println(s1 == s3);     // false (different objects)
System.out.println(s1.equals(s3));// true (same value)
```

---

### ClassLoader Advanced

**Q: What's ClassNotFoundException vs NoClassDefFoundError?**
- **ClassNotFoundException**: Thrown when class not found at runtime (dynamic loading)
- **NoClassDefFoundError**: Thrown when class was available at compile-time but not at runtime

**Q: Explain class loading process?**
1. Loading: Read .class bytecode
2. Linking: Verify bytecode, prepare memory
3. Initialization: Execute static blocks and initializers

---

## Best Practices Summary

### ✅ DO:
- Use try-with-resources for all resources
- Always unlock ReentrantLock in finally
- Clean ThreadLocal when done
- Use StringBuilder for string concatenation in loops
- Use ConcurrentHashMap for multi-threaded caching
- Shutdown thread pools properly
- Use volatile for flags, Atomic for counters

### ❌ DON'T:
- Use HashMap in multi-threaded code
- Use `synchronized` keyword when ReentrantLock better
- Create new threads for every task (use ExecutorService)
- Keep references to listeners indefinitely
- Use String concatenation in loops
- Return null from methods (use Optional or exceptions)
- Ignore exception handling in thread pools

---

## Interview Level Cheat Sheet

### For Junior Developer Interview:
- Focus on: JVM basics, HashMap vs ConcurrentHashMap, String basics, basic threading
- Be able to explain: Thread.run() vs Thread.start(), synchronized basics, Stack vs Heap
- Code examples for: String concatenation, HashMap usage

### For Mid-Level Developer Interview:
- Focus on: Memory model, ReentrantLock, Atomic types, GC tuning, ExecutorService
- Be able to explain: Happens-before, CAS operations, thread pool lifecycle, deadlocks
- Deep dive on: Why volatile alone isn't enough, when to use which GC

### For Senior Developer Interview:
- Focus on: Advanced concurrency patterns, performance optimization, production debugging
- Be able to explain: Custom ClassLoaders, GC tuning for specific use cases, memory leak patterns
- Real scenarios: How would you debug production issue with high memory usage?

---

## 12. What is the Purpose of Marker Interface in Java?

---

## Quick Answer
A **marker interface** is an interface with **no methods or fields**. Its sole purpose is to signal or "mark" a class to the JVM or a framework, conveying metadata about that class at runtime.

---

## Built-in Marker Interfaces in Java

| Marker Interface | Package | Purpose |
|-----------------|---------|---------|
| `Serializable` | `java.io` | Marks class for Java serialization |
| `Cloneable` | `java.lang` | Marks class as safe to clone via `Object.clone()` |
| `RandomAccess` | `java.util` | Marks `List` implementations with O(1) random access |
| `Remote` | `java.rmi` | Marks class for RMI (Remote Method Invocation) |

---

## How Marker Interfaces Work

The JVM or framework checks the interface at runtime using `instanceof` or reflection.

```java
// Serializable - no methods at all!
public interface Serializable {
    // Empty - zero methods
}

// JVM checks it internally before serialization:
if (object instanceof Serializable) {
    // proceed with serialization
} else {
    throw new NotSerializableException();
}
```

---

## Code Examples

### Example 1: Serializable in action
```java
// Without Serializable - throws NotSerializableException
class User {
    String name;
    int age;
}

// With Serializable - works correctly
class User implements Serializable {
    private static final long serialVersionUID = 1L;  // Best practice
    String name;
    int age;
}

// Serialize
ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream("user.dat"));
oos.writeObject(new User("Alice", 30));  // Works!

// Deserialize
ObjectInputStream ois = new ObjectInputStream(new FileInputStream("user.dat"));
User user = (User) ois.readObject();
```

### Example 2: Cloneable in action
```java
// Without Cloneable - throws CloneNotSupportedException
class Point {
    int x, y;

    @Override
    public Point clone() throws CloneNotSupportedException {
        return (Point) super.clone();  // Throws if Cloneable not implemented!
    }
}

// With Cloneable - clone() works
class Point implements Cloneable {
    int x, y;

    @Override
    public Point clone() throws CloneNotSupportedException {
        return (Point) super.clone();  // Works!
    }
}
```

### Example 3: Custom Marker Interface
```java
// Define your own marker interface
public interface Auditable {
    // No methods - just a marker
}

// Apply to target classes
public class Order implements Auditable {
    private String orderId;
    private double amount;
}

// Framework/service checks it at runtime
class AuditService {
    void save(Object entity) {
        if (entity instanceof Auditable) {
            auditLog("Saving auditable entity: " + entity.getClass().getName());
        }
        // proceed with save
    }

    private void auditLog(String message) {
        System.out.println("[AUDIT] " + message);
    }
}
```

---

## Marker Interface vs Annotation

Since Java 5, **annotations** can serve the same purpose with more flexibility. However, marker interfaces still have advantages.

| Aspect | Marker Interface | Annotation |
|--------|-----------------|-----------|
| **Compile-time check** | ✅ Yes (`instanceof`) | ❌ Limited |
| **Type safety** | ✅ Enforced by type system | ❌ Not enforced |
| **Method parameters** | ✅ Can restrict type | ❌ Cannot |
| **Flexibility** | ❌ Less flexible | ✅ More flexible |
| **Metadata** | ❌ No values | ✅ Can carry values |
| **Retention** | Always | Configurable |

```java
// Marker Interface: compile-time enforcement
void serialize(Serializable obj) { ... }  // Only Serializable objects allowed!

// Annotation: no compile-time enforcement
void serialize(@Auditable Object obj) { ... }  // Any object accepted
```

---

## Interview Questions on Marker Interfaces

**Q: Why use a marker interface instead of an annotation?**
- Use marker interface when you want **type-system enforcement** at compile time.
- Example: A method that only accepts `Serializable` objects can declare it in the signature, which prevents misuse at compile time.
- Annotations are more flexible but provide no compile-time type-checking in method signatures.

**Q: What happens if a class implements `Cloneable` but does not override `clone()`?**
```java
class Box implements Cloneable {
    int width, height;
    // No clone() override
}

Box b1 = new Box();
Box b2 = (Box) b1.clone();  // Works! Uses Object.clone() (shallow copy)
// But b1 == b2 is false, and field values are copied
```
- It performs a **shallow copy** using `Object.clone()`.
- For deep copy (nested objects), you must override `clone()` explicitly.

**Q: Is using Cloneable considered good practice?**
- Generally **no** — it is widely considered a poorly designed API.
- Prefer copy constructors or factory methods for cloning objects safely.

**Q: What is `serialVersionUID` and why is it important?**
```java
class User implements Serializable {
    private static final long serialVersionUID = 1L;  // Explicit ID
}
```
- It is a version identifier used during deserialization.
- If the class changes and the UID doesn't match, deserialization throws `InvalidClassException`.
- Best practice: always declare it explicitly to avoid unexpected failures.

---

## Summary

- Marker interfaces carry **no methods** — they exist purely to tag a class with meaning.
- The JVM or framework checks them at **runtime via `instanceof`**.
- Java's built-in examples: `Serializable`, `Cloneable`, `RandomAccess`, `Remote`.
- Prefer **annotations** for new custom metadata, but marker interfaces still provide **stronger compile-time type safety** when used in method signatures.

---

## 13. How Can You Break a Singleton? And How to Prevent It?

---

## Quick Answer
A Singleton can be broken in **4 ways**: **Reflection**, **Serialization**, **Cloning**, and **Multiple ClassLoaders**. Each has a specific prevention technique. The **most bulletproof** approach is using an **Enum-based Singleton**, which is immune to all four.

---

## The "Breakable" Singleton (Naive Implementation)

```java
// Basic Singleton — vulnerable to all 4 attacks
public class Singleton {
    private static Singleton instance;

    private Singleton() {}  // private constructor

    public static Singleton getInstance() {
        if (instance == null) {
            instance = new Singleton();
        }
        return instance;
    }
}
```

---

## Way 1: Breaking via Reflection

### How it breaks:
```java
import java.lang.reflect.Constructor;

public class ReflectionBreaker {
    public static void main(String[] args) throws Exception {
        Singleton instance1 = Singleton.getInstance();

        // Get private constructor via reflection
        Constructor<Singleton> constructor = Singleton.class.getDeclaredConstructor();
        constructor.setAccessible(true);  // Override private access!

        // Create a SECOND instance
        Singleton instance2 = constructor.newInstance();

        System.out.println(instance1 == instance2);  // false ← Singleton BROKEN!
        System.out.println(instance1.hashCode());     // different values
        System.out.println(instance2.hashCode());
    }
}
```

### How to prevent:
Throw an exception from the constructor if an instance already exists.

```java
public class Singleton {
    private static Singleton instance;

    private Singleton() {
        // Guard against reflection attack
        if (instance != null) {
            throw new IllegalStateException("Use getInstance() — Singleton already created!");
        }
    }

    public static synchronized Singleton getInstance() {
        if (instance == null) {
            instance = new Singleton();
        }
        return instance;
    }
}
```

---

## Way 2: Breaking via Serialization

### How it breaks:
```java
import java.io.*;

public class SerializationBreaker {
    public static void main(String[] args) throws Exception {
        Singleton instance1 = Singleton.getInstance();

        // Serialize to file
        ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream("singleton.ser"));
        oos.writeObject(instance1);
        oos.close();

        // Deserialize — creates a NEW object!
        ObjectInputStream ois = new ObjectInputStream(new FileInputStream("singleton.ser"));
        Singleton instance2 = (Singleton) ois.readObject();
        ois.close();

        System.out.println(instance1 == instance2);  // false ← Singleton BROKEN!
    }
}
```

### How to prevent:
Implement `readResolve()` to return the existing instance during deserialization.

```java
public class Singleton implements Serializable {
    private static final long serialVersionUID = 1L;
    private static Singleton instance;

    private Singleton() {}

    public static Singleton getInstance() {
        if (instance == null) {
            instance = new Singleton();
        }
        return instance;
    }

    // Called by JVM during deserialization — return existing instance
    protected Object readResolve() {
        return instance;  // Prevents new object creation
    }
}
```

---

## Way 3: Breaking via Cloning

### How it breaks:
```java
public class CloningBreaker {
    public static void main(String[] args) throws Exception {
        Singleton instance1 = Singleton.getInstance();

        // If Singleton implements Cloneable
        Singleton instance2 = (Singleton) instance1.clone();

        System.out.println(instance1 == instance2);  // false ← Singleton BROKEN!
    }
}
```

### How to prevent:
Override `clone()` to throw `CloneNotSupportedException` (or return the same instance).

```java
public class Singleton {
    private static Singleton instance;

    private Singleton() {}

    public static Singleton getInstance() {
        if (instance == null) {
            instance = new Singleton();
        }
        return instance;
    }

    @Override
    protected Object clone() throws CloneNotSupportedException {
        throw new CloneNotSupportedException("Singleton cannot be cloned!");
        // OR: return instance;  (return existing instance silently)
    }
}
```

---

## Way 4: Breaking via Multiple ClassLoaders

### How it breaks:
```java
// Two different ClassLoaders each load Singleton independently
ClassLoader loader1 = new URLClassLoader(new URL[]{new File(".").toURI().toURL()});
ClassLoader loader2 = new URLClassLoader(new URL[]{new File(".").toURI().toURL()});

Class<?> cls1 = loader1.loadClass("com.example.Singleton");
Class<?> cls2 = loader2.loadClass("com.example.Singleton");

Object instance1 = cls1.getMethod("getInstance").invoke(null);
Object instance2 = cls2.getMethod("getInstance").invoke(null);

System.out.println(instance1 == instance2);           // false ← Singleton BROKEN!
System.out.println(instance1.getClass() == instance2.getClass()); // false (different classes!)
```

### How to prevent:
Use a shared parent ClassLoader or the Enum-based approach (both instances share the bootstrap ClassLoader).

```java
// Ensure consistent ClassLoader usage
public class Singleton {
    private static Singleton instance;

    private Singleton() {}

    public static Singleton getInstance() {
        // Force load using application ClassLoader
        if (instance == null) {
            instance = new Singleton();
        }
        return instance;
    }
}
// Best defense: Use Enum Singleton (immune to ClassLoader issues)
```

---

## The Ultimate Solution: Enum Singleton

**Enum-based Singleton is immune to ALL four breaking methods** — it is the recommended approach per *Effective Java* by Joshua Bloch.

```java
public enum Singleton {
    INSTANCE;  // Only one instance, guaranteed by JVM

    private int value;

    public int getValue() {
        return value;
    }

    public void setValue(int value) {
        this.value = value;
    }

    public void doSomething() {
        System.out.println("Singleton operation");
    }
}

// Usage
Singleton s = Singleton.INSTANCE;
s.doSomething();
```

### Why Enum is immune to all attacks:

| Attack | Normal Singleton | Enum Singleton |
|--------|-----------------|----------------|
| **Reflection** | ❌ Vulnerable | ✅ JVM throws `IllegalArgumentException` — cannot instantiate enums via reflection |
| **Serialization** | ❌ Vulnerable | ✅ JVM guarantees enum deserialization returns the same instance |
| **Cloning** | ❌ Vulnerable | ✅ Enums cannot be cloned — `clone()` is `final` and throws `CloneNotSupportedException` |
| **ClassLoaders** | ❌ Vulnerable | ✅ Enum constants are loaded once per ClassLoader hierarchy |
| **Thread Safety** | ⚠️ Needs `synchronized` | ✅ JVM guarantees thread-safe initialisation |

```java
// Proof: Reflection attack fails on Enum
try {
    Constructor<Singleton> constructor = Singleton.class.getDeclaredConstructor(String.class, int.class);
    constructor.setAccessible(true);
    Singleton s = constructor.newInstance("INSTANCE", 0);  // ← Throws!
} catch (Exception e) {
    System.out.println(e.getMessage());
    // "Cannot reflectively create enum objects"
}
```

---

## Thread-Safe Singleton (Non-Enum, Production-Grade)

If you can't use enum (e.g., extending a class), use the **Bill Pugh / Initialization-on-demand holder** pattern:

```java
public class Singleton {
    private Singleton() {
        if (SingletonHolder.INSTANCE != null) {
            throw new IllegalStateException("Use getInstance()!");
        }
    }

    // Inner static class — loaded only on first access (lazy + thread-safe)
    private static class SingletonHolder {
        private static final Singleton INSTANCE = new Singleton();
    }

    public static Singleton getInstance() {
        return SingletonHolder.INSTANCE;
    }

    // Prevent serialization attack
    protected Object readResolve() {
        return SingletonHolder.INSTANCE;
    }

    // Prevent cloning attack
    @Override
    protected Object clone() throws CloneNotSupportedException {
        throw new CloneNotSupportedException("Singleton cannot be cloned!");
    }
}
```

**Why this is the best non-enum approach:**
- ✅ Lazy loading (class loaded only when `getInstance()` is first called)
- ✅ Thread-safe without `synchronized` (JVM class loading is inherently thread-safe)
- ✅ No performance overhead
- ✅ Combined with constructor guard + `readResolve()` + `clone()` override = fully protected

---

## All 4 Methods + Prevention — Summary Table

| Method | How It Breaks Singleton | Prevention |
|--------|------------------------|------------|
| **Reflection** | `getDeclaredConstructor().setAccessible(true).newInstance()` | Throw `IllegalStateException` in constructor if instance exists |
| **Serialization** | `readObject()` creates a new object | Implement `readResolve()` to return existing instance |
| **Cloning** | `clone()` creates a copy | Override `clone()` to throw `CloneNotSupportedException` |
| **ClassLoaders** | Each ClassLoader creates own instance | Use Enum Singleton or ensure single ClassLoader |
| **Enum (best)** | ✅ Cannot be broken | JVM handles all of the above automatically |

---

## Interview Questions on Singleton

**Q: Which way to create Singleton is best practice?**
- **Enum Singleton** — recommended by Joshua Bloch (*Effective Java*, Item 3). Immune to reflection, serialization, cloning, and multi-classloader issues.

**Q: Is Double-Checked Locking safe?**
```java
// MUST use volatile — without it, partially-initialised object may be visible
public class Singleton {
    private static volatile Singleton instance;  // volatile is CRITICAL

    public static Singleton getInstance() {
        if (instance == null) {                  // First check (no lock)
            synchronized (Singleton.class) {
                if (instance == null) {          // Second check (with lock)
                    instance = new Singleton();
                }
            }
        }
        return instance;
    }
}
// Without volatile: JVM instruction reorder can expose half-constructed object
```

**Q: Can you have a Singleton that extends another class?**
- Enum cannot extend a class, so use the **Bill Pugh holder pattern** instead.
- Enum can still **implement interfaces**.

```java
public interface Config { String get(String key); }

public enum AppConfig implements Config {
    INSTANCE;

    @Override
    public String get(String key) {
        return System.getProperty(key);
    }
}
```

**Q: What's the difference between Singleton and static class?**

| Aspect | Singleton | Static Class |
|--------|-----------|-------------|
| **Inheritance** | ✅ Can extend/implement | ❌ Cannot extend |
| **Lazy loading** | ✅ Possible | ❌ Loaded with class |
| **Interfaces** | ✅ Can implement | ❌ Limited |
| **Serialization** | ✅ Possible | ❌ Not straightforward |
| **Testability** | ✅ Can mock | ❌ Hard to mock |
| **State** | ✅ Instance state | ❌ Only static state |

---

## Summary

This guide covers the most important Core Java interview topics with practical examples and comparison tables. Each topic includes:

- Quick answers for immediate response
- Detailed explanations and code examples
- Comparison tables for easy reference
- Real-world use cases
- Interview tips and common questions

All answers are interview-grade and production-ready!
