# Q) Explain `@SpringBootApplication` annotation

In Spring Boot, `@SpringBootApplication` is the main annotation used to start and configure a Spring Boot application. It combines three important annotations into one.

## 1. What is inside `@SpringBootApplication`?

```java
@SpringBootApplication
public class MyApplication {

    public static void main(String[] args) {
        SpringApplication.run(MyApplication.class, args);
    }
}
```

Internally, `@SpringBootApplication` combines these three annotations:

- `@SpringBootConfiguration` declares the class as a source of Spring configuration. It is a specialized form of `@Configuration`.
- `@EnableAutoConfiguration` enables Spring Boot's automatic configuration based on the classpath, properties, and existing beans.
- `@ComponentScan` scans packages for components such as `@Component`, `@Service`, `@Repository`, and `@Controller`.

Let's understand each annotation with a practical Spring Boot example.

## 2. `@SpringBootConfiguration`

This identifies the main class as a source of Spring configuration.

```java
@SpringBootConfiguration
public class MyApplication {

    @Bean
    public PaymentService paymentService() {
        return new PaymentService();
    }
}
```

Spring can process the `@Bean` method and register the returned `PaymentService` object in the application context.

Remember: `@SpringBootConfiguration` is a Spring Boot-specific specialization of `@Configuration`.

## 3. `@EnableAutoConfiguration`

This is one of the most important features of Spring Boot. It tells Spring Boot to configure your application based on the libraries and configuration available.

For example, suppose your Maven dependencies include:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
</dependency>
```

Spring Boot can automatically configure web application infrastructure, including an embedded web server and Spring MVC components, when the relevant conditions are satisfied.

Similarly, when you add Spring Data JPA and a database driver, Spring Boot can configure database-related infrastructure based on your properties and available beans.

For example:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/orders
spring.datasource.username=postgres
spring.datasource.password=secret
```

With the appropriate dependencies and a reachable database, Spring Boot can configure a `DataSource` automatically.

**Important:** Auto-configuration is conditional. Spring Boot generally backs off when you provide your own configuration for the same functionality.

## 4. `@ComponentScan`

This tells Spring where to search for Spring-managed components.

Suppose your project structure is:

```text
com.example
├── MyApplication.java
├── controller/OrderController.java
├── service/OrderService.java
└── repository/OrderRepository.java
```

If `MyApplication` is in `com.example`, component scanning normally covers that package and its subpackages.

```java
@SpringBootApplication
public class MyApplication {
    public static void main(String[] args) {
        SpringApplication.run(MyApplication.class, args);
    }
}
```

Spring can discover classes such as:

```java
@Service
public class OrderService {
}

@RestController
public class OrderController {
}
```

**Interview tip:** Place the main application class in a top-level package above your controllers, services, and repositories. Otherwise, you may need to configure scanning explicitly.

## 5. What happens when `SpringApplication.run()` executes?

```java
SpringApplication.run(MyApplication.class, args);
```

At a high level:

1. The application starts.
2. Spring prepares the application context.
3. Configuration and component scanning are processed.
4. Auto-configuration selects applicable configurations.
5. Beans are created and dependencies injected.
6. The application becomes ready.

For a web application, the embedded server is started.

This is a simplified view; the exact startup sequence depends on the application type and configuration.

## 6. Can we replace `@SpringBootApplication` with three annotations?

Yes. Conceptually, you can write:

```java
@Configuration
@EnableAutoConfiguration
@ComponentScan
public class MyApplication {

    public static void main(String[] args) {
        SpringApplication.run(MyApplication.class, args);
    }
}
```

This provides the equivalent core combination for many applications. In typical Spring Boot applications, prefer `@SpringBootApplication` because it is concise and conventional.

## 7. Common senior-level interview questions

