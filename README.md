# Relay — Real-Time Collaborative Workspace

A Java 21 / Spring Boot 4.1.3 / React / MySQL collaboration application for teams managing projects and tasks together. It is intentionally a modular monolith: no external broker, paid storage or cloud service is required.

## Problem
Teams need one consistent view of task status, assignments, deadlines and discussions. Manually refreshing a shared board creates stale state and risks lost updates. Relay uses authenticated STOMP notifications to invalidate client state after successful database commits, and rejects stale task edits using optimistic versions.

## Features
- Registration, login, BCrypt passwords, expiring JWTs, profile and password changes.
- Workspaces with owner/admin/member roles, email-targeted or one-time invitation codes, archive and leave.
- Projects with dates, members, progress, activity, search and archive.
- Tasks with persistent drag-and-drop status/order, priority, assignee, deadlines, labels, checklists, comments, attachments and history.
- Group chat, cursor-based unread counts, notifications, scheduled deadline reminders and actual record-based dashboards.
- Responsive React UI, REST APIs, Spring Security, Spring WebSocket/STOMP, Hibernate, MySQL and local file storage.
- Docker Compose, unit/integration/browser test definitions, GitHub Actions, Swagger UI.

## Architecture
```mermaid
flowchart LR
  R[React browser] -->|REST + Bearer JWT| C[Spring MVC controllers]
  R <-->|STOMP over WebSocket| B[Spring simple broker]
  C --> S[Transactional services]
  S --> A[Authorization checks]
  S --> J[Spring Data JPA / EntityManager]
  J --> M[(MySQL)]
  S --> F[(Local attachment volume)]
  S -->|after commit event| B
```

```mermaid
erDiagram
 ACCOUNT ||--o{ MEMBERSHIP : joins
 WORKSPACE ||--o{ MEMBERSHIP : has
 WORKSPACE ||--o{ INVITATION : issues
 WORKSPACE ||--o{ PROJECT : contains
 PROJECT ||--o{ PROJECT_MEMBER : has
 ACCOUNT ||--o{ PROJECT_MEMBER : participates
 PROJECT ||--o{ TASK : contains
 ACCOUNT o|--o{ TASK : assigned
 TASK ||--o{ TASK_COMMENT : has
 TASK ||--o{ CHECKLIST_ITEM : has
 TASK ||--o{ ATTACHMENT : has
 WORKSPACE ||--o{ CHAT_MESSAGE : contains
 ACCOUNT ||--o{ NOTICE : receives
 WORKSPACE ||--o{ CHAT_CURSOR : tracks
```

## Quick start (Docker)
Requires Docker with Compose v2, free local ports 3000 and 8080.

1. Copy `.env.example` to `.env` and replace all secret placeholders. Use a random JWT secret at least 32 bytes long. Never commit .env.
2. Run `docker compose up --build`.
3. Open http://localhost:3000. Register two test users in separate browser profiles. Swagger is at http://localhost:8080/swagger-ui/index.html.
4. To stop: `docker compose down`. The named database and attachment volumes remain. Do not use `down -v` unless you intend to delete the data.

