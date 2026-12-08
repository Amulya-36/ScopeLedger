# ScopeLedger

ScopeLedger manages the external client lifecycle for IT service agencies in India. The React workspace supports client provisioning, AI-assisted proposals, milestone delivery, GST billing and reporting. The client portal supports proposal decisions, delivery tracking and invoice downloads.

## Prerequisites

- Java 17 or newer and Maven 3.9+
- Node.js 20.19+ or 22.12+ and npm
- MySQL 8 with the command-line client on PATH

## Set up MySQL

Start MySQL, then sign in from PowerShell as a database administrator.

```powershell
mysql -u root -p
```

```sql
CREATE DATABASE IF NOT EXISTS scopeledger CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER IF NOT EXISTS 'scopeledger'@'localhost' IDENTIFIED BY 'scopeledger';
GRANT ALL PRIVILEGES ON scopeledger.* TO 'scopeledger'@'localhost';
EXIT;
```

## Start the API

From the repository root in PowerShell:

```powershell
cd scopeledger-api
$env:SPRING_PROFILES_ACTIVE = 'dev'
mvn spring-boot:run
```

The API runs at [localhost:8080](http://localhost:8080/api/health). [Swagger UI](http://localhost:8080/swagger-ui/index.html) lists the endpoints. For protected requests, use the token returned by login as `Authorization: Bearer <token>`.

The dev profile seeds these accounts. They share the local demo password `ScopeDemo2026!`.

| Role | Email | Seeded activity |
| --- | --- | --- |
| Agency admin | `admin@scopeledger.test` | All clients, proposals, projects and invoices |
| Telangana client | `telangana@scopeledger.test` | Active project with a completed milestone and CGST/SGST invoice |
| Karnataka client | `karnataka@scopeledger.test` | Sent proposal available for approval |

## Start the frontend

In a second PowerShell terminal, from the repository root:

```powershell
cd scopeledger-web
npm ci
npm run dev
```

Open [localhost:5173](http://localhost:5173). The client login and agency login use the same sign-in page. Set `VITE_API_BASE_URL` before starting or building Vite to point the web app to another API host.

## Test and build

In a terminal from the repository root:

```powershell
cd scopeledger-api
mvn test
cd ..\scopeledger-web
npm ci
npm run build
```

The tests use an in-memory H2 database in MySQL compatibility mode. They cover the local and interstate GST splits, proposal approval, client access restrictions, concurrent invoice numbering, duplicate billing prevention, PDF currency, overdue status, payment and CSV export.

## Configuration

| Environment variable | Default or purpose |
| --- | --- |
| `DB_URL` | `jdbc:mysql://localhost:3306/scopeledger?serverTimezone=UTC` |
| `DB_USERNAME`, `DB_PASSWORD` | `scopeledger` for each local value |
| `JWT_SECRET` | At least 32 UTF-8 bytes. The dev profile supplies a local-only default. |
| `AGENCY_SIGNUP_ENABLED` | `true` in dev. Outside dev, set `true` for admin provisioning and disable it afterward. |
| `AGENCY_NAME`, `AGENCY_GSTIN`, `AGENCY_STATE_CODE`, `AGENCY_ADDRESS` | Seller identity and place of business. State code defaults to `36`. |
| `AGENCY_GST_RATE` | `18.00`, captured when each proposal is created |
| `OPENAI_API_KEY`, `OPENAI_MODEL` | Blank key enables deterministic local proposal generation. A configured key enables Chat Completions with model `gpt-4o-mini` by default. |
| `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `SMTP_FROM` | Configure SMTP for overdue email. An empty host uses logs. |
| `SMTP_AUTH`, `SMTP_STARTTLS` | Both default to `true`. |

The agency workspace uses a single seller profile. Separate deployments are required for separate agencies. Invoices use India-local issue dates, a 14-day payment term, and a yearly database-backed counter. PDFs use the printable `INR` currency label. At 9 a.m. India time each day, unpaid invoices past their due date are marked overdue and a reminder is sent or logged.

Dashboard revenue is paid taxable subtotal, receivables are outstanding invoice totals, and GST collected is the tax on paid invoices. Monthly collections use the payment month and outstanding balances use the invoice month. The GSTR-1 CSV contains invoice-level data for the selected issue month.
