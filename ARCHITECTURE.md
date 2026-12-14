# MeterFlow — Software Architecture & Design Documentation

**Course:** CSE 444 — Software Architecture and Design Patterns  
**Student Name:** Md. Bulbul Hasan  
**Student ID:** 0242310005101106  
**Project:** Project 2 — MeterFlow (Usage-Based Billing Engine)  

---

## 1. C4 Architecture Diagrams

### 1.1 System Context Diagram (Level 1)
```mermaid
flowchart LR
    SaaS["SaaS / API Product\n(External Client System)"]
    Admin["Billing Admin / Operator"]
    Customer["End Customer"]
    MeterFlow["MeterFlow Billing Engine\n(Spring Boot 4 / Spring Modulith)"]
    DB[("PostgreSQL 17\nRelational Database")]

    SaaS -- "POST /api/usage\n(Metered Events + Idempotency Key)" --> MeterFlow
    Admin -- "Create Plans, Simulate Pricing,\nIssue Invoices, Record Payments" --> MeterFlow
    Customer -- "Receives Invoices & Notifications" --> MeterFlow
    MeterFlow -- "ACID Persistence & Outbox Events" --> DB
```

### 1.2 Container & Module Diagram (Level 2 & Level 3)
```mermaid
flowchart TB
    subgraph SpringBoot["MeterFlow Application (Java 21 + Spring Boot 4.0.0 + Spring Modulith 2.0.0)"]
        CAT["catalogue\n(Plan Versioning, PricingEngine,\nChargeStrategy Implementations)"]
        SUB["subscriptions\n(Subscription Lifecycle State Machine)"]
        MET["metering\n(Idempotent UsageEvent Ingestion\n& Quantity Aggregation)"]
        INV["invoicing\n(Invoice Lifecycle State Machine)"]
        PAY["payments\n(Idempotent Payment Processing)"]
        NOT["notifications\n(Notification Audit Log)"]
        SHR["shared\n(Precision Money Value Object)"]
    end

    PG[("PostgreSQL 17\n(plans, subscriptions, usage_events,\ninvoices, payments, notification_logs,\nevent_publication)")]

    CAT --> SHR
    INV --> SHR
    PAY --> SHR
    CAT --> PG
    SUB --> PG
    MET --> PG
    INV --> PG
    PAY --> PG
    NOT --> PG
```

---

## 2. Architecture Decision Records (ADRs)

### ADR-001: Modular Monolith with Spring Modulith over Microservices
- **Status:** Accepted
- **Context:** MeterFlow spans six bounded contexts (`catalogue`, `subscriptions`, `metering`, `invoicing`, `payments`, `notifications`) and must run reliably on a single developer workstation within a tight delivery schedule without distributed infrastructure overhead.
- **Decision:** Structure the system as a single deployable **Spring Modulith** application with strict package-level module boundaries enforced via `ModulithArchitectureTest` (`ApplicationModules.of(MeterFlowApplication.class).verify()`).
- **Consequences:**
  - *Positive:* Zero network latency between modules, single-database ACID transactions, automated architectural boundary verification on every `mvn test` run, and clean extractability into microservices later.
  - *Negative:* All modules share the same JVM memory and connection pool; heavy batch workloads must be isolated via background scheduling or chunking.

### ADR-002: Database-Enforced Idempotency Keys for Metering and Payments
- **Status:** Accepted
- **Context:** Network retries from API producers or payment gateways can cause duplicate usage events or duplicate payment charges, violating billing accuracy requirements.
- **Decision:** Enforce unique database constraints (`@Column(nullable = false, unique = true)`) on `idempotencyKey` in both `UsageEvent` (`usage_events`) and `Payment` (`payments`), paired with pre-insert existence checks returning `HTTP 409 Conflict`.
- **Consequences:**
  - *Positive:* Guarantees **exactly-once** event ingestion and payment recording even under concurrent retries or application restarts.
  - *Negative:* Requires clients to generate deterministic idempotency keys per logical event/payment and increases index storage slightly.

