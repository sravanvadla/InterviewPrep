# Question: Canary and Blue-Green Deployment

Canary deployments and blue-green deployments are both zero-downtime release strategies designed to reduce deployment risk, but they handle traffic routing and rollback mechanics differently.

## Direct Comparison

| Feature | Canary Deployment | Blue-Green Deployment |
| --- | --- | --- |
| Traffic Routing | Incremental split (e.g., 5% to new, 95% to old) shifted gradually based on performance. | All-at-once switch (100% of traffic flips instantly from old to new environment). |
| Blast Radius | Very Small: Only the small percentage of users routed to the canary are affected by bugs. | Large: An issue immediately impacts 100% of the user base upon switching. |
| Rollback Speed | Instant & Granular: Can be dialed down to 0% traffic immediately or automated step-by-step. | Instant: Flipped back to the old environment via a load balancer or DNS change. |
| Infrastructure Cost | Low to Moderate: Requires only enough extra compute to run a small slice of the new version. | High: Requires two identical, fully-scaled production environments running simultaneously. |
| Database Sync | Complex: Two versions must safely read/write to the database concurrently over a long period. | Short Duration: Easier to manage since the overlap period between versions is minimal. |

## Flow Chart

### Canary Deployment (Coexistence)

```text
Live Traffic ───► [ Load Balancer / Routing Rules ]
                        │               │
                        ▼ (95%)         ▼ (5%)
                 [ Old Version ]  [ New Version ]
                 (Both handle live production traffic together)
```

### Blue-Green Deployment (Isolation)

```text
Live Traffic ───► [ Router / Environment Switch ]
                        │
                        ▼ (100%)         (0% Traffic)
                 [ Green (Old) ]  [ Blue (New) ]
                 (Active Env)     (Staging/Idle Env - Testing only)
```

# Question 2: What are the advantages of sealed classes compared to abstract classes and interfaces?

The key advantage is **controlled inheritance**.

## a. What is a sealed class?

A sealed class allows you to explicitly specify which classes are allowed to extend it.

```java
public sealed abstract class Payment
        permits CreditCardPayment, UPIPayment, CashPayment {
}
```

Now only these classes can extend Payment:

```java
public final class CreditCardPayment extends Payment {
}

public final class UPIPayment extends Payment {
}

public final class CashPayment extends Payment {
}
```

Someone cannot create:

```java
public class CryptoPayment extends Payment {  // ❌ Compilation error
}
```

unless CryptoPayment is included in the permitted hierarchy.

## b. Abstract class vs sealed class

With a normal abstract class:

```java
public abstract class Payment {
}
```

any class can extend it:

```text
Payment
   ↑
   ├── CreditCardPayment
   ├── UPIPayment
   ├── CashPayment
   ├── CryptoPayment
   ├── BitcoinPayment
   └── AnythingElse
```

You don't control the complete hierarchy.

With a sealed class:

```java
public sealed abstract class Payment
        permits CreditCardPayment, UPIPayment, CashPayment {
}
```

you explicitly control it:

```text
              Payment
             /   |   \
            /    |    \
      CreditCard UPI   Cash
```

No unexpected implementations.

## c. Why is this useful?

Imagine your business says:

"Our payment system supports only Credit Card, UPI and Cash."

You want the compiler to enforce that rule.

A sealed class gives you that guarantee:

```java
public sealed interface Payment
        permits CreditCardPayment, UPIPayment, CashPayment {
}
```

Now if another developer accidentally creates:

```java
class BitcoinPayment implements Payment {
}
```

the compiler rejects it.

That's the major advantage.

## d. Sealed classes + pattern matching

This becomes particularly powerful with modern Java pattern matching.

For example:

```java
public sealed interface Payment
        permits CreditCardPayment, UPIPayment, CashPayment {
}
```

Then:

```java
public String process(Payment payment) {

    return switch (payment) {

        case CreditCardPayment c -> "Process credit card";

        case UPIPayment u -> "Process UPI";

        case CashPayment c -> "Process cash";
    };
}
```

Notice something interesting:

No default is required.

Because Java knows that Payment can only have those permitted implementations.

If you add:

```java
public final class WalletPayment implements Payment {
}
```

the compiler can identify that your switch is no longer exhaustive.

This gives you a very strong compile-time safety advantage.

# Question 3: Explain how the record keyword reduces boilerplate code in Java.

The `record` keyword reduces boilerplate code by automatically generating common methods for simple data carrier classes.

## a. What is a record?

A record is a special type of class meant for immutable data objects.

```java
public record Employee(String name, int id) {
}
```

This single line automatically generates:

- private final fields
- a constructor
- getter methods like `name()` and `id()`
- `equals()`
- `hashCode()`
- `toString()`

## b. Why is this helpful?

Without a record, a normal Java class would need a lot of repetitive code:

```java
public final class Employee {
    private final String name;
    private final int id;

    public Employee(String name, int id) {
        this.name = name;
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public int getId() {
        return id;
    }

    @Override
    public boolean equals(Object obj) {
        // boilerplate
    }

    @Override
    public int hashCode() {
        // boilerplate
    }

    @Override
    public String toString() {
        // boilerplate
    }
}
```

The record version removes all of that repetitive code while keeping the class clear and readable.

## c. Record behavior

Records are immutable by default.

```java
Employee e = new Employee("Alice", 101);
// e.name() is readable
// but e cannot be modified directly
```

This makes records very useful for DTOs, API payloads, configuration objects, and value-based models.

## d. Difference from a normal class

A record is not just a shortcut for writing getters. It is designed for data-oriented models.

It automatically provides value-based equality, which is usually what you want for simple objects.

```java
Employee e1 = new Employee("Alice", 101);
Employee e2 = new Employee("Alice", 101);

System.out.println(e1.equals(e2)); // true
```

## e. Summary

`record` reduces boilerplate by generating the standard methods that data classes usually need. This makes code shorter, more readable, and less error-prone while still providing strong value semantics.

## 5. Records are useful for DTOs

This is where you'll commonly see them in Spring Boot applications.

For example, a REST API request:

```java
public record CreateOrderRequest(
        Long customerId,
        List<Long> productIds
) {
}
```

Controller:

```java
@PostMapping("/orders")
public OrderResponse createOrder(
        @RequestBody CreateOrderRequest request) {

    return orderService.createOrder(request);
}
```

Response:

```java
public record OrderResponse(
        Long orderId,
        String status,
        BigDecimal total
) {
}
```

This is much cleaner than creating separate classes containing constructors, getters, equals(), hashCode(), and toString().

## 6. Records are not completely immutable

This is a very important senior interview point.

People often say:

"Records are immutable."

More accurately:

The record components themselves are final, but referenced objects may still be mutable.

For example:

```java
public record Customer(
        Long id,
        List<String> addresses
) {
}
```

The reference:

`addresses`

cannot be reassigned after construction.

But the list itself might still be modified:

```java
customer.addresses().add("Hyderabad");
```

So record gives you shallow immutability, not deep immutability.

# Question 4: What is the difference between Optional.orElse() and Optional.orElseGet()?

The key difference is when the default value is created or evaluated.

- `orElse()` → default value is evaluated immediately
- `orElseGet()` → default value is evaluated only when the `Optional` is empty

This is a very common Java interview question.

## a. `orElse()`

```java
Optional<String> name = Optional.of("John");

String result = name.orElse(getDefaultName());
```

Even though `"John"` is already present, Java evaluates:

```java
getDefaultName()
```

first. Conceptually:

```text
name exists
   ↓
evaluate getDefaultName()
   ↓
return "John"
```

Example:

```java
public String getDefaultName() {
    System.out.println("Creating default name");
    return "Default";
}

Optional<String> name = Optional.of("John");
String result = name.orElse(getDefaultName());
```

Output:

```text
Creating default name
```

Even though the result is:

```text
John
```

## b. `orElseGet()`

```java
Optional<String> name = Optional.of("John");

String result = name.orElseGet(() -> getDefaultName());
```

Here `getDefaultName()` is executed only if the `Optional` is empty.

```text
name exists
   ↓
return "John"
   ↓
getDefaultName() NOT executed
```

If the `Optional` is empty:

```java
Optional<String> name = Optional.empty();
String result = name.orElseGet(() -> getDefaultName());
```

Then:

```text
Optional empty
      ↓
execute getDefaultName()
      ↓
return "Default"
```

## c. The important real-world difference

Suppose you're fetching a user:

```java
Optional<User> user = userRepository.findById(id);
```

You have:

```java
User defaultUser = createDefaultUser();
```

Then:

```java
User result = user.orElse(createDefaultUser());
```

`createDefaultUser()` executes regardless of whether the user exists.

That is potentially wasteful if creating the default object is expensive.

Instead:

```java
User result = user.orElseGet(() -> createDefaultUser());
```

Now the default user is created only if necessary.

## d. Database example

This is an even better interview example.

Imagine:

```java
Optional<User> user = userRepository.findById(id);
```

And fallback requires another database operation:

```java
User result = user.orElse(
    userRepository.findDefaultUser()
);
```

Even if `findById(id)` found the user, Java still evaluates:

```java
userRepository.findDefaultUser()
```

So you potentially make an unnecessary DB call.

Instead:

```java
User result = user.orElseGet(
    () -> userRepository.findDefaultUser()
);
```

Now:

```text
User found
   ↓
return existing user
   ↓
NO default DB query
```

# Question 5: What is N+1 query and how to solve this?

The N+1 query problem occurs when an application executes 1 query to fetch a list of parent entities, followed by N additional queries to fetch related data for each parent.

## a. Real-time example

```text
Orders table
  | 1 query
  v
Fetch all orders
  |
  +--> Query customer for order 101
  +--> Query customer for order 102
  +--> Query customer for order 103
```

So total becomes:

- 1 query for orders
- + N queries for customers

Example total: `1 + 3 = 4` queries

This is common in Spring Boot + JPA when lazy associations are accessed in a loop.

## b. Why it happens