| Question | Answer |
|---|---|
| Is `@SpringBootApplication` mandatory? | No. You can configure a Spring Boot application using other configuration approaches. |
| Does it create all beans automatically? | No. It enables component scanning and auto-configuration, but bean registration depends on the applicable definitions and conditions. |
| Does `@EnableAutoConfiguration` scan your own services? | No. That is primarily the responsibility of component scanning. |
| Where should the main class be placed? | Usually in the root package above the application's components. |
| Can we exclude an auto-configuration? | Yes, using the `exclude` attribute or the relevant configuration properties where supported. |
| Is Spring Boot the same as Spring Framework? | No. Spring Boot builds on Spring Framework and simplifies setup, configuration, and application deployment. |

## Best interview answer

`@SpringBootApplication` is a composite annotation that combines `@SpringBootConfiguration`, `@EnableAutoConfiguration`, and `@ComponentScan`. The first identifies the main configuration class, the second enables conditional auto-configuration based on the classpath and application settings, and the third discovers application components. Together, they simplify Spring Boot application setup and allow us to bootstrap the application using `SpringApplication.run()`.

---

# Q) How many ways can we create an object? Explain the different ways.

There are several ways to create objects in Java. In a Spring Boot application, these five common approaches illustrate both ordinary Java object construction and Spring-managed bean creation. The first two let Spring manage the object; the others create objects directly or use a construction pattern.

## 1. Spring-managed component (`@Component` / `@Service`)

Annotate an application class with a stereotype annotation. Component scanning discovers it, and Spring creates and manages it as a bean. By default, Spring beans are singleton-scoped, meaning one shared bean instance is used per application context.

```java
@Service
public class PaymentService {

    public void processPayment(double amount) {
        System.out.println("Processing payment of $" + amount);
    }
}
```

Inject the bean where it is needed, preferably with constructor injection:

```java
@RestController
public class PaymentController {
    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }
}
```

## 2. A `@Bean` method in a `@Configuration` class

Use `@Bean` when you need Spring to manage an object, especially one from a third-party library that you cannot annotate, or when creation needs custom logic.

```java
@Configuration
public class AppConfig {

    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.enable(SerializationFeature.INDENT_OUTPUT);
        return mapper;
    }
}
```

Spring registers the returned object as a bean. Its default scope is singleton. In a proxied `@Configuration` class, calls between `@Bean` methods are intercepted so Spring can return the managed bean.

## 3. The `new` keyword

This is the standard Java approach: the code directly invokes a constructor. Unless the object is subsequently registered with Spring, Spring does not manage it or inject its dependencies.

```java
public class ReportGenerator {

    public void generate() {
        AuditRecord record =
                new AuditRecord("USER_LOGIN", LocalDateTime.now());
        // Use the locally created record.
    }
}
```

Use `new` for ordinary Java objects such as DTOs, exceptions, and short-lived helper objects when they do not need Spring's bean management.

## 4. Builder pattern (for example, Lombok `@Builder`)

The builder pattern provides a readable way to construct objects with multiple fields. It is a design pattern, not a separate Java object-instantiation mechanism; the builder eventually creates the object.

```java
@Data
@Builder
public class UserDto {
    private String username;
    private String email;
    private int age;
}
```

```java
UserDto user = UserDto.builder()
        .username("john_doe")
        .email("john@example.com")
        .age(28)
        .build();
```

This is useful for DTOs and value objects, especially when constructors with many parameters would be difficult to read. Lombok must be included and configured in the project for its annotations to work.

## 5. Reflection

Reflection can load and instantiate a class at runtime when its name is only known dynamically. Prefer the constructor API over the deprecated `Class.newInstance()` method.

```java
public class DynamicLoader {

    public Object loadClassDynamically(String className)
            throws ReflectiveOperationException {
        Class<?> clazz = Class.forName(className);
        return clazz.getDeclaredConstructor().newInstance();
    }
}
```

This example requires an accessible no-argument constructor. Reflection is uncommon in application business logic, but frameworks such as Spring and Jackson use reflective techniques internally.

## Summary

| Approach | Who creates the object? | Is it managed by Spring? |
|---|---|---|
| `@Component` / `@Service` | Spring container | Yes |
| `@Bean` method | Spring invokes the factory method | Yes |
| `new` | Application code | No, unless explicitly registered |
| Builder | Builder implementation | No, unless explicitly registered |
| Reflection | Application code or a framework | No, unless explicitly registered |