### ADR-003: Strategy & Composite Pricing Engine for Plan Extensibility
- **Status:** Accepted
- **Context:** SaaS billing requires diverse pricing models (`FLAT_FEE`, `PER_UNIT`, `PACKAGE`) along with free allowances and minimum commitments, and new pricing rules must be added without modifying existing calculation code.
- **Decision:** Implement the **Strategy Pattern** via the `ChargeStrategy` interface (`FlatFeeStrategy`, `PerUnitStrategy`, `PackageStrategy`) auto-wired into `PricingEngine`, which composes free allowance deduction, strategy evaluation, and minimum commitment floor comparison (`usageCost.max(minCommit)`), alongside automatic plan versioning (`v1, v2, ...`) per plan `code`.
- **Consequences:**
  - *Positive:* Satisfies the Open/Closed Principle—adding a new charge model (e.g., tiered/volume pricing) requires only adding a new `@Component` implementing `ChargeStrategy`. Historical plans remain immutable via versioning.
  - *Negative:* Increases the number of small strategy classes in the `catalogue` package.

### ADR-004: Precision `BigDecimal` Money Value Object & Domain State Machines
- **Status:** Accepted
- **Context:** Floating-point arithmetic (`double`/`float`) introduces rounding drift in financial ledgers, while unvalidated status updates allow illegal transitions (e.g., voiding a paid invoice or succeeding a failed payment).
- **Decision:** Encapsulate monetary amounts in an `@Embeddable` `Money` value object backed by `BigDecimal` (`precision = 19, scale = 4, RoundingMode.HALF_UP`) with explicit `Currency` (`BDT`, `USD`), and enforce lifecycle transitions inside domain entity methods (`Subscription`, `Invoice`, `Payment`).
- **Consequences:**
  - *Positive:* Eliminates currency mismatch bugs and floating-point inaccuracies; prevents invalid domain states at runtime via `IllegalStateException`.
  - *Negative:* Requires `@AttributeOverrides` when embedding `Money` inside JPA entities.
  ---

## 3. Mini-ATAM Quality Attribute Analysis

### 3.1 Quality Attribute Utility Tree
| Quality Attribute | Refinement | Scenario & Stimulus | Architectural Mechanism | Priority |
| :--- | :--- | :--- | :--- | :--- |
| **Accuracy & Integrity** | Exactly-Once Billing | Producer retries a network request with the same `idempotencyKey`; duplicate event is rejected (`HTTP 409`) without double-charging. | Database `UNIQUE` constraint + repository lookup in `metering` and `payments` | High |
| **Accuracy & Integrity** | Monetary Precision | Rating usage and summing invoices across `BDT`/`USD` avoids floating-point rounding drift. | Immutable `@Embeddable` `Money` value object (`BigDecimal`, scale 4, `HALF_UP`) | High |
| **Modifiability** | Pricing Extensibility | Operator introduces a new charge model (e.g., tiered pricing) without editing existing pricing classes. | `ChargeStrategy` interface + Spring list injection in `PricingEngine` | High |
| **Modifiability** | Architectural Modularity | Developer adds a feature in one module without creating cyclic or illegal cross-module dependencies. | Spring Modulith boundaries verified via `ModulithArchitectureTest` | Medium |
| **Auditability** | Lifecycle Traceability | Operator inspects subscription, invoice, payment, and notification history in PostgreSQL. | Explicit state transition guards + `NotificationLog` audit table | Medium |

### 3.2 Sensitivity Points & Architectural Trade-Offs
- **Trade-Off 1 (Synchronous Database Checks vs. Ingestion Throughput):** Checking `existsByIdempotencyKey` and writing directly to PostgreSQL ensures strict consistency and simple local deployment without a message broker, at the cost of higher write latency under extreme burst loads compared to an asynchronous Kafka consumer.
- **Trade-Off 2 (Plan Versioning vs. Storage Growth):** Creating a new `Plan` row (`version + 1`) on updates preserves historical billing accuracy for active subscriptions, trading minor table growth for deterministic auditability.
- **Trade-Off 3 (Modular Monolith vs. Independent Scaling):** Spring Modulith keeps deployment simple on a single JVM and database while enforcing clean package boundaries, trading independent horizontal scaling of `metering` from `invoicing`.

---

## 4. Design Pattern Justification Table

