# Database

MySQL 8.4, Hibernate JPA. The Model class contains annotated static entities with generated primary keys and createdAt fields. Hibernate creates/updates local tables from entity metadata on first startup. No manual table creation is necessary after creating the database. A production deployment should replace ddl-auto=update with reviewed versioned migrations.

| Table | Purpose |
|---|---|
| accounts | unique email, BCrypt hash, session version, avatar metadata |
| workspaces | name, description, archived |
| memberships | workspace/account FK, unique pair, role |
| invitations | workspace, optional target, unique random code, expiry, used |
| projects | workspace FK, dates, archived |
| project_members | project/account unique pair |
| tasks | project FK, optional assignee, status, priority, deadline, position, version |
| checklist_items | task FK, text, done |
| task_comments | task/author FK, body |
| attachments | task/author FK, original name, storage key, type, size |
| chat_messages | workspace/author FK, message |
| chat_cursors | workspace/account unique pair, last read ID |
| notifications | account FK, optional workspace/task IDs, read, dedup key |
| activities | workspace/project/task IDs, actor display name, action, timestamp |

Important indexes: membership account, project workspace, task project/status/position and assignee, comments task, chat workspace/id, notifications account/read, activity workspace/project plus id. Task version protects concurrent changes. Activities intentionally retain scalar identifiers so task deletion does not erase the audit trail. File contents live in a Docker volume; only metadata is in MySQL. Named volumes persist across normal stop/start.

No seed credentials are bundled. The optional dev-seed profile requires an explicit DEMO_PASSWORD. Register sample users using the UI or API otherwise. Integration tests create their own records in a disposable database.