```java
List<Order> orders = orderRepository.findAll();

for (Order order : orders) {
   System.out.println(order.getCustomer().getName());
}
```

The first query fetches orders. Then each `order.getCustomer()` access triggers another query.

## c. How to solve it

### 1. Join fetch

```java
@Query("""
   SELECT o
   FROM Order o
   JOIN FETCH o.customer
   """)
List<Order> findAllWithCustomers();
```

This fetches parent + associated data in one query.

### 2. @EntityGraph

```java
@EntityGraph(attributePaths = {"customer"})
@Query("SELECT o FROM Order o")
List<Order> findAllWithCustomers();
```

Useful when you want query-specific fetching without writing a custom fetch join.

### 3. @BatchSize

```java
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "customer_id")
@BatchSize(size = 50)
private Customer customer;
```

Hibernate fetches related records in batches instead of one-by-one.

### 4. DTO projection

```java
public record OrderResponse(Long orderId, double amount, String customerName) {}
```

Use projection when the API only needs a few columns and not the full entity graph.

## d. Senior interview takeaway

N+1 = 1 parent query + N extra queries.

Best solutions:

- `JOIN FETCH` for required associated data
- `@EntityGraph` for query-specific fetch plan
- `@BatchSize` for lazy loading optimization
- DTO projection for read-heavy API screens

Do not make everything `EAGER` globally. That often creates bigger performance issues.

# Question 6: How do you secure actuator endpoints in production?

Actuator exposes sensitive operational information such as health, metrics, beans, environment values and heap data. In production, you should not expose all of it publicly.

## a. Important principle

```text
Public internet
   |
   v
API / Load Balancer
   |
   v
Spring Boot app
   |
   +--> public app endpoints
   +--> restricted management endpoints
```

Use defense in depth:

- expose only required endpoints
- require authentication/authorization
- restrict network access
- keep sensitive endpoints disabled or private

## b. Expose only required endpoints

```yaml
management:
  endpoints:
   web:
     exposure:
       include: "health,info"
  endpoint:
   health:
     show-details: never
```

This makes `/actuator/health` available, while keeping most actuator endpoints closed.

## c. Use Spring Security

```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {

   @Bean
   @Order(1)
   SecurityFilterChain actuatorSecurity(HttpSecurity http) throws Exception {
       http
           .securityMatcher(EndpointRequest.toAnyEndpoint())
           .authorizeHttpRequests(auth -> auth
               .requestMatchers(EndpointRequest.to("health")).permitAll()
               .anyRequest().hasRole("ACTUATOR_ADMIN")
           )
           .httpBasic(Customizer.withDefaults());

       return http.build();
   }
}
```

## d. Production recommendations

- `/actuator/health` → public minimal health probe only
- `/actuator/info` → safe if non-sensitive
- `/actuator/metrics` or `/actuator/prometheus` → restrict to monitoring systems
- `/actuator/env` → keep unexposed unless absolutely required
- `/actuator/heapdump` → never public
- `/actuator/shutdown` → disabled unless necessary

## e. Network restriction

Use private management ports, VPC/private subnets, security groups, or Kubernetes NetworkPolicies. Do not expose management endpoints to the public internet.

## f. Senior interview answer

“In production, I secure Actuator using defense in depth: expose only required endpoints, require role-based auth for sensitive endpoints, keep dangerous endpoints disabled, and restrict management traffic to private/internal networks.”

# Question 7: API-level encryption in Spring Boot beyond SSL/TLS

TLS protects data while it moves between systems. API-level encryption protects sensitive data even after TLS has ended.

## a. Why it matters

```text
Client
  |
  | HTTPS + TLS
  v
API Gateway / Load Balancer
  |
  | TLS may terminate here
  v
Spring Boot service
  |
  +--> decrypt only in trusted component
  v
Database / downstream systems
```

A gateway can read plaintext after TLS termination unless the sensitive field itself is encrypted before transmission.

## b. Use cases

- store bank account numbers, PAN, tax IDs, or SSNs in encrypted form
- prevent plaintext leakage in logs, DB, or backups
- enforce data protection even when the transport boundary changes

## c. Best practice

Use field-level encryption for sensitive attributes, not necessarily the whole payload.

```json
{
  "accountNumber": "ENC:v1:Base64Ciphertext..."
}
```

Use AES-256-GCM because it gives:

- confidentiality
- integrity
- tamper detection

## d. Key management

Never hardcode keys in `application.yml` or source code.

Use:

- AWS KMS
- Azure Key Vault
- HashiCorp Vault
- HSM

A common design is envelope encryption:

```text
KMS protects master key
   |
   v
App uses data key
   |
   v
Encrypt sensitive field with AES-GCM
   |
   v
Store ciphertext + encrypted data key
```

## e. Senior interview answer

“TLS protects transport. API-level encryption protects the sensitive data itself. For financial systems, I would encrypt sensitive fields with AES-GCM, store keys in KMS/HSM, avoid logging plaintext, and use end-to-end encryption only when the gateway or intermediary must not see the secret values.”

# Question 8: What does it mean when an API Gateway terminates TLS?

It means the Gateway decrypts the incoming HTTPS request and can read the plaintext HTTP request before forwarding it.

## a. Flow

```text
Client
  |
  | HTTPS (encrypted)
  v
API Gateway
  |
  | TLS terminates here
  | gateway reads plaintext request
  v
Backend Service
```

This is common in load balancers and ingress layers.

## b. Important distinction

The request may then be:

- forwarded over plain HTTP internally, or
- re-encrypted before being sent to the backend

Either way, the gateway can see the plaintext during processing.

## c. Why it matters

If the API Gateway is allowed to read:

- accountNumber
- PAN
- taxId
- any secret field

then TLS alone is not enough for those values.

## d. Solution

Client encrypts the sensitive field before sending it:

```text
Client encrypts accountNumber
   |
   v
API Gateway sees ciphertext only
   |
   v
Backend decrypts only when needed
```

## e. Interview takeaway

TLS protects the hop between client and gateway. If the gateway terminates TLS, the gateway sees plaintext unless the application encrypts confidential fields before sending them.

# Question 9: How do you handle pessimistic vs optimistic locking in a multi-user financial app where data consistency is critical?

## a. Core rule

- Optimistic locking: check version before update
- Pessimistic locking: lock row during transaction

## b. Optimistic locking

Use `@Version` when conflicts are rare.

```java
@Entity
public class BankAccount {
   @Id
   private Long id;

   private BigDecimal balance;

   @Version
   private Long version;
}
```

If two transactions read the same version and both try to update, one fails with a version conflict.

```text
Transaction A -> version 1
Transaction B -> version 1
A commits -> version becomes 2
B tries update with version 1 -> fails
```

Good for low-conflict updates, but not ideal for high-risk money movements without retry logic.

## c. Pessimistic locking

Use it when simultaneous account debit operations must be serialized.

```java
public interface BankAccountRepository extends JpaRepository<BankAccount, Long> {

   @Lock(LockModeType.PESSIMISTIC_WRITE)
   @Query("select a from BankAccount a where a.id = :id")
   Optional<BankAccount> findByIdForUpdate(Long id);
}
```

```java
@Transactional
public void withdraw(Long accountId, BigDecimal amount) {
   BankAccount account = repository.findByIdForUpdate(accountId)
       .orElseThrow();

   if (account.getBalance().compareTo(amount) < 0) {
       throw new IllegalStateException("Insufficient balance");
   }

   account.setBalance(account.getBalance().subtract(amount));
}
```

This ensures only one transaction updates the row at a time.

## d. Which one to choose?

- Use pessimistic locking for high-contention balance updates, withdrawals, and reservations.
- Use optimistic locking for lower-risk, low-conflict updates.
- In financial systems, always validate business rules and apply idempotency for retries.

## e. Senior interview answer

“In a financial app, I use pessimistic locking for high-risk balance updates that can cause double-spend or inconsistent balances, and optimistic locking for low-conflict updates where version conflicts can be retried safely.”

## f. How does Hibernate handle versioning and stale updates?

Hibernate manages the version for an entity annotated with `@Version`. When it loads the entity, it keeps the current version in the persistence context (for example, `version = 0`). When the entity is changed and flushed, Hibernate issues an update that includes the old version in the `WHERE` clause and the next version in the update:

```sql
UPDATE orders
SET status = ?, version = 1
WHERE id = ? AND version = 0
```

Hibernate determines the next version and checks the affected-row count returned by JDBC:

- **One row updated:** the update succeeds and Hibernate advances the entity's in-memory version.
- **Zero rows updated:** the row was changed or deleted since it was loaded, so the version check fails.

Hibernate reports the stale update as `org.hibernate.StaleObjectStateException` (a subtype of `StaleStateException`). Through JPA, this is exposed as `jakarta.persistence.OptimisticLockException`; Spring's exception translation commonly exposes it as `org.springframework.orm.ObjectOptimisticLockingFailureException`.

The exception causes the transaction to roll back. Do not reuse the persistence context after this failure; start a new transaction, reload the entity, and retry only if the operation is safe to retry.

The database handles concurrent writes with its normal row locking. The first update with the matching version succeeds; after that, the other transaction's `WHERE version = 0` matches no row. Hibernate's role is to include the version check and detect the zero-row result.

**Interview-ready answer:** “Hibernate remembers the version it read. On update, it writes the new version and includes the old version in the `WHERE` clause. If another transaction has already changed the row, no row matches, so Hibernate raises a stale-state exception, which is translated to JPA's `OptimisticLockException` and typically Spring's `ObjectOptimisticLockingFailureException`. The transaction rolls back, and the application can reload and retry with fresh data or return a conflict response such as HTTP 409.”

# Question 10: What is a Token Replay Attack and how do you prevent it in a JWT-based authentication system?

A token replay attack happens when an attacker steals a valid JWT and reuses it to access the system before it expires.

## a. Example flow

```text
User logs in
   |
   v
Receives JWT
   |
   v
Attacker steals JWT
   |
   v
Attacker reuses same token
   |
   v
Server accepts it unless replay protection exists
```

