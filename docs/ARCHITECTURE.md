# Architecture

The backend uses a modular monolith under com.workspace: ApiController translates HTTP into validated Inputs records; AuthService, WorkspaceService, ProjectService, StorageService own behavior; Access enforces membership and roles; AccountRepository and Store wrap JPA; Model defines entities; Views maps DTOs; Events and SocketConfig implement realtime delivery; ErrorAdvice maps known errors.

The frontend uses React Router, context for session/notifications/socket invalidations, Axios REST calls, dnd-kit sortable cards and route-level pages. The API proxy keeps browser requests same-origin in Docker and Vite. Session storage is per tab and cleared on logout or expired JWT; do not deploy publicly without HTTPS and an XSS/security review.

## Roles
Owner: change admin/member roles, remove any non-owner, manage workspace, projects and invitations. Admin: manage workspaces/projects, invite and remove members (not other admins or owner). Member: create projects and collaborate on tasks/chat, leave workspace. Owner cannot leave or transfer ownership in this version. Project membership is descriptive, not an additional security boundary. Archive prevents writes except authorized restoration and leaving/removing memberships.

## Transactions and consistency
All service writes are transactional. READ_COMMITTED isolation ensures membership rechecks after locking see committed changes. A workspace row lock serializes membership and project/task changes; a project lock protects task positioning. Task @Version plus client version rejects stale writes, and version values are returned after flushing. Reorder changes sibling positions within a transaction. REST returns canonical DTOs. Socket events contain no sensitive domain payload and are emitted after commit. File uploads use generated storage keys and cleanup on transaction rollback; database and disk are not a single atomic storage system.

## Tradeoffs
The simple broker is suited to one JVM; horizontal deployment needs shared broker and storage. Bounded chat/activity/notification pagination; project and task lists load all workspace/project records, suitable for portfolio-scale boards. Some to-one associations use eager loading to make DTO mapping straightforward; explicit join fetches reduce common list query overhead, but no load-test/N+1 guarantee is claimed.