| Pattern | Module & Classes | Problem Solved | Architectural Benefit |
| :--- | :--- | :--- | :--- |
| **Strategy** | `catalogue`: `ChargeStrategy`, `FlatFeeStrategy`, `PerUnitStrategy`, `PackageStrategy` | Eliminates complex conditional (`if/else`) blocks for different billing models. | Enables adding new pricing strategies by registering a new Spring `@Component` without modifying `PricingEngine`. |
| **Composite / Pipeline** | `catalogue`: `PricingEngine` | Combines free allowance deduction, strategy-based usage rating, and minimum commitment floor into a single rating flow. | Centralizes multi-step rating rules consistently across live simulations and invoice calculations. |
| **State (Domain State Machine)** | `subscriptions`: `Subscription`<br>`invoicing`: `Invoice`<br>`payments`: `Payment` | Prevents invalid lifecycle transitions (e.g., activating a `CANCELLED` subscription or voiding a `PAID` invoice). | Encapsulates valid transition rules directly inside domain entities and throws `IllegalStateException` on invalid operations. |
| **Value Object** | `shared`: `Money`, `Money.Currency` | Prevents primitive obsession (`double`), rounding errors, and accidental addition of mismatched currencies (`BDT` vs. `USD`). | Provides immutable, currency-safe arithmetic (`add`, `subtract`, `multiply`, `max`) across `catalogue`, `invoicing`, and `payments`. |
| **Repository** | `PlanRepository`, `SubscriptionRepository`, `UsageEventRepository`, `InvoiceRepository`, `PaymentRepository`, `NotificationLogRepository` | Decouples domain entities and REST controllers from SQL/JPA persistence details. | Cleanly isolates data access per Spring Modulith module. |

---

## 5. Verification & Evidence Report

### 5.1 Spring Modulith Architecture Verification
Running `mvn test` executes `ModulithArchitectureTest#verifiesModularStructure`, verifying package encapsulation and acyclic dependencies across all six modules (`catalogue`, `subscriptions`, `metering`, `invoicing`, `payments`, `notifications`):
- **Result:** `Tests run: 1, Failures: 0, Errors: 0, Skipped: 0` (`BUILD SUCCESS`)

### 5.2 PostgreSQL 17 Schema & End-to-End Flow Verification
Verified against local PostgreSQL 17.12 (`jdbc:postgresql://localhost:5432/meterflow`):
1. **Schema Verification (`\dt`):** Confirmed creation of all 7 tables (`plans`, `subscriptions`, `usage_events`, `invoices`, `payments`, `notification_logs`, `event_publication`) owned by `meterflow`.
2. **End-to-End Billing Flow Executed:**
   - Created `PRO_API` plan (`PER_UNIT`, `unitPrice = 2.50`, `freeAllowance = 1000`, `minimumCommitment = 500`) and simulated `2500` units → `3750.0000 BDT`.
   - Created subscription for `cust-101` and transitioned status `TRIAL` → `ACTIVE`.
   - Ingested usage event `evt-001` (`2500` units of `api_calls`) and verified aggregated total (`2500`).
   - Created `DRAFT` invoice (`3750.0000 BDT`), transitioned `DRAFT` → `ISSUED`, recorded idempotent payment `pay-001` (`PENDING` → `SUCCEEDED`), and transitioned invoice `ISSUED` → `PAID`.
   - Recorded `EMAIL` notification audit log for `INVOICE_PAID`.

---

## 6. AI-Usage Log

AI assistance was used iteratively to scaffold boilerplate Spring Boot classes, structure documentation, and troubleshoot environment setup. Every generated artifact was compiled, tested, and verified locally. Below are concrete issues encountered during development and how they were resolved:

| # | Area | Issue / AI Limitation Encountered | Verification & Fix Applied |
| :--- | :--- | :--- | :--- |
| 1 | **Git Incremental History** | After creating initial placeholder files via PowerShell `New-Item`, the first `git commit` (`5215235`) recorded `0 insertions` because the files had not yet been saved in VS Code. | Inspected `git commit` output, populated and saved all 6 base files (`pom.xml`, `application.yml`, `Money.java`, `MeterFlowApplication.java`, `ModulithArchitectureTest.java`, `docker-compose.yml`), and amended the commit (`63a48a6`) before proceeding with module commits. |
| 2 | **Windows CLI Environment (`mvn` & `git`)** | Newly opened PowerShell terminals in VS Code did not inherit updated `Path` entries for Apache Maven (`C:\apache-maven-3.9.9\bin`) and Git, causing `CommandNotFoundException`. | Refreshed `$env:Path` dynamically from Machine and User environment variables in PowerShell and verified both `mvn test` and `git log --oneline`. |
| 3 | **PostgreSQL 17 Local Setup** | Interactive `psql -U postgres` password entry appeared unresponsive in VS Code's terminal, and a secondary terminal opened in `cmd.exe` failed on multi-line PowerShell `Invoke-RestMethod` commands. | Configured non-interactive authentication via `$env:PGPASSWORD` to provision the `meterflow` role and database, switched the test terminal explicitly to `powershell`, and executed single-line JSON payloads to verify all 6 REST controllers. |