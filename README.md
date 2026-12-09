# ScopeLedger

ScopeLedger manages the external client lifecycle for IT service agencies in India. The React workspace supports client provisioning, AI-assisted proposals, milestone delivery, GST billing and reporting. The client portal supports proposal decisions, delivery tracking and invoice downloads.

- [ScopeLedger web app on Vercel](https://scope-ledger-chi.vercel.app)
- [ScopeLedger API on Render](https://scopeledger-api.onrender.com)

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
| `PORT` | `8080` |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173`. Use a comma-separated list of exact origins. |
| `JWT_SECRET` | At least 32 UTF-8 bytes. The dev profile supplies a local-only default. |
| `AGENCY_SIGNUP_ENABLED` | `true` in dev. Outside dev, set `true` for admin provisioning and disable it afterward. |
| `AGENCY_NAME`, `AGENCY_GSTIN`, `AGENCY_STATE_CODE`, `AGENCY_ADDRESS` | Seller identity and place of business. State code defaults to `36`. |
| `AGENCY_GST_RATE` | `18.00`, captured when each proposal is created |
| `OPENAI_API_KEY`, `OPENAI_MODEL` | Blank key enables deterministic local proposal generation. A configured key enables Chat Completions with model `gpt-4o-mini` by default. |
| `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `SMTP_FROM` | Configure SMTP for overdue email. An empty host uses logs. |
| `SMTP_AUTH`, `SMTP_STARTTLS` | Both default to `true`. |

The agency workspace uses a single seller profile. Separate deployments are required for separate agencies. Invoices use India-local issue dates, a 14-day payment term, and a yearly database-backed counter. PDFs use the printable `INR` currency label. At 9 a.m. India time each day, unpaid invoices past their due date are marked overdue and a reminder is sent or logged.

Dashboard revenue is paid taxable subtotal, receivables are outstanding invoice totals, and GST collected is the tax on paid invoices. Monthly collections use the payment month and outstanding balances use the invoice month. The GSTR-1 CSV contains invoice-level data for the selected issue month.

## Deploy to Render, Vercel, and Aiven

### Aiven MySQL

Create an Aiven for MySQL service and select or create a database, such as `defaultdb`. In **Overview → Connection information**, copy the host, port, database name, username, and password. ScopeLedger needs a database user with permission to create and update its tables. Aiven supplies the connection values. Set the corresponding application variables on Render. [Aiven MySQL connection settings](https://aiven.io/docs/products/mysql/howto/connect-from-mysql-workbench)

| Aiven value | Render variable or JDBC field |
| --- | --- |
| Host, port, database name | `DB_URL` host, port, and database path |
| Username | `DB_USERNAME` |
| Password | `DB_PASSWORD` |

The JDBC template below requires TLS. To verify the database certificate and hostname as well, import the Aiven project CA into a Java truststore accessible to the container and use `sslMode=VERIFY_IDENTITY` with the Connector/J truststore properties. [Aiven TLS settings](https://aiven.io/docs/platform/concepts/tls-ssl-certificates) · [Connector/J server authentication](https://dev.mysql.com/doc/connector-j/en/connector-j-server-authentication.html)

### Render API

Create a **Web Service** with the **Docker** runtime. Set **Root Directory** to `scopeledger-api`, **Dockerfile Path** to `./Dockerfile`, **Docker Build Context Directory** to `.`, and **Health Check Path** to `/api/health`. Leave **Docker Command** empty. The application uses Render's supplied port and falls back to `8080` locally. [Render Docker setup](https://render.com/docs/docker) · [Render monorepo settings](https://render.com/docs/monorepo-support) · [Render port binding](https://render.com/docs/web-services#port-binding)

| Render environment variable | Value |
| --- | --- |
| `PORT` | Render supplies this, normally `10000`. Leave it unset in the dashboard. |
| `DB_URL` | `jdbc:mysql://<AIVEN_HOST>:<AIVEN_PORT>/<AIVEN_DATABASE>?sslMode=REQUIRED&serverTimezone=UTC` |
| `DB_USERNAME` | Aiven database username |
| `DB_PASSWORD` | Aiven database password |
| `JWT_SECRET` | A generated random secret of at least 32 UTF-8 bytes |
| `CORS_ALLOWED_ORIGINS` | `https://scope-ledger-chi.vercel.app`. Add custom domains or specific preview origins as comma-separated entries with no trailing slash. |
| `SPRING_PROFILES_ACTIVE` | Leave unset to keep the development seeder disabled. |
| `AGENCY_SIGNUP_ENABLED` | `false`. For an empty database, temporarily set `true` to create the first admin, then restore `false`. |
| `AGENCY_NAME`, `AGENCY_GSTIN`, `AGENCY_STATE_CODE`, `AGENCY_ADDRESS` | Set the agency's seller identity and billing address. |
| `AGENCY_GST_RATE` | Configured rate, with a default of `18.00`. |
| `OPENAI_API_KEY`, `OPENAI_MODEL` | Optional. Leave the key blank to use the deterministic proposal generator. |
| `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `SMTP_FROM`, `SMTP_AUTH`, `SMTP_STARTTLS` | Optional. Use the mail provider's settings to send reminders. With no host the API logs reminders. |

### Vercel frontend

Set **Root Directory** to `scopeledger-web`, **Framework Preset** to **Vite**, **Install Command** to `npm ci`, **Build Command** to `npm run build`, and **Output Directory** to `dist`. The included `vercel.json` serves the SPA for direct visits to routes such as `/login`. [Vite on Vercel](https://vercel.com/docs/frameworks/frontend/vite)

| Vercel environment variable | Value |
| --- | --- |
| `VITE_API_BASE_URL` | `https://scopeledger-api.onrender.com`, with no trailing slash or `/api` suffix |
| `VITE_SHOW_DEMO_CREDENTIALS` | `false` or unset for production |

Set these variables for Production and redeploy after changing them. Add the deployed frontend origin to Render's CORS list and check the [API health endpoint](https://scopeledger-api.onrender.com/api/health) before signing in through Vercel. [Vercel environment variables](https://vercel.com/docs/environment-variables)
