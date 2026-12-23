## constructor injection over field injection (@Autowired on fields)

The preferred approach in modern Spring Boot applications is constructor injection over field injection (@Autowired on
fields). Since Spring Framework 4.3, if a class has only one constructor, you don't even need to add @Autowired.

Example
Constructor Injection (Recommended)

@Service
public class OrderService {

    private final PaymentService paymentService;
    private final NotificationService notificationService;

    public OrderService(PaymentService paymentService,
                        NotificationService notificationService) {
        this.paymentService = paymentService;
        this.notificationService = notificationService;
    }

}

Field Injection (Not Recommended)

@Service
public class OrderService {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private NotificationService notificationService;

}
Why Constructor Injection is Better

1. Enforces Mandatory Dependencies

If a dependency is required, the object cannot be created without it.

public OrderService(PaymentService paymentService) {
this.paymentService = paymentService;
}

If Spring cannot find PaymentService, the application fails immediately during startup.

With field injection:

@Autowired
private PaymentService paymentService;

the class itself does not clearly communicate that this dependency is mandatory.

2. Immutability

Dependencies can be declared final.

private final PaymentService paymentService;

Once injected, they cannot be modified accidentally.

Field injection cannot use final because Spring injects the value after object construction.

3. Easier Unit Testing

No Spring container is required.

Constructor injection:

PaymentService mock = Mockito.mock(PaymentService.class);

OrderService service = new OrderService(mock);

Field injection often requires:

Reflection
Spring Test Context
ReflectionTestUtils

which makes tests more complex.

4. Makes Dependencies Explicit

Looking at the constructor immediately tells you what the class depends on.

public OrderService(
PaymentService paymentService,
InventoryService inventoryService,
AuditService auditService) {

With field injection, dependencies are scattered across the class.

5. Prevents Circular Dependencies

Constructor injection detects circular dependencies during application startup.

Example:

A -> B
B -> A

Spring throws:

BeanCurrentlyInCreationException

Field injection may sometimes defer detection or encourage designs that hide such architectural problems.

6. Better IDE Support

IDEs can:

Generate constructors
Detect unused dependencies
Warn about too many constructor parameters (a design smell)

7. Cleaner Design

If a constructor has many parameters:

public UserService(
Repo repo,
Cache cache,
EmailService email,
Audit audit,
...
)

it signals the class may have too many responsibilities (violating the Single Responsibility Principle).

Field injection hides this design issue.

Performance

There is no meaningful runtime performance difference between constructor and field injection.

The choice is about:

maintainability
readability
testability
correctness
When is @Autowired Still Used?
Constructor Injection

Since Spring 4.3:

@Service
public class UserService {

    private final UserRepository repository;

    public UserService(UserRepository repository) {
        this.repository = repository;
    }

}

No @Autowired is needed if there is only one constructor.

If multiple constructors exist:

@Autowired
public UserService(UserRepository repository) {
this.repository = repository;
}
Setter Injection

Useful when the dependency is optional.

@Autowired
public void setNotificationService(NotificationService service) {
this.notificationService = service;
}
Field Injection

Generally discouraged, but still common in legacy code or test classes.

Interview Answer (1 minute)

Constructor injection is preferred because it makes dependencies explicit, allows fields to be final for immutability,
improves unit testing by allowing manual instantiation without Spring, and ensures mandatory dependencies are provided
when the object is created. It also exposes design issues like too many dependencies and detects circular dependencies
early during application startup. Field injection is convenient but hides dependencies, makes testing harder, and
prevents immutable objects, so constructor injection is considered the best practice in Spring Boot.