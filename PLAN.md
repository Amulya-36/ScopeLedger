# ScopeLedger delivery plan

1. Build the Maven and Vite skeletons, establish local configuration and document startup.
2. Slice 1 adds BCrypt authentication, stateless JWT, client provisioning and tenant ownership.
3. Slice 2 adds proposal generation, editable milestone allocations, proposal decisions and project creation.
4. Slice 3 adds transactional milestone billing, GST calculation, PDF invoices, payment tracking and reminders.
5. Slice 4 adds dashboard reporting, monthly CSV exports and the authenticated React workspaces.

## JWT contract

Tokens are signed with HS256. Claims are `sub` (account email), `userId` (numeric account ID), `role` (`AGENCY_ADMIN` or `CLIENT`), `iat` and `exp` (Unix timestamps in seconds). The API reloads the account and checks the signed identity and role. Client access is scoped through the client record linked to that account.

## Transaction boundaries

A locked proposal controls decision transitions and project creation. A locked milestone controls completion and billing. A database-backed counter and unique invoice constraints serialize invoice numbering. Amounts are stored at scale two and planned milestone amounts reconcile to the proposal subtotal.

## Verification

Run Maven tests with the H2 MySQL-compatible profile and build the Vite frontend. Verify the lifecycle, account isolation, GST routing, PDF currency text and monthly export.