These are five common approaches, not an exhaustive list of every Java construction mechanism. In Spring applications, use Spring-managed beans for application services and dependencies; use ordinary construction for values and objects whose lifecycle does not need container management.

---

# Q) What happens if an exception is raised while creating a custom object? Is it stored in memory?

If an exception is thrown during an object's instance initialization or constructor, the `new` expression completes abruptly: it does not return a reference to the caller, and the assignment to the target variable does not take place.

```java
CustomObject object = new CustomObject(); // Suppose the constructor throws.
```

If `object` was previously `null`, it remains `null`. If it already referred to another object, that existing reference remains unchanged.

## What happens internally?

At a high level, the JVM allocates memory for the instance and initializes its fields to default values, then runs instance initialization code and the constructor. If that code throws an exception, construction does not complete and the caller receives the exception rather than a reference to the new instance.

```java
public class CustomObject {
    public CustomObject() {
        throw new IllegalArgumentException("Invalid object state");
    }
}
```

The allocated memory is not necessarily reclaimed immediately. If the partially initialized instance has not escaped and no live reference to it remains, it is eligible for garbage collection, and the JVM may reclaim it later. This does not by itself cause a memory leak.

**Important caveat:** A constructor can publish `this` before it throws—for example, by storing it in a static field or registering it with a listener. In that case, the partially initialized object may remain reachable and can cause bugs or retain memory. Avoid letting `this` escape during construction.

## What if a static initializer throws?

A static initializer (`static { ... }`) runs during class initialization, not while allocating an individual instance. If it fails, class initialization fails; the JVM generally reports an `ExceptionInInitializerError` for the first failure, and subsequent uses may fail with `NoClassDefFoundError`. No instance is created by a `new` expression that cannot proceed past the failed class initialization.

## What happens when Spring creates a bean?

If an exception occurs during a Spring bean's construction or initialization, Spring reports bean creation or context refresh failure, commonly through a `BeanCreationException` (which may wrap the original cause). The failed bean is not exposed as a successfully initialized singleton. If context refresh fails, Spring cleans up the context and destroys already-created singleton beans when their lifecycle supports it. The exact cleanup depends on the failure point and bean lifecycle.

---

# Q) What is `volatile`? When have you used it in a project? Also explain synchronization and how it helps.

`volatile` and `synchronized` are Java concurrency features for coordinating access to shared state between threads. They provide different guarantees: `volatile` provides visibility and ordering for a field, while synchronization can also make a critical section mutually exclusive.

## 1. What is `volatile`?

`volatile` is a modifier for a field. A write to a volatile field happens-before subsequent reads of that field, so threads that read it observe the published value and the relevant ordering guarantees. This is specified by the Java Memory Model; it is more precise than describing volatile as simply forcing every access to RAM.

`volatile` does **not** make compound operations atomic. For example, `count++` consists of a read, an increment, and a write, so concurrent increments can still be lost even if `count` is volatile.

```java
private volatile boolean shutdownRequested;
```

A volatile flag is suitable when one thread updates a state indicator and other threads check it, provided the operation does not require an atomic read-modify-write.

## 2. Example: signaling a background worker

For example, a background polling worker could use a volatile flag to observe a shutdown request from another thread:

```java
@Component
public class MetricsPollingWorker implements Runnable {
    private volatile boolean shutdownRequested;

    @Override
    public void run() {
        while (!shutdownRequested) {
            pollMetrics();
        }
    }

    public void stopWorker() {
        shutdownRequested = true;
    }

    private void pollMetrics() {
        // Poll and process metrics.
    }
}
```

The volatile field ensures the worker sees the updated flag when it checks it again. In production code, a managed task executor and its shutdown lifecycle are often preferable to manually managing threads. If the worker blocks while waiting or sleeping, use interruption or another appropriate wake-up mechanism as well; changing the flag alone does not wake a blocked thread.

