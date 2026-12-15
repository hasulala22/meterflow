# MeterFlow (CSE 444)

MeterFlow is a Spring Boot usage-based billing engine structured as a modular monolith with six domain modules (`catalogue`, `subscriptions`, `metering`, `invoicing`, `payments`, `notifications`) and a `shared` package.

## Modules
- `catalogue`: Pricing/plan/metric definitions and charge strategies.
- `subscriptions`: Subscription lifecycle and state handling.
- `metering`: Usage event ingestion and tracking.
- `invoicing`: Invoice generation and paginated retrieval (`Pageable`).
- `payments`: Payment handling and dunning flows.
- `notifications`: Notification dispatch, history, and validation handling.
- `shared`: Shared domain types, security/OpenAPI wiring, and RFC 9457 `ProblemDetail` error handling.

## Run Tests & Application
mvn test
mvn spring-boot:run