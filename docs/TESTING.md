# Testing and verification

## Executable checks
- AuthServiceTest: invalid password, duplicate email and missing user (Mockito).
- AccessTest: unrelated user, member/admin distinction, owner authorization, archive checks.
- CollaborationIT: real HTTP and two separate authenticated STOMP clients, invitation, authorization, task assignment, task creation and movement, stale version rejection, comments, chat, notifications, removal and post-removal delivery prevention. A second integration scenario checks role changes, invitation reuse, attachment download/authorization and logout. A third scenario checks profile/password revocation, targeted invites, project membership, persistent reorder, simultaneous conflicting writes, checklist, dashboard totals, chat unread cursor, notification read-all, archive and task deletion. H2 default; CI supplies MySQL.
- Playwright collaboration.spec.js: independent browser contexts, signup, workspace join, project/task creation, live task receipt, drag, comments, chat, reload persistence. Produces screenshots from actual browser state.
- CI frontend lint/build and Docker Compose startup/browser job, including Nginx configuration, deep-link fallback, API authentication and proxied health/OpenAPI checks. A small benchmark exercises 80 authenticated board reads (25 tasks, four concurrent clients) after five warmups; the JSON report is uploaded with browser evidence. scripts/verify-persistence.sh registers a local account, creates a workspace/project/task/chat/attachment, restarts DB/backend and verifies the stored records and attachment bytes. CI pins Ubuntu 24.04 for a predictable supported browser environment. The original Playwright 1.51.1 could not install Chromium dependencies on the Ubuntu 26.04 default runner; Playwright was subsequently upgraded after npm advisory scanning.

Run `mvn verify` from backend (not just mvn test, which excludes IT). Use TEST_DB_URL/USER/PASSWORD to run against a disposable MySQL database; integration configuration uses create-drop, so never point it at real data. Frontend commands are in README. Browser test requires a running local stack.

## Verified audit results — 2026-12-10

- [Run 48593753835](https://github.com/msrajput08/Real-Time-Collaborative-Workspace/actions/runs/48593753835): backend 10 tests (7 unit, 3 real MySQL integration); frontend npm ci, npm audit, lint and build succeeded.
- [Run 48592230609](https://github.com/msrajput08/Real-Time-Collaborative-Workspace/actions/runs/48592230609): source-built Docker images started, MySQL/backend/frontend were healthy, Nginx configuration and proxy checks passed. Browser trace showed the assignee select locator timed out before submission. The corrected test uses the dialog's accessible combobox role; the prior failure is not counted as a passed browser test.
- [Run 48593810136](https://github.com/msrajput08/Real-Time-Collaborative-Workspace/actions/runs/48593810136): Spring Boot 4.1.3 upgrade passed Maven verify and OSV scan on the audit branch. The upgrade preserves Java 21, JPA/MySQL and STOMP. Maven Central returned HTTP 429 on earlier runs; the alternate official endpoint and CI dependency cache restored reproducible builds.
- [npm security diagnostic](https://github.com/msrajput08/Real-Time-Collaborative-Workspace/actions/runs/48591287818): zero npm advisories after upgrading Axios, React Router, Vite, ESLint and Playwright; npm audit now gates frontend CI. 
- [Full successful workflow](https://github.com/msrajput08/Real-Time-Collaborative-Workspace/actions/runs/48593753835): 10 backend tests, frontend checks, all three Docker services, Nginx proxy/SPA checks, Playwright (1 passed in 8.4 s), and restart persistence (workspace, task, chat, attachment bytes). This run precedes the Spring Boot 4.1.3 integration.
- [Original browser artifact](https://github.com/msrajput08/Real-Time-Collaborative-Workspace/actions/runs/48593753835/artifacts/16428756413): actual workspace, Kanban and chat screenshots, Playwright report and benchmark JSON.
- Benchmark from that run: GET `/api/projects/{id}/tasks` through Nginx, 25 tasks, 80 authenticated requests, 4 concurrent clients, 5 warmups, 4-CPU Linux runner. Median 29.80 ms; p95 48.23 ms; max 67.50 ms; 131.03 requests/s; 0 errors. This is a small CI workload, not a production capacity claim.
- [Spring Boot 4.1.3 main-branch run](https://github.com/msrajput08/Real-Time-Collaborative-Workspace/actions/runs/48594265152): 10 backend tests and frontend checks passed; OSV found zero known advisories among 105 resolved runtime packages. Docker build then failed because the offline cache was downloaded through a different Maven repository endpoint. Run 48595009002 confirmed that copying the same settings did not repair repository identity metadata. The Docker build now resolves dependencies online using the same committed Maven Central mirror as CI, with a native BuildKit cache rather than transplanted host Maven artifacts. No tests were removed. The subsequent full CI succeeded; see the verified results below.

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

## Remaining acceptance checks
Further manual coverage should include image/attachment restrictions beyond tested cases, keyboard navigation, mobile layouts, and scheduled deadline reminders. The integration and restart scenarios already cover the documented authorization, roles, archives, notification state, logout, simultaneous edits and persistence cases. CI/browser artifacts are linked from Actions; a written test is not evidence of a passing execution. No local Maven or Docker execution is claimed.