**Interview tip:** Describe this as an example only if it matches your experience. When asked about your project, explain the actual shared state, the threads that accessed it, and why `volatile` was sufficient.

## 3. What is synchronization, and how does it help?

The `synchronized` keyword uses an object's intrinsic monitor lock (or the class monitor for a static synchronized method). Only one thread at a time can hold a particular monitor. Threads synchronizing on the same monitor therefore cannot execute their protected sections concurrently. Releasing a monitor happens-before a later acquisition of that same monitor, providing visibility as well as mutual exclusion.

```java
public class BankAccount {
    private double balance = 1_000.0;

    public synchronized void withdraw(double amount) {
        if (balance >= amount) {
            balance -= amount;
        }
    }
}
```

Here, synchronizing the method protects the check-and-update operation from concurrent withdrawals on the same `BankAccount` instance. Synchronization only coordinates code that uses the same lock; unsynchronized accesses to the same state can still cause races. In real financial applications, use appropriate monetary types and transaction controls rather than relying on this simplified example alone.

Synchronization can protect compound operations and shared mutable state, but contention can make threads wait. Use the narrowest sensible critical section and consistently use the same lock for all accesses that require coordination.

## 4. `volatile` vs. `synchronized`

| Feature | `volatile` | `synchronized` |
|---|---|---|
| Applies to | Fields | Methods or code blocks |
| Visibility and ordering | Yes, for reads and writes of that field | Yes, between sections synchronized on the same monitor |
| Mutual exclusion | No | Yes, for code using the same monitor |
| Makes compound operations atomic | No | Yes, when the complete operation is protected by the same monitor |
| Common use | A simple shared status flag | Protecting a multi-step operation on shared mutable state |

Use `volatile` when visibility of a simple field is the requirement. Use synchronization (or a suitable higher-level concurrency utility, such as an atomic class or lock) when multiple operations must act as one coordinated operation.

---

# Q) Circular dependency injection: if A has B and B has A, what happens and how do you handle it?

A circular dependency occurs when Bean A depends on Bean B, and Bean B depends on Bean A (for example, `ClassA` injects `ClassB` via its constructor, and `ClassB` injects `ClassA` via its constructor).

What happens depends on the injection type (constructor vs. setter/field) and the Spring Boot version.

## 1. Default behavior (Spring Boot 2.6+)

The application fails at startup with `BeanCurrentlyInCreationException` (wrapped in `UnsatisfiedDependencyException`):
"Requested bean is currently in creation: Is there an unresolvable circular reference?"

Spring Boot 2.6 changed `spring.main.allow-circular-references` from `true` to `false`.

Why? Circular dependencies indicate tight coupling and poor design. They can cause unpredictable initialization order, missing dependencies in `@PostConstruct`, and hidden bugs.

## 2. Constructor vs. setter/field injection

- **Constructor injection (always fails):** To create A, Spring needs B; to create B, it needs A. Neither can be instantiated.
- **Field/setter injection (allowed before 2.6):** Spring resolved it with its three-level singleton cache, which exposes an "early reference" of a bean before it is fully initialized.
  - This works only for **singleton** beans. Prototype-scoped cycles always fail.
  - Accessing the dependency before full initialization can cause `NullPointerException`.

## 3. How to handle it (best practice to quick fix)

**A. Redesign / refactor (best practice).** Extract the shared logic into a third component, or merge the tightly coupled classes.
Example: instead of `OrderService` <-> `InvoiceService`, extract a `BillingCalculationService` that both use.

**B. `@Lazy` (quick fix).** Inject a lazy proxy that is resolved on first use. It can go on a constructor parameter, field, or setter.

```java
@Service
public class OrderService {
    private final InvoiceService invoiceService;

    public OrderService(@Lazy InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }
}
```

**C. Re-enable circular references (not recommended).** Temporary escape hatch for legacy apps:

```properties
spring.main.allow-circular-references=true
```

## 4. Other ways to break the cycle

