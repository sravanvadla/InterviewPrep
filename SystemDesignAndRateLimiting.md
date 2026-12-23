# Rate Limiting & System Design

## Q0. What is the difference between Functional and Non-Functional Requirements?

### Answer:

In interviews, this question checks whether you can separate **what the system should do** from **how well it should do it**.

| Type | Meaning | Typical Format | Example |
|---|---|---|---|
| **Functional Requirement (FR)** | Business behavior/features | User stories, use cases | "User can place an order and receive confirmation." |
| **Non-Functional Requirement (NFR)** | Quality attributes/constraints | Measurable targets (SLO/SLA) | "Checkout API p95 latency < 200ms at 2k RPS." |

### Real-world e-commerce example

**Functional requirements:**
1. User registration and login
2. Search products by name/category
3. Add to cart and place order
4. Pay via card/UPI/wallet
5. Track order status

**Non-functional requirements:**
1. Availability: 99.95% monthly uptime
2. Performance: p95 latency < 250ms for product search
3. Scalability: handle 10x traffic during sale events
4. Security: OWASP controls, encryption in transit/at rest, MFA for admin
5. Reliability: no duplicate orders on retry (idempotency)
6. Observability: logs, metrics, traces with alerting

### How to answer in system design interviews

```text
Step 1: Clarify top 3 functional requirements.
Step 2: Clarify top 3 non-functional requirements.
Step 3: Prioritize trade-offs (latency vs consistency vs cost).
Step 4: Design architecture around those priorities.
```

### Common interview mistakes

1. Listing vague NFRs like "system should be fast" (not measurable)
2. Ignoring scale numbers (RPS, data volume, concurrent users)
3. Mixing FR and NFR in one bucket
4. Forgetting security and disaster recovery constraints

### Interview-ready concise response

"Functional requirements describe features and behaviors, like user login or order placement. Non-functional requirements define quality targets, like latency, throughput, availability, security, and scalability. I always convert NFRs into measurable numbers first, because architecture decisions depend on them."

---

## Q1. Rate Limiting: Concept & Implementation

### Answer:

**Rate Limiting** = Control number of requests per time period

### Why It's Important:

```
Without Rate Limiting:
├─ Single user can spam 1000 requests/second
├─ Server overloaded
├─ Other users get slow responses
└─ Denial of Service (DoS) attack possible

With Rate Limiting:
├─ Each user: 100 requests/minute max
├─ Excess requests: 429 (Too Many Requests)
└─ Fair usage for all
```

### Where to Implement:

| Location | Pros | Cons |
|----------|------|------|
| **API Gateway** | Catches early, protects backend | Single point of failure |
| **Application** | Flexible rules per endpoint | Resource wasteful |
| **Database** | Protects expensive queries | Late in pipeline |

**Best Practice**: Implement at **API Gateway level**

### Implementation Approaches:

#### 1. **Token Bucket Algorithm** (Recommended)

```
Bucket fills at rate = capacity / window_size

Example: 100 requests/minute
├─Bucket capacity: 100 tokens
├─ Refill rate: 100/60 = 1.67 tokens/second
└─ Each request costs 1 token

Request arrives:
├─ If tokens available: Grant, consume 1 token
└─ If tokens empty: Reject (429)

Timeline:
Tokens: 100 → 99 → 98 → 97 ... (decrease per request)
Every second: +1.67 tokens (refill)
```

**Code:**

```java
@Component
public class TokenBucketRateLimiter {
    
    private Map<String, TokenBucket> buckets = new ConcurrentHashMap<>();
    
    public boolean allowRequest(String userId) {
        TokenBucket bucket = buckets.computeIfAbsent(userId, 
            k -> new TokenBucket(100, 100.0 / 60));  // 100 tokens/minute
        
        return bucket.consume(1);
    }
    
    @Data
    @AllArgsConstructor
    private static class TokenBucket {
        private double tokens;
        private double refillRate;  // tokens per second
        private long lastRefillTime = System.nanoTime();
        
        public synchronized boolean consume(int required) {
            refill();  // Top up first
            
            if (tokens >= required) {
                tokens -= required;
                return true;
            }
            return false;
        }
        
        private void refill() {
            long now = System.nanoTime();
            long elapsedNanos = now - lastRefillTime;
            double elapsedSeconds = elapsedNanos / 1_000_000_000.0;
            
            tokens += elapsedSeconds * refillRate;
            tokens = Math.min(tokens, 100);  // Max capacity
            
            lastRefillTime = now;
        }
    }
}
```

