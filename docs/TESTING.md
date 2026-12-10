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
- Latest combined main-branch CI results, browser screenshots, restart persistence and benchmark JSON must be checked in Actions; do not infer them from test definitions.

## Remaining acceptance checks
Manually verify image/attachment upload restrictions and download authorization, keyboard navigation, role changes, archives, deadlines, mobile layouts, notification read state, restart persistence (stop/start Compose without deleting volumes), logout behavior, and simultaneous edits. CI/browser artifacts are linked from Actions; a written test is not evidence of a passing execution. No local Maven or Docker execution is claimed.
