# ScopeLedger repository guide

## Repository map

| Path | Responsibility |
| --- | --- |
| [scopeledger-api/](scopeledger-api/) | Java 17 Spring Boot API. Maven builds and tests run from this directory. Application source lives under `src/main/java/com/scopeledger/` and tests live under `src/test/`. |
| [scopeledger-web/](scopeledger-web/) | React and Vite frontend. Routes and shared layout live in `src/App.jsx`, HTTP calls use `src/api.js`, and Vite builds to `dist/`. |
| [PLAN.md](PLAN.md) | Delivery slices, JWT claims, and transaction boundaries. |
| [README.md](README.md) | Local setup, deployment URLs, and environment variables. |

## Build and test

Run from the repository root in PowerShell with Java 17, Maven 3.9+, Node.js, and npm installed.

```powershell
mvn -f scopeledger-api/pom.xml test
mvn -f scopeledger-api/pom.xml -DskipTests package
npm --prefix scopeledger-web ci
npm --prefix scopeledger-web run build
```

The Maven test profile uses in-memory H2 in MySQL compatibility mode. The package command builds the API JAR, and the frontend build command runs Vite. For local startup and database setup, follow [README.md](README.md).

## Domain invariants

- Use `BigDecimal` for money and tax arithmetic in the API. Round monetary amounts to scale 2 with `RoundingMode.HALF_UP`. Keep planned milestone amounts reconciled to the proposal amount and preserve the scale of invoice amounts.
- Preserve state-36 GST behavior. Use the first two GSTIN digits when the GSTIN matches the service's GSTIN pattern. Otherwise use the client's state code, falling back to `36` when missing or blank. Compare the effective state with the configured agency state, which defaults to `36`. Matching states charge CGST and SGST as two independently rounded halves of the tax. Different states charge the full rounded tax as IGST. The grand total uses the rounded tax components.
- Preserve HTTP `409 Conflict` for invalid state transitions. Only a draft proposal can be sent, and only a sent proposal can be approved or rejected. An already completed or billed milestone cannot generate another invoice. An already paid invoice cannot be marked paid again. Keep transition checks and invoice numbering inside the existing transactional locks.
- Enforce client ownership through the authenticated `User` and its linked `Client`. Client list queries use that client ID, and individual resource access and proposal decisions check ownership against it. Keep backend role enforcement and `403 Forbidden` responses for missing links or cross-client access.

## Do not touch boundaries

- Keep changes within the requested scope. For documentation-only submissions, leave `scopeledger-api/` and `scopeledger-web/` untouched.
- Preserve the database schema, tax calculations, transition guards, invoice numbering, and ownership checks unless the task explicitly changes them. Preserve API contracts, JWT claims, frontend routes, and Axios authentication when working on UI or deployment configuration.
- Keep service credentials, JWT secrets, API keys, local environment files, and build outputs out of commits. Use in-memory or disposable databases for verification. Leave live deployment settings and data alone unless explicitly authorized.
