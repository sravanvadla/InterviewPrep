# 🧭 System Design Interview Prep: Availability

---

## 1. What is Availability?

> **Availability** = the probability that a system is operational and accessible at a given point in time.

```
Availability = Uptime / (Uptime + Downtime)
```

**Measured in "nines":**

| Availability | Nickname     | Downtime / Year     |
|--------------|--------------|----------------------|
| 99%          | Two nines    | ~3.65 days           |
| 99.9%        | Three nines  | ~8.76 hours          |
| 99.99%       | Four nines   | ~52.56 minutes       |
| 99.999%      | Five nines   | ~5.26 minutes        |

> ⚠️ **More nines = exponentially more architectural complexity and cost.**

---

## 2. Availability vs Reliability ⭐ (Key Interview Distinction)

| Concept | Question it Answers | Nature |
|---|---|---|
| **Availability** | "Is the system up and responding?" | Binary (Yes/No) |
| **Reliability** | "Does the system perform correctly, without errors?" | Correctness / data integrity |

> 💡 **A reliable system is usually highly available, but a highly available system isn't necessarily perfectly reliable.**

### 🔹 Flow: Payment Gateway Failure (Available but NOT Reliable)

```
 User clicks "Pay $50"
        │
        ▼
 Server A: Step 1 - Deduct $50 from User  ✅ DONE
        │
        ▼
 Server A: Step 2 - Credit Merchant       ⏳ IN PROGRESS
        │
        ▼
 💥 Server A CRASHES (before Step 2 completes)
        │
        ▼
 Load Balancer reroutes new traffic ──► Server B (site stays UP = AVAILABLE)
        │
        ▼
 BUT: User's $50 is deducted, merchant never got paid
        │
        ▼
 ❌ Data is now inconsistent = NOT RELIABLE
```

**Fix:** idempotency keys, message queues (durable steps), and the **Saga pattern** (compensating rollback/refund).

### 🔹 Two Failure Types to Protect Against

- **Hardware failures** — disk crashes, power outages, NIC failures.
- **Software failures** — bugs, memory leaks, OS crashes, deadlocks, retry storms, null pointer exceptions, infinite loops/CPU spin.
  - ⚠️ Since all redundant servers often run the *same* code, a single bad software bug can crash the **entire fleet simultaneously** — unlike hardware failures which only hit one box.
  - Mitigated by: **canary deployments** (release bugs to 1% of users first) + **circuit breakers** (cut off a failing dependency before it crashes everything).

---

## 3. Core Problem: Single Point of Failure (SPOF)

> 🧠 **Philosophy shift:** Stop trying to *prevent* failure. Instead, **assume failure is inevitable** and design to *detect* and *gracefully recover* from it.

```
   ❌ Old Philosophy                     ✅ New Philosophy
 ┌───────────────────┐               ┌──────────────────────────┐
 │  Single Server     │               │  Distributed, Redundant   │
 │  (SPOF)            │   ────────►  │  Fault-Tolerant System     │
 │  Fails = Total      │               │  One node fails = no      │
 │  Outage            │               │  visible impact            │
 └───────────────────┘               └──────────────────────────┘
      "Prevent Failure"                    "Manage Failure"
```

---

## 4. Foundational High-Availability Patterns

1. **Redundancy** — duplicate critical components (easy for stateless components, hard for stateful ones).
2. **Active-Passive** — one active node serves traffic; passive stands by idle, promoted on failure.
3. **Active-Active** — all nodes serve traffic simultaneously via a load balancer.
4. **Failover** — automated switch to backup (detect → arbitrate/quorum → promote).
5. **Stateless architecture** — any instance can serve any request; state externalized to DB/cache.
6. **Graceful degradation** — keep core functionality alive even if a non-critical part fails.
7. **Data replication** — continuously sync data across nodes; introduces **replication lag**.
8. **Geographic distribution (multi-region/multi-AZ)** — protects against regional disasters.
9. **Health checks & heartbeats** — automated pulse checks to detect and auto-replace unhealthy nodes.
10. **Circuit breakers** — stop retry storms / cascading failures by failing fast.
11. **Queue-based load leveling** — buffer traffic spikes (Kafka/RabbitMQ/SQS).

