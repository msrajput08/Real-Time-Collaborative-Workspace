# Realtime protocol

Endpoint: /ws (native WebSocket, STOMP 1.2). Connect with STOMP header Authorization: Bearer JWT. SocketConfig decodes tokens and assigns the user principal from the JWT subject.

Allowed subscriptions:
- /topic/workspaces/{workspaceId} — only a current member.
- /user/queue/notifications — private user destination.

Other subscriptions and all STOMP SEND frames are rejected. Use REST for writes. Outbound frames revalidate token and membership, so removing a user also prevents subsequent workspace deliveries on existing subscriptions.

```mermaid
sequenceDiagram
 participant A as User A
 participant API as REST service
 participant DB as MySQL
 participant ST as STOMP broker
 participant B as User B
 A->>API: PATCH task move with version
 API->>DB: Authorize, lock, check version, update
 DB-->>API: Commit
 API->>ST: TASK event after commit
 API-->>A: Updated task DTO
 ST-->>B: Event ID and kind
 B->>API: GET latest board
 API-->>B: Canonical task list
```

Events are invalidation hints with eventId and kind (TASK, COMMENT, CHAT, ACTIVITY, NOTIFICATION). React keeps a bounded set of event IDs, refreshes active resources and reconnects automatically. On reconnect the client reloads canonical REST data rather than replaying ephemeral frames. Conflicting task versions return HTTP 409; an open task draft is retained until the user loads the latest version.

The built-in broker is not durable and is limited to one backend process. It does not guarantee exactly-once delivery; database reads provide the source of truth. Outbound membership checks favor security over throughput.