Important: JWT verifies integrity and authenticity, but it does not guarantee the token is used only once.

## b. Prevention strategies

### 1. Short-lived access tokens

```java
.expiration(new Date(System.currentTimeMillis() + 15 * 60 * 1000))
```

Short expiry reduces the attack window.

### 2. HTTPS everywhere

Protect tokens in transit with HTTPS and TLS.

### 3. Secure token storage

Keep tokens in secure storage such as HttpOnly cookies or encrypted mobile storage.

### 4. Refresh token rotation and revocation

Stealing one refresh token should not keep working forever.

### 5. jti / replay cache

Use a unique token ID (`jti`) and store recently used IDs in Redis.

This helps prevent reuse for sensitive operations or single-use tokens.

### 6. DPoP or mTLS

Bind the token to the client key or certificate so that a stolen token alone is not enough.

## c. Senior interview answer

“A JWT replay attack occurs when a valid but stolen token is reused before expiry. I prevent it using short-lived access tokens, HTTPS, secure token storage, refresh token rotation, replay tracking with jti, and stronger binding mechanisms like DPoP or mTLS for sensitive applications.”

# Question 11: What is the difference between API Gateway TLS termination and end-to-end encryption?

## a. TLS termination at Gateway

```text
Client --HTTPS--> Gateway --HTTP/HTTPS--> Backend
```

The gateway decrypts the request and can read plaintext before forwarding.

## b. End-to-end encryption

```text
Client --encrypted payload--> Gateway --encrypted payload--> Backend
```

The gateway does not see the sensitive part of the payload.

## c. Interview takeaway

- TLS termination protects transport between client and gateway
- end-to-end encryption protects data even from the gateway or intermediate layer
- for financial or regulated data, you often need both secure transport and application-level encryption



If user isn't found:

```text
User not found
   ↓
execute findDefaultUser()
   ↓
return default user
```

## e. When should you use each?

Use `orElse()` for cheap and simple values:

```java
String name = optionalName.orElse("Unknown");
int count = optionalCount.orElse(0);
```

There is essentially no meaningful cost to creating the default.

Use `orElseGet()` for expensive or dynamic operations:

```java
User user = optionalUser.orElseGet(
    () -> createDefaultUser()
);
```

or:

```java
User user = optionalUser.orElseGet(
    () -> userRepository.findDefaultUser()
);
```

## f. Easy comparison

### `orElse()`

- default expression evaluated
- whether `Optional` is empty or not

### `orElseGet()`

- checks `Optional` first
- executes supplier only when empty

## g. Interview answer

"`orElse()` eagerly evaluates its fallback value, even when the `Optional` contains a value. `orElseGet()` uses lazy evaluation through a `Supplier`, so the fallback is executed only when the `Optional` is empty. Therefore, I use `orElse()` for simple inexpensive defaults and `orElseGet()` when the fallback involves object creation, database calls, API calls, or other expensive operations."

## h. One-line memory trick

`orElse = create first, check later`

`orElseGet = check first, create only if needed`

# Question 5: How does garbage collection differ between G1 GC and ZGC?

For a senior Java interview, the main difference is the latency goal:

- G1 GC → balances throughput and pause time
- ZGC → prioritizes extremely low pause times, even with very large heaps

Both are generational collectors in modern Java, so don't think of ZGC as simply "non-generational" anymore.

## a. G1 GC

G1 (Garbage-First) divides the heap into many relatively small regions instead of using one contiguous young/old area.

```text
Heap
┌────┬────┬────┬────┬────┬────┬────┬────┐
│ R1 │ R2 │ R3 │ R4 │ R5 │ R6 │ R7 │ R8 │
└────┴────┴────┴────┴────┴────┴────┴────┘
   Young       Old       Mixed
```

G1 tracks which regions contain the most reclaimable garbage and prioritizes those regions.

That is where the name Garbage-First comes from.

### Typical flow

```text
Application
    ↓
Objects allocated
    ↓
Young GC
    ↓
Surviving objects promoted
    ↓
Old regions accumulate
    ↓
Concurrent marking
    ↓
Mixed GC
    ↓
Old regions with most garbage reclaimed
```

G1 still has stop-the-world pauses for certain phases.

The JVM tries to meet your pause-time target:

```bash
-XX:MaxGCPauseMillis=200
```

This is a goal, not a guarantee.

## b. ZGC

ZGC is designed primarily for very low pause times.

The important technique is that much of the GC work happens concurrently with application threads.

```text
Application Thread
──────────────────────────────────────
  Running → Running → Running → Running

ZGC
    Concurrent marking
         ↓
    Concurrent relocation
         ↓
    Concurrent processing
```

Instead of stopping the application for a long time to move objects around, ZGC performs much of that work concurrently.

This allows ZGC to maintain very small pause times even as the heap becomes very large.

## c. The biggest difference: object relocation

This is a good senior-level interview topic.

### G1

During evacuation, G1 may stop application threads while objects are copied between regions.

Before:

```text
Region A
┌───────────────┐
│ Object A      │
│ garbage       │
│ Object B      │
└───────────────┘

        ↓ GC

Region B
┌───────────────┐
│ Object A      │
│ Object B      │
└───────────────┘
```

Some of this work happens during STW pauses.

### ZGC

ZGC performs relocation concurrently and uses mechanisms such as colored pointers and load barriers to allow application threads to continue while objects are being relocated.

```text
Application
     ↓
Access object
     ↓
Load barrier
     ↓
Is reference stale?
     ↓
Fix/resolve reference if required
     ↓
Continue
```

This is one of the reasons ZGC can achieve extremely low pauses.

## d. Stop-the-world comparison

A simplified view:

```text
G1:

Application ─────────┐      ┌──────────────
                     │ PAUSE│
                     └──────┘
```

```text
ZGC:

Application ───────────────────────────────
                  ↑
             very small
             pauses
```

This does not mean:

"ZGC has zero pauses."

That is incorrect.

ZGC still has pauses, but they are designed to be very short, and most expensive GC work is concurrent.

## e. Heap size

Historically, ZGC's major selling point was extremely low pause times on very large heaps.

For example:

```text
Application A
Heap = 4 GB
```

G1 is often an excellent choice.

But imagine:

```text
Large enterprise application
Heap = 128 GB / 256 GB / more
Very strict latency requirements
```

ZGC becomes particularly attractive.

The exact supported heap limits depend on the Java version, so don't quote old limits in an interview without qualifying the Java version.

# Question 6: Explain the usage of pattern matching for instanceof in Java 16+.

Pattern matching for `instanceof` removes the need to explicitly cast an object after checking its type.

It became a final feature in Java 16.

## a. Traditional approach — before Java 16

Suppose we have:

```java
Object obj = "Hello Java";

if (obj instanceof String) {
    String str = (String) obj;
    System.out.println(str.length());
}
```

Here we do two things:

Check the type:

```java
obj instanceof String
```

Explicitly cast:

```java
String str = (String) obj;
```

## b. Java 16+ — Pattern Matching

Now we can combine both:

```java
Object obj = "Hello Java";

if (obj instanceof String str) {
    System.out.println(str.length());
}
```

Here:

```java
obj instanceof String str
```

means:

"Check whether `obj` is a `String`, and if it is, create a variable `str` referring to that `String`."

So the explicit cast is removed.

### Simple flow

```text
Object obj
   |
   v
instanceof String str
   |
   +---- false ---> skip
   |
   +---- true ----> str available as String
                         |
                         v
                    str.length()
```

## c. Why is this useful?

Consider a real-world example:

```java
public void process(Object value) {

    if (value instanceof String str) {
        System.out.println("String length: " + str.length());

    } else if (value instanceof Integer number) {
        System.out.println("Integer value: " + number);
    }
}
```

Before Java 16:

```java
public void process(Object value) {

    if (value instanceof String) {
        String str = (String) value;
        System.out.println(str.length());

    } else if (value instanceof Integer) {
        Integer number = (Integer) value;
        System.out.println(number);
    }
}
```

The Java 16 version is less verbose and safer, because the compiler handles the cast.

## d. Important: Scope of the Pattern Variable

This is a very important interview point.

```java
if (obj instanceof String str) {
    System.out.println(str.length());
}

System.out.println(str); // ❌ Compilation error
```

Why?

Because outside the `if`, `obj` might not have been a `String`.

## e. Pattern matching with `&&`

This becomes particularly useful with conditions.

```java
if (obj instanceof String str && str.length() > 5) {
    System.out.println(str);
}
```

### Flow

```text
obj
 |
 v
Is obj a String?
 |
 +-- No --> condition false
 |
 +-- Yes
      |
      v
   str created
      |
      v
   str.length() > 5
```

Because Java knows that `str` exists only when the first condition succeeds, it is safe to use it in the second condition.

## f. What about `||`?

This is where interviewers often test understanding.

This is not valid:

```java
if (obj instanceof String str || str.length() > 5) {
    // ❌ Compilation error
}
```

Why?

Because if:

```java
obj instanceof String str
```

is false, Java could still evaluate:

```java
str.length()
```

But `str` would not exist.

With `&&`:

```java
obj instanceof String str && str.length() > 5
```

Java knows the second condition executes only if the first condition is true.

## g. Real-time example

Imagine an order-processing system:

```java
public void processPayment(Object payment) {

    if (payment instanceof CreditCardPayment card) {
        card.processCreditCardPayment();

    } else if (payment instanceof UPIPayment upi) {
        upi.processUPIPayment();

    } else {
        throw new IllegalArgumentException("Unsupported payment type");
    }
}
```

Without pattern matching:

```java
if (payment instanceof CreditCardPayment) {
    CreditCardPayment card =
            (CreditCardPayment) payment;

    card.processCreditCardPayment();
}
```

Pattern matching makes polymorphic processing cleaner.

## h. Pattern matching + sealed classes

This becomes even more powerful when combined with sealed classes.

For example:

```java
public sealed interface Payment
        permits CreditCardPayment, UPIPayment, CashPayment {
}
```

Then:

```java
public void process(Payment payment) {

    if (payment instanceof CreditCardPayment card) {
        card.process();

    } else if (payment instanceof UPIPayment upi) {
        upi.process();

    } else if (payment instanceof CashPayment cash) {
        cash.process();
    }
}
```

The type check and variable declaration happen together.

This is one reason pattern matching is useful for closed domain models.

## i. Interview perspective

### Interview Question

"What problem does pattern matching for `instanceof` solve?"

### A good senior-level answer

Before Java 16, when using `instanceof`, we had to first check the object's type and then explicitly cast it. Pattern matching combines the type check and casting into a single expression. The pattern variable is automatically created and is available only in the scope where the compiler knows the type is valid. This reduces boilerplate and makes type-safe code easier to read.

## j. Quick example: before and after pattern matching

The easiest way to understand why pattern matching is powerful is to compare a real business example before and after Java's pattern matching.

Let's use a Payment example because it shows several benefits clearly.

### Real-time example: Payment processing

Imagine our application supports:

- Credit Card
- UPI
- PayPal

We receive all payments as:

```java
Payment payment
```

but the actual object can be different.

### Without pattern matching

Suppose we have:

```java
interface Payment {
}

class CreditCardPayment implements Payment {
    private String cardNumber;

    public void processCreditCard() {
        System.out.println("Processing credit card");
    }

    public String getCardNumber() {
        return cardNumber;
    }
}

class UPIPayment implements Payment {
    private String upiId;

    public void processUPI() {
        System.out.println("Processing UPI");
    }

    public String getUpiId() {
        return upiId;
    }
}
```

Now we receive:

```java
Payment payment = getPayment();
```

Before pattern matching, we would write:

```java
if (payment instanceof CreditCardPayment) {

    CreditCardPayment card =
            (CreditCardPayment) payment;

    System.out.println(card.getCardNumber());
    card.processCreditCard();

} else if (payment instanceof UPIPayment) {

    UPIPayment upi =
            (UPIPayment) payment;

    System.out.println(upi.getUpiId());
    upi.processUPI();
}
```

Notice the repeated work:

```text
Check type
   ↓
Explicit cast
   ↓
Create variable
   ↓
Use variable
```

### Java 16+ Pattern Matching

Now we write:

```java
if (payment instanceof CreditCardPayment card) {

    System.out.println(card.getCardNumber());
    card.processCreditCard();

} else if (payment instanceof UPIPayment upi) {

    System.out.println(upi.getUpiId());
    upi.processUPI();
}
```

This:

```java
payment instanceof CreditCardPayment card
```

does two things at once:

```text
Is payment a CreditCardPayment?
              +
Create variable "card"
              ↓
Use card as CreditCardPayment
```

So we removed:

```java
CreditCardPayment card =
        (CreditCardPayment) payment;
```

That's the first benefit.

### Now let's make it more powerful

Suppose we want to process payments based on both type and some condition.

For example:

"Process a credit card payment only if the card is active."

With traditional Java:

```java
if (payment instanceof CreditCardPayment) {

    CreditCardPayment card =
            (CreditCardPayment) payment;

    if (card.isActive()) {
        card.processCreditCard();
    }
}
```

With pattern matching:

```java
if (payment instanceof CreditCardPayment card
        && card.isActive()) {

    card.processCreditCard();
}
```

This is much cleaner.

The important part is:

```java
payment instanceof CreditCardPayment card
        && card.isActive()
```

Java knows that `card` can only be used in the second condition if the first condition succeeds.

### Now combine it with Switch

This is where modern Java becomes really interesting.

Suppose:

```java
Payment payment = getPayment();
```

We want to determine the payment type.

With older Java, we might write:

```java
String paymentType;

if (payment instanceof CreditCardPayment) {
    paymentType = "CREDIT_CARD";

} else if (payment instanceof UPIPayment) {
    paymentType = "UPI";

} else if (payment instanceof PayPalPayment) {
    paymentType = "PAYPAL";

} else {
    paymentType = "UNKNOWN";
}
```

With modern Java pattern matching:

```java
String paymentType = switch (payment) {

    case CreditCardPayment card -> "CREDIT_CARD";

    case UPIPayment upi -> "UPI";

    case PayPalPayment paypal -> "PAYPAL";

    default -> "UNKNOWN";
};
```

Now look at what happened:

```text
             Payment
                |
       ┌────────┼─────────┐
       ↓        ↓         ↓
   CreditCard   UPI     PayPal
       |         |         |
      card      upi      paypal
       |         |         |
   CREDIT_CARD   UPI     PAYPAL
```

The variable is automatically created with the correct type.

# Question 7: What are the differences between HashMap and ConcurrentHashMap?

For a senior Java interview, the key difference is: **`HashMap` is not thread-safe, while `ConcurrentHashMap` is designed for concurrent access by multiple threads.**

## Comparison Table

| Feature | HashMap | ConcurrentHashMap |
| --- | --- | --- |
| Thread-safe | ❌ No | ✅ Yes |
| Multiple threads | Unsafe for concurrent modification | Designed for concurrent access |
| Performance | Faster in single-threaded scenarios | Very good under concurrency |
| null key | ✅ One null key | ❌ Not allowed |
| null values | ✅ Multiple null values | ❌ Not allowed |
| Locking | No synchronization | Fine-grained/concurrent mechanisms |
| Iterator | Fail-fast generally | Weakly consistent |
| Atomic operations | ❌ No | ✅ APIs like `putIfAbsent`, `compute`, `merge` |
| Typical usage | Single-threaded / externally synchronized | Shared map accessed by multiple threads |

## a. `HashMap` is not thread-safe

Suppose two threads access the same map:

```java
Map<String, Integer> map = new HashMap<>();

Thread-1 → map.put("A", 100);
Thread-2 → map.put("B", 200);
```

There is no built-in synchronization.

With concurrent modifications, you can get race conditions and inconsistent behavior.

So if multiple threads are modifying the same `HashMap`, you need external synchronization or another concurrency strategy.

## b. `ConcurrentHashMap` is designed for concurrency

```java
Map<String, Integer> map = new ConcurrentHashMap<>();

Thread-1 → map.put("A", 100);
Thread-2 → map.put("B", 200);
```

Multiple threads can operate on the map concurrently while maintaining thread-safety.

It doesn't simply put one big lock around the entire map for every operation.

Modern `ConcurrentHashMap` uses a combination of CAS and fine-grained synchronization internally to allow high concurrency.

Think of it like this:

```text
HashMap

Thread 1 ──┐
Thread 2 ──┼──> Same Map
Thread 3 ──┘
             ❌ No built-in coordination


ConcurrentHashMap

Thread 1 ──┐
Thread 2 ──┼──> ConcurrentHashMap
Thread 3 ──┘
             ✅ Designed for concurrent access
```

## c. Why doesn't `ConcurrentHashMap` allow null?

This is a very common interview question.

```java
HashMap<String, String> map = new HashMap<>();

map.put(null, "ABC");       // ✅
map.put("A", null);         // ✅
```

But:

```java
ConcurrentHashMap<String, String> map =
        new ConcurrentHashMap<>();

map.put(null, "ABC");       // ❌ NullPointerException
map.put("A", null);         // ❌ NullPointerException
```

Why?

Because in concurrent operations, null could create ambiguity.

For example:

```java
String value = map.get("A");
```

If null were allowed, what does null mean?

```text
null
 |
 +--> Key doesn't exist
 |
 +--> Key exists but value is null
```

`ConcurrentHashMap` avoids this ambiguity.

This is particularly important for atomic/concurrent operations.

## d. Very important: `putIfAbsent()`

This is where `ConcurrentHashMap` becomes particularly useful.

Suppose you want to create a cache:

```java
Map<String, User> cache =
        new ConcurrentHashMap<>();
```

You might want:

"Put the user only if another thread hasn't already put it."

With a normal map:

```java
if (!map.containsKey(id)) {
    map.put(id, user);
}
```

This looks fine, but it's not atomic.

Two threads could do:

```text
Thread 1: containsKey("101") → false
Thread 2: containsKey("101") → false

Thread 1: put("101", user1)
Thread 2: put("101", user2)
```

Race condition.

With `ConcurrentHashMap`:

```java
map.putIfAbsent("101", user);
```

The operation is atomic.

## e. `computeIfAbsent()` — real-world example

This is extremely useful for caching.

```java
ConcurrentHashMap<Long, User> cache =
        new ConcurrentHashMap<>();

User user = cache.computeIfAbsent(
        userId,
        id -> userRepository.findById(id)
);
```

Conceptually:

```text
Request 1 ──┐
Request 2 ──┼──> computeIfAbsent()
Request 3 ──┘
                 |
                 v
          Is user already present?
             /          \
           Yes           No
            |             |
        return it      load user
                          |
                          v
                    put into cache
```

This is much safer than manually doing:

```java
if (!cache.containsKey(id)) {
    cache.put(id, loadUser(id));
}
```

## f. Iterator behavior

Another difference:

### `HashMap`

Its iterators are generally fail-fast.

```java
for (String key : map.keySet()) {
    map.put("newKey", "value");
}
```

You can get:

```text
ConcurrentModificationException
```

### `ConcurrentHashMap`

Its iterators are weakly consistent.

They don't throw `ConcurrentModificationException` merely because another thread modifies the map during iteration.

They may reflect some modifications that happen during iteration, but they don't provide a snapshot.

## g. Important interview trap: `ConcurrentHashMap` doesn't make everything atomic

Consider:

```java
if (!map.containsKey(key)) {
    map.put(key, value);
}
```

Even if `map` is a `ConcurrentHashMap`, this compound operation is not atomic.

Use:

```java
map.putIfAbsent(key, value);
```

instead.

This is a very good senior-level interview point:

**Thread-safe collection does not automatically make a sequence of operations atomic.**

## h. What about `Collections.synchronizedMap()`?

You may also be asked:

"Why not just use `Collections.synchronizedMap(new HashMap<>())`?"

Example:

```java
Map<String, String> map =
    Collections.synchronizedMap(new HashMap<>());
```