### 🔹 Active-Passive vs Active-Active (Flow Comparison)

```
ACTIVE-PASSIVE ("Hot Standby")
──────────────────────────────
 Traffic ──► [ Active Node A ] (100% traffic)
                   │
                   │  (silently replicating data)
                   ▼
             [ Passive Node B ] (idle, standby)

   Node A fails:
 Traffic ──X  [ Active Node A ] 💥
                   │
                   ▼ (detect + promote — small delay)
 Traffic ──────────────────────► [ Node B promoted to ACTIVE ]


ACTIVE-ACTIVE ("Load Sharing")
──────────────────────────────
 Traffic ──► [ Load Balancer ]
                 │        │
                 ▼        ▼
            [ Node A ] [ Node B ]   (both serving live traffic NOW)

   Node A fails:
 Traffic ──► [ Load Balancer ]
                 │        │
                 X        ▼
            [ Node A ]💥 [ Node B ] ── absorbs 100% instantly (zero downtime)
```

| | Active-Passive | Active-Active |
|---|---|---|
| Failover speed | Small delay (detect + promote) | Instant (already warmed up) |
| Resource usage | Wasteful (passive sits idle) | Efficient (all nodes used) |
| Complexity | Simpler | Harder (concurrent consistency) |

### 🔹 Failover Mechanics (Generic Flow)

```
   Heartbeat monitoring
        │
        ▼
 Is Active Node healthy? ──Yes──► keep routing traffic
        │
        No
        ▼
 Quorum/Arbitration (avoid split-brain: "who gets to be active?")
        │
        ▼
 Promote standby/replica → new Active
        │
        ▼
 Update routing (Load Balancer / DNS) to point to new Active
```

---

## 5. Building Blocks

| Block | Purpose | Needs Multiple Backends? |
|---|---|---|
| **Load Balancer** | Distributes traffic across multiple servers, removes unhealthy ones via health checks | ✅ Yes — pointless with only 1 server |
| **Reverse Proxy** | Security, caching, SSL termination, hides backend IPs | ❌ No — useful even with 1 server |
| **Clustering** | Groups nodes into one coordinated logical system (heartbeats, auto leader-election, self-healing) | ✅ Yes |
| **CDN** | Caches static content globally; serves cached content during origin outages | ✅ Yes (edge nodes) |

> 📝 **Every Load Balancer is a Reverse Proxy, but not every Reverse Proxy is a Load Balancer.**

### 🔹 Clustering Flow (Self-Healing Database Example)

```
        ┌───────────────────────────────────────────┐
        │              DATABASE CLUSTER               │
        │                                             │
        │   [Node A: PRIMARY] ⇄ [Node B] ⇄ [Node C]    │
        │        (heartbeats exchanged continuously)   │
        └───────────────────────────────────────────┘
                        │
                        ▼
              Node A CRASHES 💥
                        │
                        ▼
      B and C detect missed heartbeats from A
                        │
                        ▼
          Internal election: B and C "vote"
                        │
                        ▼
        Node B is auto-promoted to new PRIMARY
                        │
                        ▼
     Application keeps writing — now to Node B
     (no manual intervention needed)
```

---

## 6. Redundancy vs Replication

| | Redundancy | Replication |
|---|---|---|
| Definition | General strategy: having backup/interchangeable components | Specific technique: continuously copying & syncing **data** |
| Applies to | Anything (stateless servers, power supplies, NICs) | Stateful components (databases, files) |
| Difficulty | Easy — just clone configuration | Hard — must solve consistency, lag, conflicts |
| Key risk | None really | **Replication lag** → stale reads (eventual consistency) |

> 💡 **Replication is *how* you achieve Redundancy specifically for data.**

