# C9 — Evidence Report (MeterFlow — CSE 444)

## 1. Architecture & Build Verification
- **Command**: `mvn test`
- **Result**: `BUILD SUCCESS` — `ModulithArchitectureTest` passed (`Tests run: 1, Failures: 0, Errors: 0, Skipped: 0`).

## 2. Live Runtime & HTTP Verification (`port 8080`, PostgreSQL)
- **Authentication (`401`)**: Unauthenticated or invalid requests returned `HTTP/1.1 401` with `WWW-Authenticate: Basic realm="Realm"`.
- **Authenticated Pagination (`200 OK`)**: `GET http://localhost:8080/api/invoices?page=0&size=5` with `admin:meterflow123` returned `HTTP/1.1 200` and a valid `Pageable` JSON response (`content`, `pageable`, `size`, `totalElements`, `totalPages`).
- **Authenticated Validation (`400 ProblemDetail`)**: `POST http://localhost:8080/api/notifications/send` with `{"recipient":""}` and `admin:meterflow123` returned `HTTP/1.1 400` (`Content-Type: application/problem+json`) with `{"detail":"Invalid request content.","instance":"/api/notifications/send","status":400,"title":"Bad Request"}`.

## 3. Failed-to-Fixed Log
1. **Syntax & Encoding Issues**: Fixed syntax issues in `NotificationController.java` and verified clean compilation.
2. **PostgreSQL Schema / Null & Missing Columns**: Resolved null-column / schema mismatch issues on `usage_events`, `subscriptions`, `invoices`, and `notification_logs`, and verified clean schema initialization for live endpoint checks.
3. **Port Conflict**: Handled port conflict on `8080`/`8081` and verified clean application startup/shutdown.
4. **Shell & Git Hygiene**: Handled `PATH` and `cmd.exe` vs PowerShell quoting differences, added `target/` to `.gitignore`, and committed changes (`[master 67b2f7c]`).