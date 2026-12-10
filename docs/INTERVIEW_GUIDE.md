# Interview guide

Explain the source code in your own words. Do not claim production deployment, performance metrics or successful tests unless you can demonstrate them.

## 1. Why a modular monolith?
One deployable application keeps transactions and setup simple. Services separate authentication, workspace, projects and storage without distributed infrastructure.

## 2. Why use REST and WebSocket together?
REST performs authoritative validated writes and reads; STOMP distributes lightweight invalidation events to connected clients.

## 3. How does registration work?
AuthService normalizes email, checks uniqueness and stores a BCrypt hash. It returns a signed JWT and a user DTO.

## 4. Why BCrypt?
It is deliberately expensive and salted. The configured encoder uses cost 12; plaintext passwords are never stored.

## 5. What is in the JWT?
Issuer workspace, user ID as subject, issued/expiry times and account token version. It expires after eight hours.

## 6. How is JWT validated?
Spring Security NimbusJwtDecoder checks HS256 signature, issuer and timestamps, then compares the account's tokenVersion.

## 7. How is logout implemented?
AuthService increments tokenVersion. Future REST and outbound socket validation reject earlier tokens; the client clears session storage.

## 8. Why sessionStorage?
It isolates demo sessions by tab and avoids long-lived local storage. It is still readable by JavaScript; XSS prevention remains necessary.

## 9. How does Spring Security protect endpoints?
A stateless SecurityFilterChain permits signup/login and selected infrastructure endpoints, requires JWT elsewhere and delegates resource permissions to Access.

## 10. Why disable CSRF?
The application uses explicit Bearer headers rather than automatically sent authentication cookies. CORS restricts allowed browser origins.

## 11. How is IDOR prevented?
Access resolves resource ownership via project/workspace and checks membership before returning records or modifying them.

## 12. What roles exist?
OWNER, ADMIN and MEMBER. WorkspaceService restricts invitations, role changes and removal; an owner cannot be removed.

## 13. How do invitation codes work?
Random UUID, seven-day expiry, optional target account, single-use flag. Join uses row locks and a unique membership constraint.

## 14. Why DTOs?
Inputs records constrain writable fields and Views maps responses, preventing password leaks and circular entity serialization.

## 15. What does JPA do?
Entity mappings persist domain records and relations; Hibernate converts JPQL and changes to SQL. AccountRepository uses Spring Data JPA.

## 16. How are memberships modeled?
A Membership entity links account and workspace and stores role. A database unique pair prevents duplicate memberships.

## 17. Why transactional services?
A task change, activity and notification either commit together or roll back together. The service boundary defines the transaction.

## 18. What is optimistic locking?
Task has @Version. Hibernate increments it on updates; the API checks the client's version and rejects stale edits with 409.

## 19. Why also use pessimistic locks?
Workspace and project row locks serialize changes that affect related rows, such as membership removal and board reordering.

## 20. How does Kanban persist order?
Each task has status and position. Move places the task at the requested zero-based index and rewrites affected positions transactionally.

## 21. How are STOMP connections authenticated?
SocketConfig intercepts CONNECT, validates the bearer JWT and sets the authenticated principal.

## 22. How are subscriptions authorized?
Only the workspace-specific topic and own user queue are allowed. Access checks current membership before accepting a workspace subscription.

## 23. What about removed members with open sockets?
Outbound interceptor revalidates token and subscription workspace membership, blocking later deliveries.

## 24. Why publish after commit?
A rolled-back transaction must not produce an apparent successful update. Events uses transaction synchronization to emit afterCommit.

## 25. What happens on reconnect?
STOMP.js reconnects, subscribes again and triggers REST reload. Database state is canonical, not the event history.

## 26. How are duplicates handled?
The client keeps a bounded Set of event UUIDs. An event only invalidates data once while its ID is retained.

## 27. What is React context used for?
Provider shares user, workspace list, unread count, connection state, notification toast and refresh sequence.

## 28. How does a task form handle conflict?
It retains a draft with its version and displays a warning if a newer server version arrives. Save may receive 409; reload is explicit.

## 29. How are chat messages paginated?
The query uses an optional before ID and retrieves up to 50 newest rows, avoiding offset drift in live messages.

## 30. How is unread chat calculated?
A per-user workspace cursor stores lastReadId; the query counts newer messages from other users.

## 31. How are deadline notices deduplicated?
A scheduled scan uses a unique key combining task, assignee and deadline to avoid repeated reminders for the same date.

## 32. How is file access protected?
StorageService validates size, allowlisted extensions and basic signatures, uses a generated key, and checks task workspace membership on download.

## 33. What does the dashboard calculate?
Counts, status distribution, overdue dates, completion percentage and progress are computed from persisted task/project records.

## 34. What does Docker Compose provide?
Three services, health checks, persistent MySQL and attachment volumes, local ports and environment-based credentials.

## 35. How is the project tested?
Mockito tests validate auth/access, a full server integration test uses REST and STOMP, and Playwright exercises two browser contexts. Check CI for actual results.

## 36. How would you scale it?
Replace the in-process broker with a shared broker and disk with authorized shared storage, add migrations, observability and load tests. These are future changes, not implemented claims.