```
STATELESS REDUNDANCY (Easy)
 Server A (clone) ──► Server B (clone) ──► Server C (clone)
 No sync needed — they hold no unique data.

STATEFUL REPLICATION (Hard)
 Primary Node A ──(continuous data sync)──► Replica Node B
        │                                         │
     New write                              Replica might lag
        │                                   a few ms behind
        ▼                                         ▼
  Data updated                     User reads STALE data if routed
  instantly on A                   to B before sync completes
```

---

## 7. Fault Tolerance vs Distributed Systems

| Concept | Role | Analogy |
|---|---|---|
| **Distributed System** | The **structure** — components spread across machines/locations acting as one logical system | Having two kidneys |
| **Fault Tolerance** | The **behavior** — system keeps working correctly when a component fails | Body auto-shifting all filtering to the healthy kidney |

> 🧠 **Fault Tolerance = maintaining both Availability AND Reliability during a failure.**

```
 "Dumb" Failover (Availability ONLY)
 ────────────────────────────────────
 Server A crashes mid-transaction
        │
        ▼
 Load Balancer switches to Server B  (site stays UP ✅)
        │
        ▼
 Transaction data is lost/corrupted  (❌ NOT reliable)


 "True" Fault Tolerance (Availability + Reliability)
 ────────────────────────────────────────────────────
 Server A crashes mid-transaction (step logged in journal)
        │
        ▼
 Load Balancer switches to Server B  (site stays UP ✅)
        │
        ▼
 Server B reads transaction journal → completes OR rolls back
 the incomplete step                  (✅ data stays correct)
```

---

## 8. Global / Multi-Region Failover Scenario (Classic Trick Question)

**Scenario:** Active region (`us-east-1`) is completely network-isolated. Must fail over to passive region (`eu-west-1`).

```
            ┌───────────────────────────┐
  Clients ─►│   Global Traffic Manager   │  (DNS-based GSLB, e.g. Route 53)
            └───────────────────────────┘
                 │                 │
                 ▼                 ▼
         [ us-east-1 ACTIVE ]  [ eu-west-1 PASSIVE ]
                 │
                 X  (network outage — isolated)
                 │
                 ▼
     GTM health check fails for us-east-1
                 │
                 ▼
     DNS record updated → points to eu-west-1
                 │
                 ▼
     Clients re-resolve DNS (delay = TTL) ──► traffic shifts to eu-west-1
```

- **Key metrics:**
  - **RTO** (Recovery Time Objective) — how long the switch takes.
  - **RPO** (Recovery Point Objective) — how much data loss is acceptable.
- ⚠️ **Biggest risk: data inconsistency / split-brain.** If `us-east-1` comes back online while `eu-west-1` is already active and accepting writes, both regions diverge. Must use a **controlled, deliberate promotion + reconciliation plan**.

### 🔹 Problem A: DNS Propagation Delay (hurts RTO)

Why: DNS caching/TTL means some clients keep hitting the dead region.

| Solution | How it helps |
|---|---|
| **Anycast routing** | Same IP advertised from multiple regions at the network (BGP) layer — failover bypasses DNS entirely (e.g., Cloudflare, AWS Global Accelerator) |
| **Low TTL strategy** | Short TTLs force frequent re-resolution (trade-off: more DNS load) |
| **GSLB with health checks** | DNS layer stops serving dead region's IP as soon as health checks fail |
| **Client-side failover logic** | Client/SDK retries a secondary IP without a fresh DNS lookup |

### 🔹 Problem B: State Management / Lost In-Flight Transactions (hurts RPO)

| Solution | How it helps |
|---|---|
| **Multi-region active-active DB replication (sync)** | Guarantees consistency (e.g., Google Spanner, CockroachDB, Aurora Global DB) — adds cross-region latency |
| **Change Data Capture / log shipping (async)** | Near real-time replication with lower latency (e.g., Debezium, AWS DMS, Kafka Connect) |
| **Externalized session management** | Distributed/replicated cache (Redis Active-Active, DynamoDB Global Tables) preserves sessions/carts across regions |
| **Saga pattern** | Breaks transactions into trackable steps with compensating rollback actions |

