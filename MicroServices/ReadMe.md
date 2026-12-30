
employees.stream().collect(Collectors.groupingBy(Employee::getDepartment, Collectors.maxBy(Comparator.comparing(Employee::getSalary))))
	.forEach((dept, names) -> System.out.println(" Dept is " + dept + " " + list.stream().forEach(System.out::println))
	
	can you add the below data to MicroservicesPatterns.md, how to mention the order of bulk ahead and circuit breaker for an order sevice, i want circuit breaker as first or priority
Yes. In your Order Service, you can configure the Circuit Breaker to execute first, followed by the Bulkhead, using Resilience4j's aspect order configuration.
However, remember that higher aspect-order values have higher priority in Resilience4j.
1.
Configure Circuit Breaker as first priority
resilience4j:
  circuitbreaker:
    circuit-breaker-aspect-order: 2
    instances:
      paymentService:
        slidingWindowSize: 10
        failureRateThreshold: 50
        waitDurationInOpenState: 10s
  bulkhead:
    bulkhead-aspect-order: 1
    instances:
      paymentService:
        maxConcurrentCalls: 5
        maxWaitDuration: 0
Here:
Circuit Breaker aspect order = 2 (higher priority)
Bulkhead aspect order = 1 (lower priority)
2.
Order Service implementation
@Service
public class OrderService {
 @CircuitBreaker(name = "paymentService", fallbackMethod = "fallback")
    @Bulkhead(name = "paymentService", type = Bulkhead.Type.SEMAPHORE)
    public PaymentResponse processPayment(Order order) {
        return paymentClient.processPayment(order);
    }
 public PaymentResponse fallback(Order order, Throwable ex) {
        return new PaymentResponse("PAYMENT_PENDING");
    }
}
3.
Execution flow
Order Service — processPayment()
1.
Circuit Breaker (outermost)
Checks whether the circuit is OPEN or CLOSED
OPEN
Fallback
Skip Bulkhead and API
CLOSED / Trial permitted
2.
Bulkhead
Check available permits
Payment Service API
4.
Important interview consideration
Circuit Breaker first means the Bulkhead is not entered when the circuit is open.
However, Bulkhead rejection exceptions may be counted as Circuit Breaker failures because the Circuit Breaker is the outermost decorator. You may want to configure ignoreExceptions or a custom failure predicate to avoid opening the circuit because of local concurrency limits.
Also, if the Bulkhead is outermost instead, requests can consume Bulkhead capacity before the Circuit Breaker rejects them.
Interview-ready answer
"In our Order Service, we use Resilience4j Circuit Breaker and Bulkhead for Payment Service calls. We configure Circuit Breaker as the outermost aspect using a higher aspect-order value. This ensures that when the circuit is open, requests are rejected immediately without entering the Bulkhead. If the circuit permits the request, the Bulkhead checks concurrency limits before invoking the Payment Service."
One more important point: This aspect ordering applies when the call goes through the Spring AOP proxy. Self-invocation within the same Spring bean will bypass these annotations.