- **Setter injection on one side:** constructor injection for A, setter for B (needs `allow-circular-references=true` on Boot 2.6+).
- **`ObjectProvider<B>` / `Provider<B>`:** call `getObject()` when needed, so lookup is lazy at runtime.
- **`ApplicationContext.getBean()`:** last resort (service-locator anti-pattern).
- **Events:** publish an `ApplicationEvent` instead of calling the other bean directly.
- **`@PostConstruct` / `InitializingBean`:** resolve the dependency after construction.

## Best interview answer

Constructor-injected cycles can't be resolved. Spring Boot 2.6+ also rejects field/setter cycles by default. The right fix is to refactor by extracting a third bean or moving the shared logic. If that isn't possible, use `@Lazy` or `ObjectProvider`. Setting `allow-circular-references=true` is only a temporary workaround.

---

# Q) Security: JWT. How did you secure microservices, and how do you customize it?

Securing microservices with JSON Web Tokens (JWT) uses a stateless, token-based model. Microservices scale horizontally, so in-memory HTTP sessions don't work well. A token is issued once at login, and each microservice independently validates its signature without querying a central database.

## 1. High-level flow

1. **Authentication service:** The client sends credentials to the Auth Service. After validation, it issues a signed JWT with user claims (ID, roles, permissions).
2. **Requests:** The client sends the token in the header `Authorization: Bearer <token>`. This goes through the API Gateway to the downstream services.
3. **Stateless validation:** Each microservice, configured as an OAuth2 Resource Server, verifies the signature with a shared secret or the issuer's public key (RSA/JWKS). It checks expiry, extracts roles, and sets the `SecurityContext` for the request thread, without a database call.

## 2. Standard implementation (Spring Security 6+, Resource Server)

Don't write a custom JWT filter from scratch. Configure the service as an OAuth2 Resource Server.

**Step 1: Dependencies**

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-oauth2-resource-server</artifactId>
</dependency>
```

**Step 2: `application.yml`**

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: https://auth-service.internal/oauth2/default
          # OR a JWKS endpoint / public key:
          # jwk-set-uri: https://auth-service.internal/.well-known/jwks.json
```

Symmetric (HMAC) secrets need a custom `JwtDecoder` bean. Prefer asymmetric keys, so services only hold the public key. Never hard-code secrets; load them from a vault or environment variables.

**Step 3: Security filter chain**

```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable()) // Safe only for stateless, header-token APIs (no cookies)
            .sessionManagement(session ->
                    session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/public/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()));

        return http.build();
    }
}
```

## 3. How do you customize it?

Default JWT claims rarely match real business roles. You customize by overriding the authentication converter and the exception handlers.

### Customization A: Map custom roles/authorities

By default Spring reads the `scope`/`scp` claim and prefixes authorities with `SCOPE_`. If roles are in a custom `roles` claim, use a `JwtAuthenticationConverter`:

```java
@Bean
public JwtAuthenticationConverter jwtAuthenticationConverter() {
    JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();
    authoritiesConverter.setAuthoritiesClaimName("roles"); // read "roles" instead of "scope"
    authoritiesConverter.setAuthorityPrefix("ROLE_");      // so hasRole("ADMIN") works

    JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
    converter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);
    return converter;
}
```

Register it in the filter chain:

```java
.oauth2ResourceServer(oauth2 -> oauth2
    .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
```

### Customization B: Extract custom domain claims (e.g., tenant ID)

For multi-tenant services, read custom claims from the `Jwt` principal, or build a custom `Converter<Jwt, AbstractAuthenticationToken>`:

```java
public class SecurityUtils {
    public static String getCurrentUserTenantId() {
        Jwt jwt = (Jwt) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
        return jwt.getClaimAsString("tenant_id");
    }
}
```

In controllers, `@AuthenticationPrincipal Jwt jwt` is a cleaner alternative.

### Customization C: Custom error responses (invalid/expired tokens)

Return a clean JSON body instead of the default `WWW-Authenticate` response. The cleanest way is a custom `AuthenticationEntryPoint` on the resource server (a plain `exceptionHandling` entry point alone may not cover bearer-token failures):

