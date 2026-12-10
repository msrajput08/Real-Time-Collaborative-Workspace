# REST API

Base URL /api. JSON bodies, Authorization: Bearer TOKEN on all endpoints except register/login. Swagger UI: /swagger-ui/index.html (backend port 8080). OpenAPI: /v3/api-docs. 400 invalid input, 401 missing/invalid JWT, 403 unauthorized, 404 missing resource, 409 conflicts, 413 oversized upload. File uploads use multipart field file. IDs are numeric.

| Method | Path | Body / purpose |
|---|---|---|
| POST | /auth/register | name,email,password |
| POST | /auth/login | email,password |
| POST | /auth/logout | revoke user's tokens |
| GET/PUT | /profile | get or update name |
| PUT | /profile/password | current,next |
| POST | /profile/avatar | image upload |
| GET | /users/{id}/avatar | authorized download |
| GET/POST | /workspaces | list/create (name,description) |
| GET/PUT | /workspaces/{wid} | details/update name,description,archived |
| GET | /workspaces/{wid}/members | users and roles |
| POST | /workspaces/{wid}/invitations | email optional |
| POST | /workspaces/join | code |
| PUT/DELETE | /workspaces/{wid}/members/{id} | role or remove/leave |
| GET/POST | /workspaces/{wid}/projects | list/create |
| GET/PUT | /projects/{pid} | name,description,startDate,deadline,archived |
| GET/POST | /projects/{pid}/members | list/add userId |
| GET/POST | /projects/{pid}/tasks | list/create |
| GET/PUT/DELETE | /tasks/{tid} | details/edit/delete (?version=N) |
| PATCH | /tasks/{tid}/move | status,index,version |
| POST | /tasks/{tid}/comments | body |
| POST | /tasks/{tid}/checklist | text,done |
| PUT/DELETE | /tasks/{tid}/checklist/{cid} | update/remove |
| POST | /tasks/{tid}/attachments | multipart file |
| GET | /attachments/{aid} | authorized download |
| GET | /my-tasks | assigned tasks |
| GET | /dashboard | optional workspaceId/projectId |
| GET | /workspaces/{wid}/activity | projectId,taskId,page optional |
| GET/POST | /workspaces/{wid}/chat | before optional / body |
| PUT | /workspaces/{wid}/chat/read | last query parameter |
| GET | /workspaces/{wid}/chat/unread | unread count |
| GET | /notifications | page optional |
| GET | /notifications/unread | unread count |
| PUT | /notifications/{id} | read boolean |
| PUT | /notifications/read-all | mark all read |

## Example
```bash
curl -X POST http://localhost:8080/api/auth/register \
 -H 'Content-Type: application/json' \
 -d '{"name":"Demo User","email":"demo@example.test","password":"a-local-test-password"}'
# Copy the returned token to a shell variable TOKEN (do not commit it).
curl -X POST http://localhost:8080/api/workspaces \
 -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
 -d '{"name":"Engineering","description":"A local demo"}'
```

Task create/update JSON:
```json
{"title":"Build API","description":"Add tests","labels":"backend,qa","priority":"HIGH","status":"TODO","deadline":null,"assigneeId":null,"version":0,"archived":false}
```
For update and move, use version from the latest task response. Index is zero-based in the destination active column after removing the dragged task. Status values TODO, IN_PROGRESS, REVIEW, DONE; priorities LOW, MEDIUM, HIGH, URGENT.