This provides synchronization around map operations, but generally uses a single lock, which can reduce concurrency.

`ConcurrentHashMap` is designed specifically for concurrent access and generally provides much better scalability.

Think:

```text
synchronizedMap

Thread 1 ──┐
Thread 2 ──┼──> [ ONE LOCK ] ──> Map
Thread 3 ──┘

              one-at-a-time access

versus:

ConcurrentHashMap

Thread 1 ────────────────┐
Thread 2 ────────────────┼──> Map
Thread 3 ────────────────┘

       greater concurrency
```

The exact internal implementation is more sophisticated than simply "one lock per bucket"; in modern Java it uses CAS plus synchronized locking on individual bins when needed.

## i. Real-time example — Microservice cache

Imagine an Order Service maintaining a shared cache:

```java
ConcurrentHashMap<Long, Order> orderCache =
        new ConcurrentHashMap<>();
```

Many HTTP requests arrive simultaneously:

```text
Request 1 ──┐
Request 2 ──┤
Request 3 ──┼──> Order Cache
Request 4 ──┤
Request 5 ──┘
```

Using `HashMap`:

```text
❌ Unsafe concurrent access
❌ Race conditions
❌ Possible inconsistent behavior
```

Using `ConcurrentHashMap`:

```text
✅ Concurrent reads
✅ Safe concurrent updates
✅ Atomic operations available
✅ Good scalability
```

## j. Interview answer

If the interviewer asks:

"When would you use `HashMap` vs `ConcurrentHashMap`?"

You can answer:

"I would use `HashMap` when the map is local to a thread or otherwise externally synchronized and there is no concurrent access. If the same map is shared by multiple threads and they can read or modify it concurrently, I would use `ConcurrentHashMap`. It provides thread-safe concurrent access with better scalability than synchronizing the entire map, and it also provides atomic operations such as `putIfAbsent()` and `computeIfAbsent()`. One important difference is that `ConcurrentHashMap` doesn't allow null keys or values."

## k. Memory shortcut

```text
HashMap
   ↓
Fast + not thread-safe
   ↓
Single-threaded / externally controlled access


ConcurrentHashMap
   ↓
Thread-safe + concurrent
   ↓
Shared map + multiple threads
   ↓
putIfAbsent()
computeIfAbsent()
merge()
```

One senior-level point to remember: `ConcurrentHashMap` solves concurrent access to the map, but if your business operation involves multiple independent operations, you may still need atomic APIs or explicit synchronization.

# Question 8: How does Java handle string pooling, and what are its benefits?

String pooling is a JVM optimization where Java keeps a shared pool of `String` objects so that identical string literals can reuse the same object instead of creating multiple objects.

The pool is called the **String Constant Pool**.

## a. Simple example

```java
String s1 = "Java";
String s2 = "Java";

System.out.println(s1 == s2);  // true
```

Why?

```text
String Constant Pool

       "Java"
         ↑
       ┌─┴─┐
       │   │
      s1  s2
```

Both variables point to the same `String` object.

This is possible because `String` is immutable.

## b. What happens with `new String()`?

Consider:

```java
String s1 = "Java";
String s2 = new String("Java");

System.out.println(s1 == s2);  // false
System.out.println(s1.equals(s2)); // true
```

There are two objects involved:

```text
String Pool
    |
    └── "Java"  ← s1
          ↑
          |
       new String("Java")
          ↑
          s2
```

The literal `"Java"` comes from the pool, but `new String("Java")` explicitly creates a new `String` object.

So:

```java
s1 == s2       // false
s1.equals(s2)  // true
```

### Interview rule

Use `==` to compare object references; use `.equals()` to compare `String` contents.

## c. What happens with String literals?

When the JVM encounters:

```java
String a = "Hello";
String b = "Hello";
String c = "Hello";
```

It doesn't create three separate `String` objects.

Conceptually:

```text
String Pool

       "Hello"
          ↑
      ┌───┼───┐
      │   │   │
      a   b   c
```

So:

```java
a == b // true
b == c // true
```

## d. What about concatenation?

This is an important interview scenario.

```java
String a = "Hello";
String b = "Java";

String c = "HelloJava";
```

These are all compile-time constants.

Now:

```java
String d = "Hello" + "Java";

System.out.println(c == d); // true
```

The compiler can evaluate:

```text
"Hello" + "Java"
       ↓
"HelloJava"
```

at compile time and use the pooled literal.

## e. Runtime concatenation is different

```java
String a = "Hello";
String b = "Java";

String c = a + b;
String d = "HelloJava";

System.out.println(c == d); // false
```

Because `a + b` is evaluated at runtime.

Conceptually:

```text
a + b
 ↓
runtime concatenation
 ↓
new String value "HelloJava"

Pool:
"HelloJava"
```

So don't rely on `==` for content comparison.

## f. What does `intern()` do?

You can explicitly ask Java to use the pooled `String`:

```java
String s1 = new String("Java");

String s2 = s1.intern();

String s3 = "Java";

System.out.println(s2 == s3); // true
```

`intern()` returns the canonical pooled representation of the `String`.

Conceptually:

```text
new String("Java")
       |
       | intern()
       ↓
String Pool
   "Java"
       ↑
       s2
       ↑
       s3
```

So:

```java
s2 == s3 // true
```

## g. Why does String pooling work?

The biggest reason is:

**Strings are immutable.**

Once this exists:

```java
String s = "Java";
```

Nobody can change the contents of that `String` object.

If Strings were mutable, this would be dangerous:

```text
s1 ──┐
     ├──> "Java"
s2 ──┘
```

If `s1` could modify the shared object:

```text
s1 changes "Java" → "Python"
```

then `s2` would unexpectedly see `"Python"`.

Because Strings are immutable, sharing is safe.

## h. Benefits of String Pooling

### ① Reduces memory usage

Instead of:

```text
"Java" → Object 1
"Java" → Object 2
"Java" → Object 3
"Java" → Object 4
```

Java can have:

```text
"Java"
  ↑
  ├── reference 1
  ├── reference 2
  ├── reference 3
  └── reference 4
```

So duplicate literals don't require separate `String` objects.

### ② Can improve performance

Comparing pooled references can be extremely cheap:

```java
s1 == s2
```

because both can point to the same object.

But don't use `==` for `String` content comparison. Always use:

```java
s1.equals(s2)
```

### ③ Useful for frequently repeated strings

Applications frequently have repeated values such as:

```text
"GET"
"POST"
"ACTIVE"
"SUCCESS"
"ERROR"
"ADMIN"
"USER"
```

Pooling can avoid unnecessary duplicate `String` objects for literals.

## i. Where is the String Pool stored?

This is a common senior interview question.

In modern Java, the String pool is associated with the JVM heap, not the old PermGen area.

Historically:

```text
Java 6 and earlier
String pool → PermGen
```

From Java 7 onward:

```text
String pool → Heap
```

This matters because Java 8 removed PermGen and replaced it with Metaspace.

## j. Real interview example

The interviewer might give you:

```java
String s1 = "Hello";
String s2 = "Hello";
String s3 = new String("Hello");

System.out.println(s1 == s2);
System.out.println(s1 == s3);
System.out.println(s1.equals(s3));
```

Answer:

```text
s1 == s2          → true
s1 == s3          → false
s1.equals(s3)     → true
```

Because:

```text
             String Pool
                 |
              "Hello"
              /     \
            s1       s2

Heap
 |
 +── new String("Hello") ← s3
```

## k. Senior interview answer

String pooling is a JVM mechanism where identical String literals are stored once in the String Constant Pool and reused by multiple references. Since `String` is immutable, sharing the same object is safe. This reduces memory consumption and can reduce object creation. String literals are automatically pooled, while dynamically created Strings can be added to or resolved against the pool using `intern()`.

## l. Memory shortcut

```text
String literal
      ↓
String Pool
      ↓
Reuse same object
      ↓
Less memory + fewer objects

String immutable
      ↓
Safe to share
```

One important interview trap: String pooling is not the same thing as String immutability. Immutability makes sharing safe; pooling is the JVM's reuse mechanism.

# Question 9: What are switch expressions, and how do they improve readability?

Switch expressions were finalized in Java 14. They improve readability by allowing `switch` to return a value directly, avoiding the traditional `break` and temporary-variable pattern.

## a. Traditional switch statement

Suppose we want to calculate a discount based on customer type:

```java
String discount;

switch (customerType) {
    case "PREMIUM":
        discount = "20%";
        break;

    case "REGULAR":
        discount = "10%";
        break;

    case "NEW":
        discount = "5%";
        break;

    default:
        discount = "0%";
}
```

There is a lot of boilerplate:

- Declare variable separately
- Assign inside each case
- Remember `break`
- Risk of accidental fall-through

## b. Switch expression

Java 14+ lets us write:

```java
String discount = switch (customerType) {
    case "PREMIUM" -> "20%";
    case "REGULAR" -> "10%";
    case "NEW" -> "5%";
    default -> "0%";
};
```

Much cleaner.

The important difference is:

```text
Traditional switch
       ↓
Performs actions

Switch expression
       ↓
Produces a value
```

## c. Why `->` is important

With the arrow syntax:

```java
case "PREMIUM" -> "20%";
```

there is no fall-through.

For example:

```java
int fee = switch (type) {
    case "GOLD" -> 100;
    case "SILVER" -> 50;
    default -> 20;
};
```

Only the matching case executes.

You don't need:

```java
break;
```

## d. Multiple values in one case

You can also group multiple values:

```java
String category = switch (day) {
    case "SATURDAY", "SUNDAY" -> "WEEKEND";
    default -> "WEEKDAY";
};
```

This is much cleaner than:

```java
case "SATURDAY":
case "SUNDAY":
    category = "WEEKEND";
    break;
```

## e. `yield` for multiple statements

Sometimes a case needs more than one operation.

For example:

```java
int discount = switch (customerType) {

    case "PREMIUM" -> {
        System.out.println("Premium customer");
        int discountValue = 20;
        yield discountValue;
    }

    case "REGULAR" -> {
        System.out.println("Regular customer");
        yield 10;
    }

    default -> 0;
};
```

