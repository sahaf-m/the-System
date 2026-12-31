# TrustQueue — Smart Banking Queue Management System

## 1. Problem Analysis & Traditional Queue Limitations
Traditional physical bank queues create:
- Long standing queues and lobby overcrowding during peak hours.
- Uneven teller workload distribution across specialized counters.
- Zero visibility into remaining wait time or approaching turn status.
- Ad-hoc priority handling that risks either neglecting eligible customers or starving standard queues.
- Lack of operational analytics, audit trails, and structured complaint tracking.

## 2. Layered Modular Architecture
- **Presentation (`ui/`)**: Jetpack Compose Material 3 dashboards (`auth`, `customer`, `employee`, `admin`) with adaptive `NavigationBar` / `NavigationRail` layouts and `StateFlow` ViewModels.
- **Domain (`domain/`)**: Pure Kotlin `QueueEngine` (PriorityQueue + FIFO + anti-starvation scheduler + dynamic ETA), domain enums, and `NotificationService` with pluggable `SmsNotificationPort`.
- **Security (`security/`)**: Salted PBKDF2-HMAC-SHA256 password hashing, constant-time verification, strict input validation/sanitization, role-based access control (RBAC), session expiry, and audit logging.
- **Data (`data/`)**: Normalized 15-table Room SQLite relational database with enforced `PRAGMA foreign_keys = ON`, unique indices, parameterized DAO queries (SQL-injection safe), `Mutex` + `@Transaction` concurrency-safe ticket sequencing, and `BankQueueRepository`.

## 3. Use Case Diagram
```mermaid
flowchart LR
  C[Customer] --> UC1(Register / Sign In)
  C --> UC2(Select Branch & Service)
  C --> UC3(Generate Digital Ticket)
  C --> UC4(Track Position & Live Board)
  C --> UC5(Cancel Ticket / Receive Alerts)
  C --> UC6(View History & Submit Complaint)

  E[Bank Teller] --> UC7(Toggle Counter Status)
  E --> UC8(Call Next Customer)
  E --> UC9(Start / Recall / Complete)
  E --> UC10(Skip Absent / Transfer Service)
  E --> UC11(View Daily Teller Stats)

  A[Administrator] --> UC12(Manage Branches, Services & Counters)
  A --> UC13(Manage Staff & Priority Policies)
  A --> UC14(Resolve Complaints & Review Audit Logs)
  A --> UC15(Generate Daily/Weekly/Monthly Reports)
```

## 4. Ticket Lifecycle Activity Flow
```mermaid
stateDiagram-v2
  [*] --> WAITING: Generate Ticket (Mutex + @Transaction)
  WAITING --> CALLED: Teller Calls Next (PriorityQueue + FIFO + Anti-Starvation)
  CALLED --> CALLED: Recall Customer
  CALLED --> SERVING: Start Service
  SERVING --> COMPLETED: Complete & Record ServiceRecord
  CALLED --> SKIPPED: Mark Absent
  SERVING --> WAITING: Transfer to Another Service
  WAITING --> CANCELLED: Cancel Ticket
  CALLED --> CANCELLED: Cancel Ticket
```

## 5. Relational Database Schema (ER Diagram)
```mermaid
erDiagram
  users ||--o| customers : extends
  users ||--o| employees : extends
  users ||--o| administrators : extends
  branches ||--o{ service_counters : has
  banking_services ||--o{ service_counters : routes
  branches ||--o{ queue_tickets : hosts
  banking_services ||--o{ queue_tickets : categorizes
  customers ||--o{ queue_tickets : requests
  employees ||--o{ queue_tickets : serves
  service_counters ||--o{ queue_tickets : handles
  branches ||--o{ queue_sequences : tracks
  banking_services ||--o{ queue_sequences : sequences
  queue_tickets ||--o{ queue_history : logs
  queue_tickets ||--o{ service_records : summarizes
  users ||--o{ notifications : receives
  customers ||--o{ complaints : submits
  users ||--o{ audit_logs : generates
```

## 6. Intelligent Queue Algorithm
1. **Priority Tier (`PriorityQueue`)**: Eligible customers (`EMERGENCY=50`, `DISABILITY=30`, `PREGNANT=25`, `ELDERLY=20`) are ordered by descending policy score, then earliest arrival timestamp.
2. **Standard Tier (`ArrayDeque` FIFO)**: Standard customers are served strictly in arrival order.
3. **Anti-Starvation Rule**: Tracks recent consecutive priority dispatches. Once `maxConsecutivePriority` (configurable by admin, default `2`) is reached, the oldest waiting normal ticket is promoted next so standard customers are never indefinitely delayed.
4. **Dynamic ETA**: Estimates remaining minutes per service using rolling historical `ServiceRecord` averages divided by currently open eligible counters.
5. **Concurrency Safety**: Ticket creation runs under a coroutine `Mutex` and Room `@Transaction` incrementing `queue_sequences(branchId, serviceId, dayKey)` backed by a unique index on `(branchId, dayKey, ticketNumber)`.

## 7. Security Safeguards
- Salted PBKDF2-HMAC-SHA256 hashing with `SecureRandom` and constant-time `MessageDigest.isEqual` check.
- Parameterized Room SQL queries prevent SQL injection.
- Input validation and control-character/angle-bracket sanitization on all user inputs.
- Role-based access checks enforced in the repository layer on every privileged action.
- Zero banking PINs, CVVs, or real financial credentials collected or stored.
- Immutable `audit_logs` recorded for logins, branch/service/counter changes, policy edits, staff creation, and complaint updates.

## 8. Pre-Seeded Evaluation Accounts
| Role | Email | Password |
|------|-------|----------|
| Customer | `sarah.chen@trustbank.example` | `Bank123!` |
| Teller | `james.okafor@trustbank.example` | `Teller123!` |
| Admin | `admin@trustbank.example` | `Admin123!` |

## 9. Build & Run Instructions (Android & Desktop)
1. Open the project in Android Studio (AGP 9.x, JDK 11+, minSdk 24).
2. Run unit tests: `./gradlew :app:testDebugUnitTest`.
3. Build debug APK: `./gradlew :app:assembleDebug`.
4. **Desktop & ChromeOS support**: `TrustQueue` includes `resizeableActivity="true"`, optional touchscreen declaration, keyboard `Enter`/`Tab` form submission, a `NavigationRail` at `>= 600.dp`, and full two-pane / 4-column desktop workspaces at `>= 840.dp` (run on ChromeOS, Android Desktop Mode, tablets, foldables, or the Android Studio Desktop Emulator).