---

## 9. CAP Theorem (Formalizes Consistency vs Availability)

> You cannot have perfect **C**onsistency, **A**vailability, and **P**artition tolerance all at once. Since network partitions are unavoidable in real systems, the real choice during a partition is: **Consistency vs Availability.**

```
                 ┌───────────────┐
                 │  Consistency   │
                 │      (C)       │
                 └───────┬────────┘
                         │
              Pick 2 of 3 during a partition
                         │
        ┌────────────────┴────────────────┐
        │                                 │
┌───────▼────────┐               ┌────────▼───────┐
│  Availability   │               │   Partition     │
│      (A)        │◄─────────────►│  Tolerance (P)  │
└─────────────────┘   mandatory   └────────────────┘
                     in real networks
```

| Choice | Behavior During Partition | Example |
|---|---|---|
| **CP** (Consistency over Availability) | Reject/fail requests rather than risk wrong data | Banking system refuses a withdrawal if it can't confirm balance across regions — better briefly unavailable than wrong |
| **AP** (Availability over Consistency) | Keep serving requests with potentially stale/divergent data, reconcile later | Multi-region system keeps accepting requests via eventually-consistent replicas instead of going down |

> 🔗 **Maps back to Section 2:** Consistency ≈ Reliability concern; Availability ≈ Availability concern. CAP is the formal, distributed-systems version of "reliable vs available."

---

## 10. Design Pitfalls & Trade-offs

- 💰 Higher "nines" = **exponentially** higher cost and complexity (e.g., multi-region active-active).
- 🚨 **Biggest pitfall: not testing failover.** Use chaos engineering / DR drills to validate automated recovery actually works.
- ⚖️ Consistency vs Availability trade-off is unavoidable in distributed systems (CAP theorem).
- 📈 Operational overhead increases significantly (monitoring, alerting, on-call) with HA architectures.
- 🔍 Don't overlook secondary SPOFs: the **DNS provider**, the **load balancer itself**, or the **failover mechanism** can themselves become single points of failure.

---

## 11. Related Concurrency Pattern (Atomicity ↔ Reliability)

- `ConcurrentHashMap` disallows `null` values because a non-atomic "check-then-act" (`get()` then `containsKey()`) is unsafe under concurrent modification — another thread can mutate the map between the two calls, creating ambiguous state.
- By banning nulls: `map.get(key) == null` has exactly **one** meaning — "no mapping exists."
- **Golden rule:** replace `if (map.get(x) == null) map.put(x, y)` with atomic `putIfAbsent()` / `computeIfAbsent()`.
- 🔗 Same underlying principle as safe failover/state-promotion logic: **avoid relying on multiple non-atomic checks to determine system state.**

---

## 12. Simple Explanation (For a Junior Dev)

```
 🍦 ONE ice cream machine (SPOF)
     Machine breaks → entire shop shuts down

 🍦🍦 TWO machines — Active-Passive
     Machine 1 runs, Machine 2 idle (standby)
     Machine 1 breaks → flip switch → Machine 2 takes over (few seconds lost)

 🍦🍦 TWO machines — Active-Active
     Both machines serving customers right now
     Machine 1 breaks → Machine 2 already running → zero downtime
```

> **Availability = staying in business even when something breaks — not hoping it never will.**

---

## 13. ⭐ Key Takeaways for Interviews

- Clearly distinguish **Availability (uptime)** vs **Reliability (correctness)** — and give the payment gateway example.
- Explain how **Redundancy enables Fault Tolerance**, and **Replication is the mechanism for stateful Redundancy**.
- Know **Active-Passive vs Active-Active** trade-offs cold.
- Be able to draw the **multi-region failover flow**: GTM health check → DNS update → client re-resolution, plus the **split-brain risk**.
- Connect everything to the **CAP theorem** — the formal articulation of the Consistency/Availability trade-off during a network partition.
- Always mention **RTO/RPO** when discussing disaster recovery design.