```java
.oauth2ResourceServer(oauth2 -> oauth2
    .jwt(Customizer.withDefaults())
    .authenticationEntryPoint((request, response, ex) -> {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.getWriter().write("{\"error\":\"Unauthorized\",\"message\":\"Invalid or expired token\"}");
    }))
```

Don't echo `ex.getMessage()` into hand-built JSON. It leaks internal details and can break the JSON or allow injection. Use a fixed message or an `ObjectMapper`.

Also add `.accessDeniedHandler(...)` for 403 responses.

## 4. Extra points for interviews

- **Method-level security:** `@EnableMethodSecurity` with `@PreAuthorize("hasRole('ADMIN')")`.
- **Token lifecycle:** Use short-lived access tokens plus refresh tokens. Keep sensitive data out of the payload, because a JWT is signed, not encrypted.
- **Validation:** Check `iss`, `aud`, and `exp`, e.g. a custom `OAuth2TokenValidator` on the `JwtDecoder`.
- **Service-to-service calls:** Propagate the token (e.g., a Feign/`WebClient` interceptor) or use client-credentials tokens.
- **Gateway:** Validate at the API Gateway, and still validate in each service (zero trust).
- **Revocation:** Stateless tokens can't be revoked directly. Use short expiry, a blacklist, or token introspection.
- **Transport:** Always use HTTPS.

## Best interview answer

We used stateless JWT authentication. An Auth Service issues signed tokens, and each microservice is an OAuth2 Resource Server that validates the signature, issuer, and expiry on every request. We customized it with a `JwtAuthenticationConverter` to map our `roles` claim to `ROLE_` authorities, extracted claims like `tenant_id` from the `Jwt` principal, and added custom 401/403 JSON handlers. Sessions are stateless, endpoints are protected by role-based rules, and tokens are short-lived with refresh tokens.

---

# Q) Circuit breaker pattern: why do you use it, and how did you implement it in your project?

The Circuit Breaker is a fault-tolerance pattern that stops an application from repeatedly calling a failing or slow downstream service.

Example architecture: **Order Service** (Spring Boot) -> **Circuit Breaker** (Resilience4j) -> **Payment Service** (downstream).

If the Payment Service becomes slow (say 10 seconds per call), an Order Service without a circuit breaker keeps sending requests, can exhaust its request threads, and the failure spreads. With a circuit breaker, it detects the repeated failures and temporarily stops calling the Payment Service.

## 1. Why do we use it?

- **Prevent cascading failures:** a failing Payment Service should not bring down the Order Service.
- **Avoid wasting resources:** stop calling a service that is already failing.
- **Improve response time:** fail fast instead of waiting for repeated timeouts.
- **Controlled recovery:** periodically check whether the downstream service has recovered.
- **Resilience:** return a meaningful response or fallback when possible.

A circuit breaker does not fix the downstream service. It limits the impact of its failure on the caller.

## 2. States

| State | Behavior | Transition |
|---|---|---|
| `CLOSED` | Requests flow through. Failures and slow calls are monitored. | Opens when the failure/slow-call threshold is exceeded. |
| `OPEN` | Calls are rejected immediately (`CallNotPermittedException`); the fallback may run. | Moves to `HALF_OPEN` after the wait duration. |
| `HALF_OPEN` | A limited number of trial calls are allowed. | Closes if they succeed; reopens if failures exceed the threshold. |

Example: with a 50% failure-rate threshold and a minimum of 10 calls, once 10 calls are recorded and 5 or more failed, the circuit can open. Exact behavior depends on configuration.

## 3. Implementation in Spring Boot (Resilience4j)

Resilience4j provides circuit breakers, retries, rate limiters, bulkheads, and time limiters.

**Step 1: Dependencies**

```xml
<dependency>
    <groupId>io.github.resilience4j</groupId>
    <artifactId>resilience4j-spring-boot3</artifactId>
    <version>${resilience4j.version}</version>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-aop</artifactId>
</dependency>
```

