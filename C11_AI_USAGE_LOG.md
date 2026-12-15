# C11 — AI-Usage Log (MeterFlow — CSE 444)

## Tools Used
- AI coding / debugging assistant for code fixes, runtime troubleshooting, and documentation drafting.

## Key Cases Where AI Output Needed Correction or Verification
1. **PostgreSQL Schema / Column Mismatch**: Initial live queries hit database schema/column mismatches (`500` errors) before clean schema initialization (`create-drop`) resolved them into `200 OK` responses.
2. **`cmd.exe` vs PowerShell Quoting (`$cred`)**: Running PowerShell `$cred` syntax inside `cmd.exe` caused `curl.exe` to prompt for a password for literal user `$cred`; switching to direct `admin:meterflow123` in `cmd.exe` produced the verified `200` and `400` outputs.
3. **IDE Warnings (`30` Warnings in `Problems`)**: `Problems` showed warnings (raw/unchecked types in `NotificationController.java` and `withDefaultPasswordEncoder` in `SecurityConfig.java`), not compilation errors; verified `mvn test` and live endpoints first rather than risking unrelated edits right before submission.