# Roles & Responsibilities Portal (R&R)

**Developed by Shubham Kadam**

Full-stack enterprise role governance application, based on the R&R Manager business process. Original Pidilite-inspired visual design with the supplied logo. Independent portfolio project; not an official corporate service. The initial 36 records and five sign-in accounts are fictional workspace data, not corporate records. Use company branding publicly only with authorization.

## Local source run (Windows)
1. Install Java 21 and confirm `java -version`.
2. Run `cd backend` then `mvn spring-boot:run`; in another terminal run `cd frontend`, `npm ci` and `npm run dev`.
3. Wait for startup, then open http://localhost:5173. Keep the terminal open; Ctrl+C stops the server.
The H2 database persists in backend/data/. The Maven source is the canonical build.

## Sign-in accounts

All five initial accounts use `ChangeMe123!`; they are only for an isolated sample workspace. Click an account beneath Sign In to fill its credentials.

| Account | Access role | Scope |
|---|---|---|
| admin@example.com | Administrator | Entire register, accounts, workflow, reporting, import, administration |
| head@example.com | Division Head | Sales records, pending validations, approvals and rejections, division reports |
| editor@example.com | Coordinator | Sales drafts, corrections, documents, submission and division reports |
| management@example.com | Management | Organization-wide oversight, charts, reporting and snapshots; read-only |
| viewer@example.com | Employee | Assigned role RR-002 only; read-only; no global reports, audit, or directory |

The interface changes by role and the API independently enforces the same permissions, including division and assignment restrictions.

## Full source setup (PostgreSQL + Docker)
Install Docker Desktop and run from the root:
```powershell
docker compose up --build -d
docker compose ps
docker compose logs -f portal
```
Visit http://localhost:8088. Stop with `docker compose down`. The PostgreSQL volume preserves data. Do not delete the volume unless you intend to reset it. The supplied compose configuration is local-only; change secrets before any network exposure.

## Separate frontend/backend development
Requirements: Java 21 JDK, Maven 3.9+, Node 22+, npm.
Terminal 1: `cd backend`, then `mvn spring-boot:run`.
Terminal 2: `cd frontend`, then `npm ci` and `npm run dev`.
Open http://localhost:5173; requests proxy to port 8080.
For PostgreSQL, create a dedicated database rr_portal and set JDBC_DATABASE_URL, DB_USER, DB_PASSWORD before starting Spring Boot. Flyway initializes the schema.

## Features
- 36 fictional role entries, six divisions, four organizational groups.
- Role-specific dashboards, workflow queues, register, filters, search and pagination.
- Draft, submit, validate or return for correction, role revision checks, versioned PDF/DOCX attachments and authorized downloads.
- Status and expiry tracking (five-year refresh rule), exception review, audit trail, compliance snapshots, actionable alerts, CSV export, Excel import with duplicate prevention.
- Scoped private account creation, BCrypt password hashing, one-hour JWT, server-side access checks, persistent storage.
- Responsive original interface, theme toggle, and background refresh every 30 seconds while active (not a push stream).
- Source separation, Dockerfile, Compose, GitHub Actions, Render Blueprint, migration and validation guides.

## Private organizational deployment
Use a new dedicated database, set SAMPLE_ACCOUNTS=false, PUBLIC_ACCESS=false, a unique JWT_SECRET (40+ characters), BOOTSTRAP_ADMIN_EMAIL and BOOTSTRAP_ADMIN_PASSWORD (16+ characters). Seeded accounts/records will not be created; the login credential panel will not be shown. Log in as the bootstrap admin, import reviewed role masters, then provision named users with correct division and assigned role code. Passwords are stored as hashes. Configure HTTPS, restricted access, backup/restore, retention, malware scanning and appropriate security review before organizational use.

## Public isolated deployment
The Render blueprint is designed for a separate fictional-data workspace with SAMPLE_ACCOUNTS=true, PUBLIC_ACCESS=true and an independent PostgreSQL database named rr_showcase. External document links, file uploads/imports and account creation are intentionally disabled in this mode; workflow changes remain possible. Shared account passwords are displayed only for these fictional accounts. Do not connect an actual corporate database or use personal data.

See docs/DEPLOYMENT.md for repository and hosting steps. This package does not provision hosting or create a remote repository.

## Compliance and migration
Current means approved with a valid approval date no older than five calendar years. Pending means draft/submitted/returned. Not Refreshed means approved beyond five years; Not Created means no document started; Needs Review means missing/future approval date. Existing approved roles return to draft if edited. Private submission needs a summary and approved reference or attachment; public isolated mode requires a summary.
See docs/MIGRATION.md for authorized migration of original SharePoint data; historical validation dates require reviewed migration. There is no connected live corporate SharePoint tenant or SSO.

## Verification
Run `python scripts/smoke.py http://localhost:8080` and `python scripts/workflow_smoke.py http://localhost:8080` against a disposable local instance. The latter intentionally modifies data. Also run `mvn test` in backend and `npm ci && npm run build` in frontend. See docs/VALIDATION.md for checks completed in this delivery.
