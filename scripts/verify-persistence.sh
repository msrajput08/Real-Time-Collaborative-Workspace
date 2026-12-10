#!/usr/bin/env bash
set -euo pipefail
# Run only against a disposable local demonstration stack.
base=http://127.0.0.1:3000/api
suffix="$(date +%s)-$RANDOM"
session="$(curl -fsS -H 'Content-Type: application/json' -d "{\"name\":\"Persistence test\",\"email\":\"restart-$suffix@example.test\",\"password\":\"local-ci-test-only\"}" "$base/auth/register")"
token="$(jq -er '.token' <<< "$session")"
auth=(-H "Authorization: Bearer $token")
json=(-H 'Content-Type: application/json')
wid="$(curl -fsS "${auth[@]}" "${json[@]}" -d '{"name":"Restart verification","description":"Persistence"}' "$base/workspaces" | jq -er '.id')"
pid="$(curl -fsS "${auth[@]}" "${json[@]}" -d '{"name":"Restart project","description":""}' "$base/workspaces/$wid/projects" | jq -er '.id')"
tid="$(curl -fsS "${auth[@]}" "${json[@]}" -d '{"title":"Persisted task","description":"","labels":"","status":"TODO","priority":"HIGH","version":0}' "$base/projects/$pid/tasks" | jq -er '.id')"
curl -fsS "${auth[@]}" "${json[@]}" -d '{"body":"Persisted chat"}' "$base/workspaces/$wid/chat" >/dev/null
tmp="$(mktemp)"
trap 'rm -f "$tmp"' EXIT
printf 'Persisted attachment' > "$tmp"
curl -fsS "${auth[@]}" -F "file=@$tmp;filename=restart.txt;type=text/plain" "$base/tasks/$tid/attachments"
aid="$(curl -fsS "${auth[@]}" "$base/tasks/$tid" | jq -er '.attachments[0].id')"
docker compose restart db backend
docker compose up -d --wait --wait-timeout 180
curl -fsS "${auth[@]}" "$base/workspaces/$wid" | jq -e '.name == "Restart verification"'
curl -fsS "${auth[@]}" "$base/tasks/$tid" | jq -e '.task.title == "Persisted task"'
curl -fsS "${auth[@]}" "$base/workspaces/$wid/chat" | jq -e '.[0].body == "Persisted chat"'
curl -fsS "${auth[@]}" "$base/attachments/$aid" | cmp - "$tmp"
echo "PERSISTENCE_VERIFIED: workspace, task, chat, attachment bytes after database/backend restart"