## Without Docker
Install Java 21, Maven 3.9+, Node 22, npm and MySQL 8.4. Create the database (optionally using database/init.sql) and a dedicated MySQL user with rights only to that database:
```sql
CREATE DATABASE workspace CHARACTER SET utf8mb4;
CREATE USER 'workspace'@'localhost' IDENTIFIED BY 'choose-your-own-password';
GRANT ALL PRIVILEGES ON workspace.* TO 'workspace'@'localhost';
```
Set environment variables in your shell: DB_URL (jdbc:mysql://localhost:3306/workspace), DB_USER (workspace), DB_PASSWORD, JWT_SECRET, APP_ORIGIN (http://localhost:5173), optionally FILE_STORAGE.
```bash
cd backend
mvn spring-boot:run
# In another terminal:
cd frontend
npm ci
npm run dev
```
Open http://localhost:5173. The development proxy forwards REST and WebSocket requests.

## Optional local demo data

Set DEMO_PASSWORD to your own password (at least 12 characters), then start the backend with SPRING_PROFILES_ACTIVE=dev-seed. The development-only profile creates two sample accounts (demo.owner@example.test and demo.member@example.test), one workspace, project, and tasks. The profile is disabled by default and excluded when prod is active. No preset password is committed.

## Authentication and collaboration
REST requires Bearer JWT. STOMP CONNECT checks the same JWT; SUBSCRIBE checks current workspace membership and outgoing frames recheck it. All writes use REST. A transaction stores changes and schedules an after-commit event; browsers deduplicate event IDs and reload canonical state, including after reconnect. Each task has a JPA @Version; a stale client version receives HTTP 409 rather than losing another user's change. See the linked design notes.

## Tests and screenshots
- Backend: `cd backend && mvn verify`. Integration tests use H2 by default; CI uses MySQL via TEST_DB_* variables.
- Frontend: `cd frontend && npm ci && npm run lint && npm run build`.
- Browser: start Docker Compose, then `cd frontend && npx playwright install chromium && npm run test:e2e`. This creates real independent browser contexts and captures screenshots under test-results.
- [GitHub Actions](https://github.com/msrajput08/Real-Time-Collaborative-Workspace/actions) is the source of truth for executed results. The browser-verification artifact contains actual application screenshots when the browser test reaches those steps. No placeholder images or unexecuted pass claims are included.

## Audit evidence (10 December 2026)

- [MySQL and frontend build verification](https://github.com/msrajput08/Real-Time-Collaborative-Workspace/actions/runs/48593753835): 7 unit + 3 integration tests passed; npm clean install, advisory audit, lint and production build passed.
- [Docker and proxy verification](https://github.com/msrajput08/Real-Time-Collaborative-Workspace/actions/runs/48592230609): all containers healthy, SPA routing and API proxy checks passed; the browser test then timed out in a form locator. The real trace was inspected and its selector corrected.
- [Spring Boot 4.1.3 upgrade validation](https://github.com/msrajput08/Real-Time-Collaborative-Workspace/actions/runs/48593810136): Maven verify and OSV runtime dependency scan passed on the isolated audit branch. The tested backend upgrade is now integrated into main.
- The frontend npm advisory scan is enforced in CI, as is an OSV check of the resolved Maven runtime dependencies. These scans are snapshots of known advisories, not a guarantee of security.
- [Full successful workflow](https://github.com/msrajput08/Real-Time-Collaborative-Workspace/actions/runs/48593753835): 10 backend tests, frontend checks, all three Docker services, Nginx proxy/SPA checks, Playwright (1 passed in 8.4 s), and restart persistence (workspace, task, chat, attachment bytes). This run precedes the Spring Boot 4.1.3 integration.
- [Original browser artifact](https://github.com/msrajput08/Real-Time-Collaborative-Workspace/actions/runs/48593753835/artifacts/16428756413): actual workspace, Kanban and chat screenshots, Playwright report and benchmark JSON.
- Benchmark from that run: GET `/api/projects/{id}/tasks` through Nginx, 25 tasks, 80 authenticated requests, 4 concurrent clients, 5 warmups, 4-CPU Linux runner. Median 29.80 ms; p95 48.23 ms; max 67.50 ms; 131.03 requests/s; 0 errors. This is a small CI workload, not a production capacity claim.
- [Spring Boot 4.1.3 main-branch run](https://github.com/msrajput08/Real-Time-Collaborative-Workspace/actions/runs/48594265152): 10 backend tests and frontend checks passed; OSV found zero known advisories among 105 resolved runtime packages. Docker build then failed because the offline cache was downloaded through a different Maven repository endpoint. Run 48595009002 confirmed that copied settings alone did not repair the offline cache. Docker now resolves dependencies online from the same official Maven Central endpoint as CI; the BuildKit cache is optional. The subsequent full CI succeeded; see the verified results below.

## Verified Spring Boot 4.1.3 full CI — 10 December 2026

[Successful run 48599103565](https://github.com/msrajput08/Real-Time-Collaborative-Workspace/actions/runs/48599103565), application/build commit [0bf7f5d](https://github.com/msrajput08/Real-Time-Collaborative-Workspace/commit/0bf7f5d965b4c431725e9224822fde3fe9d21c0c): all three CI jobs completed successfully, with no test bypass or weakened assertion.

| Check | Actual result |
| --- | --- |
| JUnit/Mockito | 7 passed |
| MySQL integration | 3 passed; zero failures, errors or skipped tests |
| npm clean install, lint, production build | Passed |
| npm advisory scan | 0 reported vulnerabilities |
| Maven OSV scan | 105 runtime packages, 0 findings |
| Docker Compose | All three services healthy |
| Nginx configuration, SPA and API proxy | Passed |
| Playwright two-user scenario | 1 passed (9.0 s) |
| Restart persistence | Workspace, task, chat and attachment bytes verified |
| Benchmark and artifact upload | Passed |

Measured board-read benchmark: 25 tasks, 80 authenticated GET requests through Nginx, 4 concurrent clients, 5 warmups, 4-CPU Linux runner. Median 27.74 ms, p95 40.06 ms, maximum 46.78 ms, 142.42 requests/s, 0 errors. This is a small CI workload, not a production capacity claim.

Evidence: [browser screenshots, report and benchmark JSON](https://github.com/msrajput08/Real-Time-Collaborative-Workspace/actions/runs/48599103565/artifacts/16430731332) and [backend reports](https://github.com/msrajput08/Real-Time-Collaborative-Workspace/actions/runs/48599103565/artifacts/16430032100). Security scans are snapshots of known advisories, not proof of absence of vulnerabilities.

Root cause of the preceding Docker failure: Maven's copied offline repository cache contained the parent POM but its repository identity metadata was incompatible with the Docker build's resolver context. Docker now resolves online from the same committed official Maven Central mirror as CI, with an optional native BuildKit cache; the copied host cache and forced offline mode were removed. Application source, dependency versions and test assertions were unchanged by this fix.

## Documentation
- [Architecture](docs/ARCHITECTURE.md)
- [API](docs/API.md)
- [Database](docs/DATABASE.md)
- [WebSocket](docs/WEBSOCKET.md)
- [Testing](docs/TESTING.md)
- [Interview guide](docs/INTERVIEW_GUIDE.md)
- [Resume](docs/RESUME.md)

## Known limitations
Single application instance and in-memory STOMP broker; no cross-instance event fanout or durable broker. Local-only default networking, not an internet-hardened deployment. JPA schema update is used for local development rather than versioned production migrations. File validation checks signatures and limits but is not antivirus scanning. Deleted task attachment files are cleaned after database commit; crashes or filesystem errors can still leave orphan files for manual cleanup. Project membership is organizational; workspace membership controls project access. No email delivery; share invitation codes manually. Frontend dependencies are pinned in the npm-generated package-lock.json; CI and Docker use npm ci. Actual test and screenshot status must be checked in Actions before claiming acceptance.
