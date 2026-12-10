# Testing and verification

## Executable checks
- AuthServiceTest: invalid password, duplicate email and missing user (Mockito).
- AccessTest: unrelated user, member/admin distinction, owner authorization, archive checks.
- CollaborationIT: real HTTP and two separate authenticated STOMP clients, invitation, authorization, task assignment, task creation and movement, stale version rejection, comments, chat, notifications, removal and post-removal delivery prevention. A second integration scenario checks role changes, invitation reuse, attachment download/authorization and logout. A third scenario checks profile/password revocation, targeted invites, project membership, persistent reorder, simultaneous conflicting writes, checklist, dashboard totals, chat unread cursor, notification read-all, archive and task deletion. H2 default; CI supplies MySQL.
- Playwright collaboration.spec.js: independent browser contexts, signup, workspace join, project/task creation, live task receipt, drag, comments, chat, reload persistence. Produces screenshots from actual browser state.
- CI frontend lint/build and Docker Compose startup/browser job, including Nginx configuration, deep-link fallback, API authentication and proxied health/OpenAPI checks. A small benchmark exercises 80 authenticated board reads (25 tasks, four concurrent clients) after five warmups; the JSON report is uploaded with browser evidence. scripts/verify-persistence.sh registers a local account, creates a workspace/project/task/chat/attachment, restarts DB/backend and verifies the stored records and attachment bytes. CI pins Ubuntu 24.04 because Playwright 1.51.1 cannot install Chromium dependencies on the Ubuntu 26.04 default runner.

Run `mvn verify` from backend (not just mvn test, which excludes IT). Use TEST_DB_URL/USER/PASSWORD to run against a disposable MySQL database; integration configuration uses create-drop, so never point it at real data. Frontend commands are in README. Browser test requires a running local stack.

## Remaining acceptance checks
Manually verify image/attachment upload restrictions and download authorization, keyboard navigation, role changes, archives, deadlines, mobile layouts, notification read state, restart persistence (stop/start Compose without deleting volumes), logout behavior, and simultaneous edits. CI/browser artifacts are linked from Actions; a written test is not evidence of a passing execution. No local Maven or Docker execution is claimed.