Here:

```java
yield
```

returns a value from that switch branch.

Think:

```text
switch expression
       |
       +--> case PREMIUM --> yield 20
       |
       +--> case REGULAR --> yield 10
       |
       +--> default ------> yield 0
```

# Question 10: What is the role of `@ConfigurationProperties` in Spring Boot?

`@ConfigurationProperties` binds external configuration (from `application.properties`, `application.yml`, environment variables, command-line args, etc.) to a typed Java object. Instead of injecting values one by one with `@Value("${...}")`, you group related settings into a class and let Spring Boot populate it.

## a. Example

```yaml
app:
  mail:
    host: smtp.example.com
    port: 587
    timeout: 5s
    recipients:
      - a@example.com
      - b@example.com
```

```java
@ConfigurationProperties(prefix = "app.mail")
public record MailProperties(
        String host,
        int port,
        Duration timeout,
        List<String> recipients) {}
```

Register it with `@EnableConfigurationProperties(MailProperties.class)` on a configuration class, or `@ConfigurationPropertiesScan` on your application class. You can also annotate the class with `@Component`, but that's less preferred for immutable records. Then inject it like any bean:

```java
@Service
public class MailService {
    private final MailProperties props;
    public MailService(MailProperties props) { this.props = props; }
}
```

## b. What it gives you

- **Type-safe binding**: strings are converted to `int`, `Duration`, `DataSize`, enums, lists, maps, nested objects, and so on.
- **Relaxed binding**: `app.mail.smtp-host`, `app.mail.smtpHost`, and the env var `APP_MAIL_SMTPHOST` all map to the same field.
- **Validation**: add `@Validated` and Bean Validation annotations (`@NotBlank`, `@Min`, ...) so the app fails fast at startup if config is invalid.
- **Immutability**: records or constructor binding (Spring Boot 3 binds via constructor by default for records and single-constructor classes) let you avoid setters.
- **IDE support**: with `spring-boot-configuration-processor` on the classpath, you get autocomplete and documentation for your custom properties in `application.yml`.
- **Profile and environment overrides**: works naturally with profiles, env vars, and externalized config.

## c. `@ConfigurationProperties` vs `@Value`

| | `@ConfigurationProperties` | `@Value` |
| --- | --- | --- |
| Grouping | Whole structure at once | One property at a time |
| Relaxed binding | Yes | Limited |
| Complex types (lists, maps, nested) | Yes | Awkward |
| Validation | Yes | No |
| SpEL expressions | No | Yes |

Use `@Value` for a one-off simple value or when you need SpEL, and `@ConfigurationProperties` for anything structured or reused. It's also the mechanism Spring Boot itself uses for its own properties (`server.*`, `spring.datasource.*`, etc.).

# Question 11: Explain `@Transactional` propagation levels, rollback behavior across nested calls, and isolation levels.

**Propagation** decides whether methods share the same physical transaction or get a different transaction. **Isolation** decides what one transaction is allowed to see from other concurrent transactions. They solve different problems but are often tested together.

## a. What is propagation?

Propagation answers: *"When method B is called from transactional method A, should B join A's transaction, create a new transaction, or execute without a transaction?"*

| Propagation | Existing transaction? | What happens? |
| --- | --- | --- |
| `REQUIRED` | Yes | Join existing |
| `REQUIRED` | No | Create new |
| `REQUIRES_NEW` | Yes | Suspend existing, create new |
| `REQUIRES_NEW` | No | Create new |
| `NESTED` | Yes | Create savepoint inside existing |
| `NESTED` | No | Usually behaves like `REQUIRED` |
| `SUPPORTS` | Yes | Join |
| `SUPPORTS` | No | Run without transaction |
| `NOT_SUPPORTED` | Yes | Suspend transaction |
| `NOT_SUPPORTED` | No | Run without transaction |
| `MANDATORY` | Yes | Join |
| `MANDATORY` | No | Exception |
| `NEVER` | Yes | Exception |
| `NEVER` | No | Run without transaction |

For interviews, `REQUIRED`, `REQUIRES_NEW` and `NESTED` are the most important.

## b. `REQUIRED` (the default, most common)

```java
@Transactional // Propagation.REQUIRED
public void placeOrder() {
    orderRepository.save(order);
    paymentService.processPayment();
}

@Transactional
public void processPayment() {
    paymentRepository.save(payment);
}
```

Both methods share **one physical transaction (T1)**:

```text
placeOrder()
    |
    | Transaction T1 starts
    +---- saveOrder()
    +---- processPayment() -- joins T1
    |         +---- savePayment()
    ↓
commit T1
```

### Inner throws, parent does NOT catch

```text
T1 starts
 +-- save order
 +-- processPayment()
       +-- save payment
       +-- RuntimeException
             ↓
       T1 marked rollback-only
 ↓
T1 rolls back
```

**Result: Order ❌, Payment ❌** — both rolled back, same transaction.

### Inner throws, parent DOES catch the exception

```java
@Transactional
public void placeOrder() {
    orderRepository.save(order);
    try {
        paymentService.processPayment(); // throws RuntimeException
    } catch (Exception e) {
        System.out.println("Payment failed");
    }
}
```

Even though the parent **catches** the exception, the inner call already marked T1 as `rollback-only`. On commit, Spring throws `UnexpectedRollbackException` and the whole transaction rolls back.

**Result: Order ❌, Payment ❌** — catching the exception does NOT save the outer work, because `REQUIRED` means a *shared* transaction.

> ⭐ **Key rule:** With `REQUIRED`, if the inner method marks the shared transaction rollback-only, the outer transaction cannot successfully commit — even if the exception is caught.

## c. `REQUIRES_NEW` (independent transaction)

```java
@Transactional(propagation = Propagation.REQUIRES_NEW)
public void processPayment() {
    paymentRepository.save(payment);
}
```

Now there are **two separate physical transactions**:

```text
Outer T1
 +-- saveOrder()
 +-- processPayment()
       | suspend T1
       +---- T2 starts
              +---- savePayment()
              +---- commit/rollback T2
       | resume T1
 ↓
commit/rollback T1
```

### Inner fails, outer catches the exception

```text
T1
 +-- saveOrder()
 +-- suspend T1
 |      T2
 |       +-- savePayment()
 |       +-- exception
 |       +-- ROLLBACK T2
 +-- resume T1
 +-- catch exception
 +-- COMMIT T1
```

**Result: Order ✅, Payment ❌** — T2's rollback does not affect T1. This is the key difference from `REQUIRED`.

### Inner fails (caught) AND outer later throws too

```text
T1
 +-- saveOrder()
 +-- suspend T1 → T2: savePayment() → exception → ROLLBACK T2
 +-- resume T1
 +-- outer throws exception
 +-- ROLLBACK T1
```

**Result: Order ❌, Payment ❌** — both rolled back, but **for independent reasons** (T2 rolled back on its own; T1 rolled back separately).

### Independence cheat sheet

```text
Inner commits + outer rolls back → Inner data ✅ remains, Outer data ❌
Inner rolls back + outer commits → Inner data ❌,           Outer data ✅
```

## d. `NESTED` (savepoint within the same transaction)

```java
@Transactional(propagation = Propagation.NESTED)
public void processPayment() {
    paymentRepository.save(payment);
}
```

Unlike `REQUIRES_NEW`, `NESTED` does **not** create an independent physical transaction — it uses a **savepoint** inside the existing one.

```text
Transaction T1
 +-- saveOrder
 +-- SAVEPOINT S1
 +-- savePayment
 +-- if failure → ROLLBACK TO S1
 +-- continue T1
 +-- commit T1
```

### Inner fails, outer catches

**Result: Order ✅, Payment ❌** — looks similar to `REQUIRES_NEW` output, but internally it just rolls back to the savepoint, not a separate commit/rollback.

### Outer fails (even if inner succeeded)

**Result: Order ❌, Payment ❌** — because the inner work is still physically part of T1; if T1 rolls back, everything since the start of T1 (including the already-passed savepoint) is undone.

## e. `REQUIRED` vs `REQUIRES_NEW` vs `NESTED` — comparison table

| Scenario | `REQUIRED` | `REQUIRES_NEW` | `NESTED` |
| --- | --- | --- | --- |
| Outer transaction | Same T | T1 | T1 |
| Inner transaction | Joins T1 | New T2 | Same T1 + savepoint |
| Inner fails | Entire T1 normally rolls back | T2 rolls back | Rollback to savepoint |
| Inner failure caught | T1 still rollback-only by default | T1 can continue | T1 can continue |
| Outer fails | Everything rolls back | T1 rolls back; committed T2 remains | Everything in T1 rolls back |
| Independent commit? | ❌ | ✅ | ❌ |

### Rollback decision flow

```text
                         INNER METHOD
                              |
               ┌──────────────┼──────────────┐
               |              |              |
            REQUIRED     REQUIRES_NEW      NESTED
               |              |              |
               ↓              ↓              ↓
            Same T1          T2          Savepoint in T1
               |              |              |
        ┌──────┴──────┐   ┌───┴────┐    ┌────┴────┐
        ↓             ↓   ↓        ↓    ↓         ↓
     Success       Failure       Success Failure
        |             |            |       |
        ↓             ↓            ↓       ↓
     T1 continues   T1       T2 independent  rollback
                    rollback     of T1       to savepoint
```

## f. Other propagation levels

| Propagation | Meaning | Existing tx? → Behavior |
| --- | --- | --- |
| `SUPPORTS` | "Use a transaction if one exists, otherwise run without one." | Yes → join; No → run without transaction |
| `MANDATORY` | "I require an existing transaction." | Yes → join; No → **exception** |
| `NOT_SUPPORTED` | "I don't want a transaction." | Yes → **suspend** it, run plainly, then resume; No → run without transaction |
| `NEVER` | "I must not run inside a transaction." | Yes → **exception**; No → run normally |

### Full propagation cheat sheet