Use a Resilience4j version compatible with your Spring Boot version.

**Step 2: `application.yml`**

```yaml
resilience4j:
  circuitbreaker:
    instances:
      paymentService:
        slidingWindowType: COUNT_BASED
        slidingWindowSize: 10
        minimumNumberOfCalls: 10
        failureRateThreshold: 50
        waitDurationInOpenState: 10s
        permittedNumberOfCallsInHalfOpenState: 3
        automaticTransitionFromOpenToHalfOpenEnabled: true
```

| Property | Meaning |
|---|---|
| `slidingWindowSize: 10` | Evaluate the last 10 recorded calls |
| `minimumNumberOfCalls: 10` | Wait for at least 10 calls before calculating the failure rate |
| `failureRateThreshold: 50` | Open the circuit when the failure rate reaches 50% |
| `waitDurationInOpenState: 10s` | Stay open for 10 seconds before recovery testing |
| `permittedNumberOfCallsInHalfOpenState: 3` | Allow up to 3 trial calls in half-open state |

These are example values, not production defaults. Tune them to your traffic, latency, and SLOs. Slow calls can also trip the breaker via `slowCallDurationThreshold` and `slowCallRateThreshold`.

**Step 3: Service**

```java
@Service
public class OrderService {

    private final PaymentClient paymentClient;

    public OrderService(PaymentClient paymentClient) {
        this.paymentClient = paymentClient;
    }

    @CircuitBreaker(name = "paymentService", fallbackMethod = "paymentFallback")
    public PaymentResponse processPayment(PaymentRequest request) {
        return paymentClient.processPayment(request);
    }

    public PaymentResponse paymentFallback(PaymentRequest request, Throwable exception) {
        return new PaymentResponse(
                request.orderId(),
                "PENDING",
                "Payment service temporarily unavailable");
    }
}
```

`PaymentClient`, `PaymentRequest`, and `PaymentResponse` are application-specific classes. The example assumes `request.orderId()` exists.

How it works:

1. The Order Service calls `processPayment()`.
2. Resilience4j records the outcome of each call.
3. If the circuit is open, the downstream call is blocked.
4. The fallback returns a controlled response.
5. When recovery testing succeeds, normal calls resume.

The fallback must have the same return type and parameters as the original method, plus an optional trailing exception parameter. Resilience4j uses AOP, so calling the annotated method from within the same class bypasses the proxy and the circuit breaker.

**Payment-system caveat:** A fallback is not proof that the payment succeeded or failed. A timeout can happen after the provider has already processed the payment. Return a pending/unknown status, use an idempotency key, and reconcile the transaction before retrying or declaring a final outcome.

## 4. Extra points for interviews

- **Combine with other patterns:** `TimeLimiter` (timeouts), `Retry` (with backoff and only for idempotent calls), and `Bulkhead` (isolation). Order: Retry(CircuitBreaker(RateLimiter(TimeLimiter(Bulkhead(call))))).
- **Exceptions:** use `recordExceptions` and `ignoreExceptions` so business errors (e.g., 4xx validation) don't count as failures.
- **Monitoring:** expose state through Actuator (`/actuator/circuitbreakers`) and Micrometer/Prometheus metrics, and alert on open circuits.
- **Alternatives:** Spring Cloud Circuit Breaker abstraction; Hystrix is deprecated and in maintenance mode.
- **Fallback options:** cached data, default value, a queue for later processing, or a clear error.

## Best interview answer

We used a circuit breaker on calls from the Order Service to the Payment Service so that a slow or failing downstream service couldn't exhaust our threads or cascade failures. We implemented it with Resilience4j's `@CircuitBreaker`, configured with a sliding window, a failure-rate threshold, and a wait duration for the open state. In `CLOSED` state calls go through, in `OPEN` state they fail fast to a fallback, and in `HALF_OPEN` a few trial calls decide whether to close again. For payments the fallback returned a `PENDING` status backed by idempotency keys and reconciliation, and we monitored circuit state via Actuator metrics.