# MeterFlow — Usage-Based Billing Engine for SaaS and API Products

**Course:** CSE 444 — Software Architecture and Design Patterns  
**Student Name:** Md. Bulbul Hasan  
**Student ID:** 0242310005101106  
**Assigned Project:** Project 2 — MeterFlow  

---

## 1. Overview

**MeterFlow** is a modular usage-based billing engine designed for SaaS platforms and API products. It meters customer consumption events idempotently, rates usage through versioned pricing plans without modifying existing billing logic, manages subscription and invoice lifecycles via explicit domain state machines, processes idempotent payments, and records audit logs for customer notifications.

### Key Capabilities Implemented
- **Versioned Pricing Catalogue (`catalogue`):** Supports `FLAT_FEE`, `PER_UNIT`, and `PACKAGE` pricing models with free allowances, minimum commitments, automatic plan versioning (`v1, v2, ...`), and a usage cost simulator.
- **Subscription Lifecycle Management (`subscriptions`):** Enforces valid state transitions (`TRIAL` → `ACTIVE` → `PAUSED` / `PAST_DUE` / `CANCELLED`).
- **Idempotent Usage Metering (`metering`):** Prevents duplicate billing using unique `idempotencyKey` constraints and aggregates total consumption per subscription.
- **Invoice State Machine (`invoicing`):** Manages invoice transitions (`DRAFT` → `ISSUED` → `PAID` / `VOID`) using a precision `BigDecimal` `Money` value object (`BDT` and `USD`).
- **Idempotent Payment Processing (`payments`):** Tracks payment states (`PENDING` → `SUCCEEDED` / `FAILED` → `REFUNDED`) with idempotency guarantees.
- **Notification Audit Log (`notifications`):** Records outbound billing events (`EMAIL`, `WEBHOOK`, `SMS`) for traceability.

---

## 2. Tech Stack & Architecture

- **Language & Runtime:** Java 21
- **Framework:** Spring Boot 4.0.0 & Spring Modulith 2.0.0
- **Persistence:** Spring Data JPA / Hibernate 7 + PostgreSQL 17
- **Build Tool:** Apache Maven 3.9.9
- **Observability:** Spring Boot Actuator (`/actuator/health`, `/actuator/info`)

### Module Structure (`com.meterflow`)
```text
com.meterflow
├── MeterFlowApplication.java
├── shared/          # Precision Money value object & Currency enum (BDT, USD)
├── catalogue/       # Versioned Plans, ChargeStrategy implementations, PricingEngine
├── subscriptions/   # Subscription lifecycle entity & state transitions
├── metering/        # Idempotent UsageEvent ingestion & aggregation queries
├── invoicing/       # Invoice lifecycle entity & state transitions
├── payments/        # Idempotent Payment entity & lifecycle transitions
└── notifications/   # NotificationLog entity & audit controller
```

---

## 3. Setup & Running Locally

### Prerequisites
- Java 21 (JDK)
- Apache Maven 3.9+
- PostgreSQL 17 running on `localhost:5432` (or Docker Compose via `docker-compose.yml`)

### Database Setup (PostgreSQL)
Create the `meterflow` user and database:
```sql
CREATE USER meterflow WITH PASSWORD 'meterflow_secret';
CREATE DATABASE meterflow OWNER meterflow;
GRANT ALL PRIVILEGES ON DATABASE meterflow TO meterflow;
```

### Build, Verify Architecture, and Run
```powershell
# Run Spring Modulith boundary verification test
mvn test

# Start the application on http://localhost:8080
mvn spring-boot:run
```

---

## 4. REST API Reference

| Module | Method | Endpoint | Description |
| :--- | :--- | :--- | :--- |
| **Catalogue** | `POST` | `/api/plans` | Create a new plan (auto-increments version by `code`) |
| **Catalogue** | `GET` | `/api/plans` | List all pricing plans |
| **Catalogue** | `GET` | `/api/plans/{id}/simulate?usage=2500` | Simulate usage cost for a plan |
| **Subscriptions** | `POST` | `/api/subscriptions` | Create a subscription (`TRIAL` by default) |
| **Subscriptions** | `POST` | `/api/subscriptions/{id}/activate` | Transition subscription to `ACTIVE` |
| **Subscriptions** | `POST` | `/api/subscriptions/{id}/pause` | Transition `ACTIVE` subscription to `PAUSED` |
| **Subscriptions** | `POST` | `/api/subscriptions/{id}/cancel` | Cancel a subscription |
| **Metering** | `POST` | `/api/usage` | Ingest a usage event (rejects duplicate `idempotencyKey` with `409`) |
| **Metering** | `GET` | `/api/usage/subscription/{id}/total` | Get total metered quantity for a subscription |
| **Invoicing** | `POST` | `/api/invoices` | Create a `DRAFT` invoice |
| **Invoicing** | `POST` | `/api/invoices/{id}/issue` | Issue a `DRAFT` invoice (`ISSUED`) |
| **Invoicing** | `POST` | `/api/invoices/{id}/pay` | Mark an `ISSUED` invoice as `PAID` |
| **Invoicing** | `POST` | `/api/invoices/{id}/void` | Void an unpaid invoice (`VOID`) |
| **Payments** | `POST` | `/api/payments` | Record a `PENDING` payment with `idempotencyKey` |
| **Payments** | `POST` | `/api/payments/{id}/succeed` | Mark payment as `SUCCEEDED` |
| **Payments** | `POST` | `/api/payments/{id}/fail` | Mark payment as `FAILED` |
| **Payments** | `POST` | `/api/payments/{id}/refund` | Refund a `SUCCEEDED` payment |
| **Notifications** | `POST` | `/api/notifications` | Log an outbound notification |
| **Notifications** | `GET` | `/api/notifications` | Retrieve all notification logs |

---

## 5. Additional Documentation
See [`ARCHITECTURE.md`](./ARCHITECTURE.md) for C4 Architecture Diagrams, Architecture Decision Records (ADRs), Mini-ATAM Quality Attribute Analysis, Design Pattern Justifications, Verification Evidence, and the AI-Usage Log.