#### 2. **Leaky Bucket Algorithm**

```
Bucket fills at request rate
Bucket empties at processing rate (constant)

Example: Process 10 requests/second
├─ Incoming requests: Variable (could spike to 1000/s)
├─ Processing rate: Constant 10/second
└─ When full: Drop excess requests

Good for: Smoothing traffic spikes
```

**Comparison:**
- Token Bucket: Allows bursts
- Leaky Bucket: Constant rate

#### 3. **Sliding Window Counter**

```
Count requests in last N minutes

Example: 100 requests/minute
└─ Last 60 seconds: Count requests
   └─ If count >= 100: Reject new requests

Simple but less accurate (edge cases)
```

---

### Spring Boot Integration:

```xml
<dependency>
    <groupId>io.github.bucket4j</groupId>
    <artifactId>bucket4j-core</artifactId>
    <version>7.6.0</version>
</dependency>
```

```java
@Component
public class RateLimitInterceptor implements HandlerInterceptor {
    
    @Autowired
    private Bucket4jService bucket4jService;
    
    @Override
    public boolean preHandle(HttpServletRequest request, 
                           HttpServletResponse response, 
                           Object handler) throws Exception {
        
        String userId = request.getHeader("User-ID");
        
        if (!bucket4jService.allowRequest(userId)) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.getWriter().write("429: Too Many Requests");
            return false;
        }
        
        return true;
    }
}

@Service
public class Bucket4jService {
    
    private Map<String, Bucket> buckets = new ConcurrentHashMap<>();
    
    public boolean allowRequest(String userId) {
        Bucket bucket = buckets.computeIfAbsent(userId, k -> 
            Bucket4j.builder()
                .addLimit(Limit.of(100, Bandwidth.per(Duration.ofMinutes(1))))
                .build()
        );
        
        return bucket.tryConsume(1);
    }
}
```

---

## Q2. Best Place to Implement Rate Limiting

### Answer:

**Layered Approach (Defense in Depth):**

```
1. API Gateway (First line)
   ├─ Global rate limit: 10,000 requests/second
   └─ Per-user: 100 requests/minute
   
2. Application Level
   ├─ Endpoint-specific: /expensive-endpoint → 10/minute
   └─ Resource protection
   
3. Database Level
   ├─ Connection pool limiting
   └─ Query timeout
```

### Recommended: **API Gateway**

**Why?**
```
✅ Catches attacks early (before reaching app)
✅ Centralized management
✅ Protects all services
✅ Fair to all users before expensive operations
```