```text
REQUIRED        Existing → JOIN            | None → CREATE
REQUIRES_NEW    Existing → SUSPEND+CREATE  | None → CREATE NEW
NESTED          Existing → SAVEPOINT       | None → behaves like REQUIRED
SUPPORTS        Existing → JOIN            | None → NO TRANSACTION
NOT_SUPPORTED   Existing → SUSPEND         | None → NO TRANSACTION
MANDATORY       Existing → JOIN            | None → EXCEPTION
NEVER           Existing → EXCEPTION       | None → NO TRANSACTION
```

## g. Isolation levels (a different concern entirely)

Propagation asks *"which transaction am I participating in?"* Isolation asks *"what can my transaction see while other transactions are modifying data?"*

Standard levels: `READ_UNCOMMITTED`, `READ_COMMITTED`, `REPEATABLE_READ`, `SERIALIZABLE` (plus Spring's `DEFAULT`, meaning "use the database's default").

### The three classic concurrency problems

- **Dirty Read** — T1 reads data T2 changed but hasn't committed yet (and T2 later rolls back).
- **Non-repeatable Read** — T1 reads the same row twice in one transaction and gets different values because T2 committed a change in between.
- **Phantom Read** — T1 re-runs the same range query and sees new rows that T2 inserted and committed in between.

### Isolation level chart

| Isolation | Dirty Read | Non-repeatable Read | Phantom Read |
| --- | --- | --- | --- |
| `READ_UNCOMMITTED` | ❌ Allowed | ❌ Allowed | ❌ Allowed |
| `READ_COMMITTED` | ✅ Prevented | ❌ Allowed | ❌ Allowed |
| `REPEATABLE_READ` | ✅ Prevented | ✅ Prevented | DB-dependent |
| `SERIALIZABLE` | ✅ Prevented | ✅ Prevented | ✅ Prevented |

```text
READ_UNCOMMITTED  → allows dirty reads
READ_COMMITTED    → prevents dirty reads
REPEATABLE_READ   → prevents dirty + non-repeatable reads (phantom behavior is DB-dependent)
SERIALIZABLE      → strongest isolation, prevents all three
```

### Example: `READ_UNCOMMITTED` (dirty read)

```text
T1                         T2
                           UPDATE balance = 500 (NOT COMMITTED)
SELECT balance → 500
                           ROLLBACK
Actual balance → 1000
```

T1 saw a value that never actually existed as committed data.

### Example: `READ_COMMITTED` (non-repeatable read)

```text
T1                         T2
SELECT balance → 1000
                           UPDATE → 500; COMMIT
SELECT balance → 500
```

T1 cannot see uncommitted data, but T2 can still commit a change between T1's two reads.

### Example: `REPEATABLE_READ`

```text
T1                         T2
SELECT balance → 1000
                           UPDATE → 500; COMMIT
SELECT balance → 1000   (still sees original value)
```

Same row, same transaction, same value — but phantom-row behavior across *range* queries still depends on the specific database engine.

### `SERIALIZABLE` — strongest, lowest concurrency

```text
SERIALIZABLE
Correctness ↑
Concurrency ↓
```

Database prevents conflicting concurrent transactions outright (highest consistency, most blocking/contention).

## h. Propagation + Isolation together

```java
@Transactional(
    propagation = Propagation.REQUIRES_NEW,
    isolation = Isolation.REPEATABLE_READ
)
public void processPayment() { }
```

This means: *"Create a new independent transaction, and run that transaction using `REPEATABLE_READ` isolation."* Each **physical** transaction can have its own isolation setting:

```text
T1 (READ_COMMITTED)
 +---- suspend T1
 |    T2 (REPEATABLE_READ)
 |    +-- commit
 +---- resume T1
```

### Subtle trap: `REQUIRED` + different isolation level

```java
@Transactional(isolation = Isolation.READ_COMMITTED)
public void parent() { child(); }

@Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.SERIALIZABLE)
public void child() { }
```

Because `REQUIRED` joins the existing transaction, `child()`'s `SERIALIZABLE` setting is **ignored** — there is no new physical transaction, so the isolation level actually in effect is the one the parent's transaction already started with (`READ_COMMITTED`).

> ⭐ If you need a genuinely independent transaction with its own isolation level, use `REQUIRES_NEW`.

## i. Big picture: Propagation vs Isolation

```text
                 TRANSACTION
                     |
          ┌──────────┴──────────┐
          |                     |
     PROPAGATION              ISOLATION
          |                     |
          ↓                     ↓
 Which transaction?       What can I see?
          |                     |
          ↓                     ↓
 REQUIRED                READ_UNCOMMITTED
 REQUIRES_NEW            READ_COMMITTED
 NESTED                   REPEATABLE_READ
 SUPPORTS                 SERIALIZABLE
 NOT_SUPPORTED
 MANDATORY
 NEVER
```

**Propagation = transaction boundary relationship. Isolation = visibility/concurrency behavior inside a transaction.**

# Question 12: How to write CompletableFuture code?

CompletableFuture is used for asynchronous programming without manually blocking threads.

## a. Basic example

```java
import java.util.concurrent.CompletableFuture;

public class CompletableFutureHandsOn {
    public static void main(String[] args) {
        CompletableFuture<String> future = CompletableFuture.supplyAsync(() -> {
            System.out.println("Fetching data...");
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return "Hello from CompletableFuture";
        });

        // callback after task completes
        future.thenAccept(result -> System.out.println(result));

        // wait for completion
        future.join();
    }
}
```

## b. Common methods

- `supplyAsync(() -> value)` — runs a task and returns a value from background thread
- `runAsync(() -> ...)` — runs a task with no return value
- `thenApply(x -> y)` — transforms result
- `thenAccept(x -> ...)` — consumes result without returning
- `thenCompose(...)` — chain async tasks one after another
- `thenCombine(...)` — combine results of two futures
- `exceptionally(ex -> ...)` — handle exceptions

## c. Example with chaining and error handling

```java
CompletableFuture<String> userFuture = CompletableFuture.supplyAsync(() -> {
    return "Alice";
});

CompletableFuture<Integer> orderFuture = CompletableFuture.supplyAsync(() -> {
    return 3;
});

CompletableFuture<String> result = userFuture
    .thenCombine(orderFuture, (user, orders) -> user + " has " + orders + " orders")
    .thenApply(str -> "Result: " + str)
    .exceptionally(ex -> "Error: " + ex.getMessage());

System.out.println(result.join());
```

## d. Important methods

- `join()` — gets the result and throws CompletionException if failed
- `get()` — also works, but `join()` is simpler in lambda context

# Question 13: Do you need ExecutorService for CompletableFuture?

Short answer: **No, it is not required.**

## a. Without ExecutorService

```java
CompletableFuture<String> future = CompletableFuture.supplyAsync(() -> {
    return "Hello";
});
```

If you omit the executor, Java uses the common `ForkJoinPool` (default async pool).

This is sufficient for simple async tasks.

## b. With ExecutorService

```java
ExecutorService executor = Executors.newFixedThreadPool(4);

CompletableFuture<String> future = CompletableFuture.supplyAsync(() -> {
    return "Hello";
}, executor);
```

Use `ExecutorService` when:

- you want control over thread count
- tasks are blocking I/O or CPU-heavy
- you want to avoid overwhelming the common pool
- you need custom thread management

## c. Interview summary

- `ExecutorService` is **not required** for `CompletableFuture`
- Use default `ForkJoinPool` for simple async operations
- Use custom `ExecutorService` in production for better control over threading and resource management

# Question 14: How do you write CompletableFuture without ExecutorService?

Yes, you can absolutely write `CompletableFuture` without explicitly using `ExecutorService`.

## a. Basic example without ExecutorService

```java
import java.util.concurrent.CompletableFuture;

public class CompletableFutureHandsOn {
    public static void main(String[] args) {
        CompletableFuture<String> future = CompletableFuture.supplyAsync(() -> {
            System.out.println("Running in background thread");
            return "Hello from CompletableFuture";
        });

        System.out.println(future.join()); // waits for result
    }
}
```

**Output:**

```
Running in background thread
Hello from CompletableFuture
```

## b. What happens internally

- Java uses the default common `ForkJoinPool`
- This is enough for simple async tasks
- No thread management overhead

## c. When to add ExecutorService

You only need `ExecutorService` when:

- you want a custom thread pool size
- you want to limit the number of threads
- you need better control over task execution
- you're running CPU-heavy or blocking I/O tasks

Example:

```java
ExecutorService executor = Executors.newFixedThreadPool(2);

CompletableFuture<String> future = CompletableFuture.supplyAsync(() -> {
    return "Hello";
}, executor);

System.out.println(future.join());
```

## d. Interview takeaway

You can create and run a `CompletableFuture` without explicitly using `ExecutorService`. The default common pool is fine for typical async operations. Use a custom `ExecutorService` when you need explicit control over threads.

## e. Comparison

| Scenario | Use Default Pool | Use Custom ExecutorService |
| --- | --- | --- |
| Simple async operations | ✅ Yes | No |
| Blocking I/O tasks | No | ✅ Yes |
| CPU-heavy tasks | No | ✅ Yes |
| Need thread control | No | ✅ Yes |
| Production apps | Maybe | ✅ Usually yes |

## f. Senior interview answer

"CompletableFuture does not require an ExecutorService. If you omit the executor, Java uses the common ForkJoinPool for async operations. In production, I would use a custom ExecutorService for better control over thread pools and to avoid overwhelming the shared common pool, especially for blocking or CPU-intensive tasks."

# Question 15: What is CopyOnWriteArrayList?

CopyOnWriteArrayList is a thread-safe List implementation designed for read-heavy, write-rare scenarios.

## a. Core idea

```java
CopyOnWriteArrayList<String> users =
        new CopyOnWriteArrayList<>();

users.add("A");
users.add("B");
users.add("C");
```

Internally:

```text
[A, B, C]
```

When one thread reads:

```java
for (String user : users) {
    System.out.println(user);
}
```

And another thread modifies:

```java
users.add("D");
```

Instead of modifying the existing array while another thread is reading, CopyOnWriteArrayList creates a new copy:

```text
Old array              New array
[A, B, C]              [A, B, C, D]
   ↑                         ↑
Current reader            New readers
```

The existing reader can safely continue using its snapshot.

## b. Why "Copy-On-Write"?

Because whenever you write (add, remove, set), the underlying array is copied.

```text
READ
  ↓
Use existing array
  ↓
No copying

WRITE
  ↓
Create new array
  ↓
Apply modification
  ↓
Replace old array
```

## c. When to use it

CopyOnWriteArrayList is excellent for:

```text
100,000 reads
     +
10 writes
```

But NOT good for:

```text
100 reads
     +
100,000 writes
```

Because frequent writes mean frequent array copying, which is expensive.

## d. Real-time example: Notification system

```text
Notification Service
        |
        ↓
Registered listeners
[A, B, C, D, E]
```

Every notification needs to iterate all listeners:

```java
for (Listener listener : listeners) {
    listener.notify(event);
}
```

Listeners are read/iterated frequently, but adding/removing listeners is rare.

**Solution:**

```java
CopyOnWriteArrayList<Listener> listeners =
        new CopyOnWriteArrayList<>();
```

## e. Important distinction

CopyOnWriteArrayList does NOT mean:

"It locks the list every time somebody reads it."

Instead, its key idea is:

**Readers can safely read an existing snapshot while writers create a new copy.**

So it provides safe concurrent iteration without requiring readers to lock the collection.

## f. How it works internally

```text
Thread 1 (read)
  |
  v
Get current array snapshot
  |
  v
Iterate over snapshot
  (can continue even if array changes)

Thread 2 (write)
  |
  v
Acquire lock
  |
  v
Copy array
  |
  v
Modify copy
  |
  v
Replace reference
  |
  v
Release lock
```

## g. Pros and cons

| Aspect | Benefit / Issue |
| --- | --- |
| **Read safety** | ✅ Readers never need to lock |
| **Iteration safety** | ✅ No ConcurrentModificationException |
| **Write cost** | ❌ Expensive (array copy on every write) |
| **Memory overhead** | ❌ Two copies of array during write |
| **Best use case** | ✅ Read-heavy, write-rare scenarios |
| **Worst use case** | ❌ High write frequency |

## h. Interview answer

"CopyOnWriteArrayList is a thread-safe List designed for read-heavy, write-rare scenarios. Whenever the list is modified, Java creates a new copy of the underlying array. Existing iterators can safely continue over their snapshot, so concurrent modification exceptions are avoided. The trade-off is that writes are expensive because the entire array must be copied. It is ideal for situations like listener registries or event handlers where iteration happens far more frequently than modification."

## i. Comparison with other thread-safe collections

| Collection | Best For | Mechanism |
| --- | --- | --- |
| CopyOnWriteArrayList | Read-heavy, write-rare | Copy-on-write |
| Collections.synchronizedList() | General-purpose | Full lock on read/write |
| ArrayList | Single-threaded | No synchronization |
| ConcurrentHashMap | Read/write balanced | Segment-based locking |

## j. Code example

```java
import java.util.concurrent.CopyOnWriteArrayList;

public class ListenerRegistry {
    private CopyOnWriteArrayList<EventListener> listeners =
            new CopyOnWriteArrayList<>();

    public void addListener(EventListener listener) {
        listeners.add(listener);
    }

    public void removeListener(EventListener listener) {
        listeners.remove(listener);
    }

    public void notifyAll(Event event) {
        // Safe concurrent iteration
        for (EventListener listener : listeners) {
            listener.onEvent(event);  // Can safely add/remove listeners in listener
        }
    }
}
```

Even if a listener tries to remove itself or another listener during iteration, the existing snapshot is safe.

# Question 16: How do you implement rate-limiting in a REST API for financial transactions to prevent fraud?

For a financial transaction API, rate limiting should not be just "100 requests/minute." It must combine technical rate limiting + transaction-specific fraud rules.

## a. Architecture

```text
Client
  |
  ↓
API Gateway
  |
  | 1. Rate limit
  ↓
Authentication
  |
  | 2. Identify customer/account/device
  ↓
Fraud / Risk Service
  |
  | 3. Transaction-specific rules
  ↓
Payment Service
  |
  ↓
Database / Payment Provider
```

## b. Real-time example

A customer normally makes 5–10 transactions/hour.

Suddenly an attacker obtains the token and sends:

```text
100 payment requests in 10 seconds
```

We want to stop this before processing.

## c. Step 1: Rate limit at the Gateway

Define multi-dimensional limits:

```text
Customer: C123

100 requests / minute
10 payment requests / minute
3 payment requests / second
```

If exceeded:

```
HTTP 429 Too Many Requests
```

For a distributed system, use **Redis** or an API Gateway rate limiter:

```text
           Redis
         /   |   \
        /    |    \
   Server1 Server2 Server3
```

All instances see the same counter.

## d. Step 2: Don't rate-limit only by IP

This is critical for financial APIs.

❌ Bad:

```text
IP 1.2.3.4 → 100 requests/min
```

An attacker can change IP and bypass.

✅ Good:

Use multiple dimensions:

```text
customer:C123       → 10 payments/min
account:A456        → 5 payments/min
device:D789         → 20 payments/min
IP:1.2.3.4          → 100 requests/min
API_client:mobile   → 50 requests/min
```

## e. Step 3: Add transaction-specific fraud rules

Rate limiting alone doesn't catch every fraud.

Example:

Customer normally transacts:

```text
₹2,000 – ₹5,000
```

Suddenly:

```text
₹5,00,000 transaction
```

Even with rate limit OK, this is suspicious.

Evaluate:

```text
Transaction amount
+
Transaction frequency
+
Customer history
+
Location
+
Device
+
Beneficiary
```

Calculate Risk Score:

```text
Normal amount              +10
New device                 +20
New beneficiary            +25
10 transactions/1 minute  +30
Unusual location           +20
                           ----
                           105
```

Then:

```text
0–30    → Allow
31–60   → Additional verification (OTP, 2FA)
61–80   → Hold/manual review
81+     → Block
```

## f. Step 4: Use Token Bucket algorithm

Token Bucket is common for rate limiting.

```text
Bucket capacity = 10 tokens
Refill = 1 token/second

Transaction request
       ↓
Need 1 token
       ↓
Token available?
   /          \
 Yes           No
  ↓             ↓
Allow          429
```

If customer sends 10 requests quickly, bucket empties.

Further requests rejected until tokens replenish.

Sliding Window is an alternative, but Token Bucket is more intuitive for financial APIs.

## g. Step 5: Spring Boot example

Controller:

```java
@PostMapping("/payments")
public ResponseEntity<?> makePayment(
        @RequestBody PaymentRequest request) {

    fraudService.check(request);  // Risk scoring

    return paymentService.process(request);
}
```

But ideally, rate limiting happens **before** reaching the controller:

```text
API Gateway
    ↓
Rate Limiter (Redis)
    ↓
Spring Security
    ↓
Controller
```

This prevents abusive traffic from consuming app resources.

## h. Step 6: Idempotency (Critical for Financial APIs)

For financial APIs, combine rate limiting with idempotency.

Attacker/client retrying the same payment must not create duplicates.

Request:

```
POST /payments
Idempotency-Key: 8f7a-1234
```

Server stores:

```text
8f7a-1234 → Transaction TX1001 → SUCCESS
```

Same request again:

```text
Same Idempotency-Key
        ↓
Already processed
        ↓
Return existing result (no duplicate charge)
```

Rate limiting controls **how many** requests.

Idempotency controls **duplicate financial operations**.

They solve different problems.

## i. Summary table

| Layer | Mechanism | Purpose |
| --- | --- | --- |
| **Gateway** | Rate limit (token bucket / sliding window) | Control request volume |
| **Multi-dimensional** | customer, account, device, IP, client | Prevent IP bypass |
| **Fraud Service** | Risk scoring, amount/device/location analysis | Detect suspicious behavior |
| **Challenge** | OTP, 2FA, additional verification | Stop fraudulent transactions |
| **Blocking** | Reject high-risk transactions | Prevent financial loss |
| **Idempotency** | Deduplicate by request key | Prevent double-charging |

## j. Senior interview answer

"For a financial transaction API, I would implement rate limiting at the API Gateway using a distributed mechanism such as Redis with a token-bucket or sliding-window algorithm. Rather than relying only on IP, I would rate-limit using multiple dimensions like customer ID, account ID, device, and API client to prevent attackers from bypassing limits by changing IP. For transaction-specific fraud prevention, I would combine the rate limiter with a dedicated fraud or risk service that scores transactions based on amount, frequency, device, beneficiary, location, and customer history. Suspicious transactions could be blocked, challenged with additional authentication, or sent for manual review. I would also implement idempotency keys for all payment endpoints to ensure retries don't create duplicate transactions."

## k. Code sketch: Redis-based rate limiter

```java
@Component
public class RateLimiter {
    
    private final RedisTemplate<String, Integer> redisTemplate;
    
    public boolean isAllowed(String customerId, int limit, int windowSeconds) {
        String key = "rate:" + customerId;
        Integer count = redisTemplate.opsForValue().get(key);
        
        if (count == null || count < limit) {
            redisTemplate.opsForValue().increment(key);
            redisTemplate.expire(key, windowSeconds, TimeUnit.SECONDS);
            return true;
        }
        
        return false;
    }
}

@PostMapping("/payments")
public ResponseEntity<?> makePayment(
        @RequestBody PaymentRequest request,
        @RequestHeader("Authorization") String token) {

    String customerId = extractCustomerId(token);
    
    if (!rateLimiter.isAllowed(customerId, 10, 60)) {
        return ResponseEntity.status(429).build();
    }
    
    FraudRiskScore risk = fraudService.evaluate(request);
    
    if (risk.getScore() > 80) {
        return ResponseEntity.status(403).body("Transaction blocked");
    }
    
    return ResponseEntity.ok(paymentService.process(request));
}
```
