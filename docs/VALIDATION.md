# Validation report — 31 December 2026

Executed on the updated release:
- React/Vite production build: successful.
- Java 21 production source compilation via Eclipse compiler with parameter metadata: successful.
- Actual Spring Boot executable JAR runtime on H2 with PostgreSQL compatibility; Hibernate schema validation and both Flyway migrations: successful.
- Readiness health endpoint: UP.
- All five accounts authenticated; Administrator and Management see 36 roles, Head and Coordinator see six Sales roles, Employee sees RR-002 only; cross-role access and unauthorized write/report/audit/directory requests denied; employee detail omits audit history.
- Actual HTTP workflow: registration, draft, PDF upload, authorized download, employee denial, submission, rejection, resubmission, approval and audit history all passed.
- Excel role master import, duplicate rejection and unchanged count after rejection all passed.
- Isolated public workspace startup, five credentials, scoped reads and account provisioning denial passed.

The original application UI was exercised in Chromium before this revision. The updated five-role frontend was compiled; distinct per-role browser interaction testing was not completed in this run. The data-access tests above exercise actual server endpoints.

Not executed here: native PostgreSQL/Docker Compose, canonical Maven test lifecycle, GitHub Actions remote run, Windows launcher execution and external Render hosting. No production penetration/load certification or integration with corporate SharePoint/SSO was performed. CI is supplied to run Maven, frontend build and PostgreSQL Docker smoke tests. The executable includes the resolved runtime dependencies listed in run-ready/dependencies.txt.

Reproduce locally: java -jar run-ready/roles-responsibilities-portal.jar; wait for startup; python scripts/smoke.py http://localhost:8080. Run workflow_smoke.py only on disposable storage since it changes records.