**Example - Spring Cloud Gateway:**

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: user-service
          uri: lb://user-service
          predicates:
            - Path=/api/users/**
          filters:
            - name: RequestRateLimiter
              args:
                redis-rate-limiter:
                  replenishRate: 100      # Requests per second
                  burstCapacity: 200      # Max burst
                key-resolver: "#{@userKeyResolver}"
```

```java
@Bean
public KeyResolver userKeyResolver() {
    return exchange -> 
        Mono.just(exchange.getRequest()
            .getHeaders()
            .getFirst("User-ID"));
}
```

---

## Q3. Token Bucket vs Leaky Bucket

### Answer:

Already covered in Q1.

| Feature | Token Bucket | Leaky Bucket |
|---------|---|---|
| **Tokens** | Accumulate, burst allowed | N/A |
| **Rate** | Variable throughput | Fixed throughput |
| **Burst** | ✅ Allowed | ❌ No |
| **Implementation** | Simpler | More complex |
| **Use Case** | APIs | Traffic smoothing |

---

## Q4. What is Bulkheading and Adaptive Concurrency Limiting in Rate Limiting?

### Answer:

**Bulkheading** = Isolate resources to prevent cascading failures
**Adaptive Concurrency Limiting** = Dynamic limit adjustment based on real-time system health

---

### BULKHEADING PATTERN

#### What is Bulkheading?

Bulkheading is an isolation pattern inspired by ship design. Ships have compartments (bulkheads) that prevent water from spreading if one section leaks, saving the entire ship.

In microservices: **Isolate failures in one service so it doesn't crash everything else.**

```
Without Bulkheading:
┌─────────────────────────────┐
│    Shared Thread Pool       │
│  (100 threads, all services)│
│                             │
│ ┌───────────┐ ┌─────────┐  │
│ │ User API  │ │Payment  │  │
│ │ (80 req)  │ │ API     │  │
│ │           │ │ (block) │  │
│ └───────────┘ └─────────┘  │
│     ↓              ↓         │
│ All 100 threads stuck waiting for Payment API
│ User API can't respond either ❌ CASCADING FAILURE
└─────────────────────────────┘

With Bulkheading:
┌──────────────────┐  ┌──────────────────┐
│  User Service    │  │  Payment Service │
│ Thread Pool: 50  │  │ Thread Pool: 30  │
│                  │  │                  │
│ ┌──────────────┐ │  │ ┌──────────────┐ │
│ │ User API (1) │ │  │ │ Payment (B)  │ │
│ │ Processing ✓ │ │  │ │ BLOCKED ✗    │ │
│ │ 48 threads   │ │  │ │ 30 threads   │ │
│ │ available    │ │  │ │ exhausted    │ │
│ └──────────────┘ │  │ └──────────────┘ │
│ User API WORKS ✓ │  │ Payment API FAILS│
└──────────────────┘  └──────────────────┘
```

#### Types of Bulkheading

**1. Thread Pool Bulkheading (Most Common)**

```java
// Each service gets isolated thread pool
@Component
public class BulkheadConfiguration {
    
    // User Service: 50 threads
    @Bean("userThreadpool")
    public Executor userThreadPool() {
        return Executors.newFixedThreadPool(50);
    }
    
    // Payment Service: 30 threads
    @Bean("paymentThreadpool")
    public Executor paymentThreadPool() {
        return Executors.newFixedThreadPool(30);
    }
    
    // Order Service: 40 threads
    @Bean("orderThreadpool")
    public Executor orderThreadPool() {
        return Executors.newFixedThreadPool(40);
    }
}

@Service
public class UserService {
    @Async("userThreadpool")
    public CompletableFuture<User> getUser(Long id) {
        return CompletableFuture.completedFuture(userRepository.findById(id).orElse(null));
    }
}

@Service
public class PaymentService {
    @Async("paymentThreadpool")
    public CompletableFuture<Payment> processPayment(PaymentRequest req) {
        // Even if this is slow, doesn't affect userThreadpool
        return CompletableFuture.completedFuture(paymentGateway.charge(req));
    }
}
```

**Real-world scenario:**
```
Payment gateway is slow (10s response time)
├─ Payment Service threads: All 30 blocking
├─ User Service threads: Still have 50 available
├─ Users can still browse
└─ Only payment operations slow down ✓ CONTAINED FAILURE
```

**2. Semaphore Bulkheading** (Lightweight - with Resilience4j)

```java
@Service
public class PaymentService {
    
    @Bulkhead(name = "paymentBulkhead", type = Bulkhead.Type.SEMAPHORE)
    public String processPayment(PaymentRequest request) {
        // Max 20 concurrent requests to this method
        // 21st request: Rejected immediately (BulkheadFullException)
        return paymentGateway.charge(request);
    }
}

# application.yml
resilience4j:
  bulkhead:
    instances:
      paymentBulkhead:
        maxConcurrentCalls: 20          # Max concurrent calls
        maxWaitDuration: 1000ms         # How long to wait for slot
        fairCallHandlingStrategyEnabled: true
```

**3. Database Connection Pool Bulkheading**

```yaml
# Separate pools for different services
spring:
  datasource:
    primary:  # User data
      url: jdbc:mysql://db.example.com/users
      hikari:
        maximum-pool-size: 30
    payment:  # Payment data
      url: jdbc:mysql://db.example.com/payments
      hikari:
        maximum-pool-size: 20
```

#### Benefits of Bulkheading

```
✅ Failure Isolation
   ├─ One service fails, others unaffected
   └─ Prevents cascading failures

✅ Resource Predictability
   ├─ Each service gets fixed resources
   └─ Can plan for SLA per service

✅ Better Visibility
   ├─ Can identify resource-hungry services
   └─ Alert when bulkhead saturated

✅ Graceful Degradation
   ├─ System works in degraded state
   └─ Users get partial functionality
```

---

### ADAPTIVE CONCURRENCY LIMITING

#### What is Adaptive Concurrency Limiting?

Instead of fixed limits (e.g., "always allow 100 requests"), **dynamically adjust limits based on current system health.**

```
Fixed Limit (Naive):
├─ Limit = 100 requests/sec (always)
├─ System CPU 20% → Allow 100 ✓
├─ System CPU 90% → Still allow 100 ✗ (overload!)
├─ System CPU 99% → Still allow 100 ✗ (crash!)
└─ Problem: Doesn't adapt to health

Adaptive Limit (Smart):
├─ Monitor: CPU, Memory, Response Time, Errors
├─ System CPU 20% → Allow 100 ✓
├─ System CPU 50% → Reduce to 80 ⚠️
├─ System CPU 80% → Reduce to 50 ⚠️
├─ System CPU 95% → Reduce to 20 
└─ Benefit: Prevents overload automatically
```

#### Implementation Approaches

**1. TCP Vegas Style (Latency-Based)**

```java
@Component
public class AdaptiveConcurrencyLimiter {
    
    private int currentLimit = 100;
    private final int minLimit = 10;
    private final int maxLimit = 1000;
    private double targetLatency = 50; // ms
    
    private int activeRequests = 0;
    private long totalLatency = 0;
    private int requestCount = 0;
    
    public synchronized boolean allowRequest() {
        if (activeRequests < currentLimit) {
            activeRequests++;
            return true;
        }
        return false;
    }
    
    public synchronized void recordRequest(long latencyMs) {
        activeRequests--;
        totalLatency += latencyMs;
        requestCount++;
        
        // Every 100 requests, adjust limit
        if (requestCount % 100 == 0) {
            double avgLatency = totalLatency / (double) requestCount;
            
            if (avgLatency < targetLatency) {
                // System healthy, increase limit by 10%
                currentLimit = Math.min((int)(currentLimit * 1.1), maxLimit);
            } else if (avgLatency > targetLatency * 1.5) {
                // System struggling, decrease limit by 10%
                currentLimit = Math.max((int)(currentLimit * 0.9), minLimit);
            }
            
            totalLatency = 0;
            requestCount = 0;
        }
    }
}
```

**Real example:**
```
Time: 0s   → Avg latency: 45ms < 50ms → Limit: 100 → 110
Time: 10s  → Avg latency: 48ms < 50ms → Limit: 110 → 121
Time: 20s  → Avg latency: 52ms > 50ms → Limit: 121 → 109
Time: 30s  → Avg latency: 75ms > 75ms → Limit: 109 → 98
Time: 40s  → Avg latency: 42ms < 50ms → Limit: 98 → 108
```

**2. Load-Based Adaptive Limiting (AWS ALB Style)**

```java
@Component
public class LoadBasedAdaptiveLimiter {
    
    private int concurrencyLimit = 100;
    private final int maxLimit = 500;
    
    @Scheduled(fixedRate = 5000)  // Check every 5 seconds
    public void adaptLimit() {
        double cpuUsage = getCPUUsage();        // 0-100%
        double memoryUsage = getMemoryUsage();  // 0-100%
        double errorRate = getErrorRate();      // 0-1.0
        
        // Calculate health score
        double health = (100 - cpuUsage) / 100;  // Higher is better
        health *= (100 - memoryUsage) / 100;
        health *= (1 - errorRate);
        
        // Adjust limit based on health (0-1)
        int newLimit = (int) (maxLimit * health);
        newLimit = Math.max(10, Math.min(maxLimit, newLimit));
        
        int change = newLimit - concurrencyLimit;
        if (Math.abs(change) > 5) {  // Only change if significant
            concurrencyLimit = newLimit;
            logger.info("Adaptive limit updated: {} (health: {:.2f})", 
                       newLimit, health);
        }
    }
}
```

**3. AIMD-Based (Additive Increase, Multiplicative Decrease)**

```java
@Component
public class AIMDConcurrencyLimiter {
    
    private double concurrencyLimit = 100.0;
    private final double minLimit = 10.0;
    private final double maxLimit = 1000.0;
    
    public synchronized void recordSuccess() {
        // On success: increase gently (additive)
        // +1 per successful request (additive increase)
        concurrencyLimit = Math.min(concurrencyLimit + 1, maxLimit);
    }
    
    public synchronized void recordFailure() {
        // On failure: decrease sharply (multiplicative)
        // * 0.9 (multiplicative decrease)
        // Responds quickly to bad conditions
        concurrencyLimit = Math.max(concurrencyLimit * 0.9, minLimit);
    }
}

// Results in this behavior:
// 10 good requests  → limit: 100 → 101 → 102 → ... → 110 (slow increase)
// 1 failure → limit: 110 → 99 (sharp decrease)
// Why this works: Slow exploration, fast retreat (safer)
```

#### Adaptive Limiting with Resilience4j

```java
@Component
public class AdaptiveRateLimiterConfig {
    
    @Bean
    public RateLimiter adaptiveRateLimiter() {
        // Start with 100 requests/second
        return RateLimiter.of("adaptive", 
            RateLimiterConfig.custom()
                .limitRefreshPeriod(Duration.ofSeconds(1))
                .limitForPeriod(100)
                .timeoutDuration(Duration.ofMillis(100))
                .build()
        );
    }
}

@Service
public class PaymentService {
    
    @RateLimiter(name = "adaptive", fallbackMethod = "fallback")
    public String processPayment(PaymentRequest req) {
        return paymentGateway.charge(req);
    }
    
    public String fallback(PaymentRequest req, Exception e) {
        logger.warn("Rate limited - queuing for later: {}", req.getId());
        messageQueue.send(req);  // Queue for retry
        return "Payment queued for processing";
    }
}
```

---

### COMBINED: Bulkheading + Adaptive Limiting

**Best Practice Architecture:**

```java
@Configuration
public class ResilientArchitecture {
    
    // Layer 1: Bulkhead per service
    @Bean
    public Executor paymentThreadPool() {
        return Executors.newFixedThreadPool(30);
    }
    
    // Layer 2: Rate limiter with adaptive limits
    @Bean
    public RateLimiter adaptivePaymentLimiter() {
        return RateLimiter.of("adaptivePayment", 
            RateLimiterConfig.custom()
                .limitRefreshPeriod(Duration.ofSeconds(1))
                .limitForPeriod(100)
                .timeoutDuration(Duration.ofMillis(200))
                .build()
        );
    }
    
    // Layer 3: Circuit breaker for fault tolerance
    @Bean
    public CircuitBreaker paymentCircuitBreaker() {
        return CircuitBreaker.of("paymentCB",
            CircuitBreakerConfig.custom()
                .failureRateThreshold(50.0f)
                .waitDurationInOpenState(Duration.ofSeconds(10))
                .build()
        );
    }
}

@Service
public class PaymentService {
    
    @Async("paymentThreadPool")
    @CircuitBreaker(name = "paymentCB", fallbackMethod = "paymentFallback")
    @RateLimiter(name = "adaptivePayment", fallbackMethod = "rateLimitFallback")
    public CompletableFuture<PaymentResult> processPayment(PaymentRequest req) {
        // Protected by all 3 layers
        return CompletableFuture.completedFuture(
            paymentGateway.charge(req)
        );
    }
    
    public CompletableFuture<PaymentResult> rateLimitFallback(
        PaymentRequest req, RequestNotPermitted e) {
        logger.warn("Rate limited: {}", req.getId());
        return messageQueue.enqueue(req)
            .thenApply(id -> PaymentResult.queued(id));
    }
    
    public CompletableFuture<PaymentResult> paymentFallback(
        PaymentRequest req, Exception e) {
        logger.error("Payment service failed: {}", req.getId(), e);
        return CompletableFuture.completedFuture(
            PaymentResult.fallback("Service temporarily unavailable")
        );
    }
}
```

---

### Real-World Comparison

```
Scenario: Payment service degraded, slow to respond

❌ No Bulkheading + Fixed Limit:
├─ Payment slow, threads waiting
├─ All 200 threads exhausted
├─ User API threads also blocked
├─ Entire system down ✗

✓ With Bulkheading + Fixed Limit:
├─ Payment: 30 threads blocked
├─ User: 50 threads still available
├─ Users can browse ✓
├─ Payments queued ⚠️

✓✓ With Bulkheading + Adaptive Limit:
├─ Payment: 30 threads blocked
├─ Adaptive limiter sees high latency
├─ Reduces limit 100 → 50
├─ New requests rejected immediately
├─ Queue forms (not threads blocking)
├─ Users see error immediately
├─ Better than hanging ✓✓
```

---

### When to Use What

| Pattern | Best For | Trade-off |
|---------|----------|-----------|
| **Fixed Limit** | Predictable workload | Can't adapt to spikes |
| **Adaptive Limit** | Variable workload | Need tuning |
| **Bulkheading** | Multi-tenant systems | Resource overhead |
| **Combined** | Mission-critical systems | Most complex |

**Interview Answer Summary:**
> "Bulkheading isolates resources so one service doesn't crash others. Adaptive concurrency limiting dynamically adjusts request limits based on real-time health metrics like latency and CPU usage. Together, they provide resilience: bulkheading contains failures while adaptive limiting prevents overload. I'd implement both for mission-critical systems."