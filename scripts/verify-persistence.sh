#!/usr/bin/env bash
set -euo pipefail
# Run only against the local disposable demonstration stack.
base=http://localhost:8080/api
suffix="$(date +%s)-$RANDOM"
session="$(curl -fsS -H 'Content-Type: application/json' -d "{\"name\":\"Persistence test\",\"email\":\"restart-$suffix@example.test\",\"password\":\"local-ci-test-only\"}" "$base/auth/register")"
token="$(jq -er '.token' <<< "$session")"
wid="$(curl -fsS -H "Authorization: Bearer $token" -H 'Content-Type: application/json' -d '{"name":"Restart verification","description":"Persistence"}' "$base/workspaces" | jq -er '.id')"
docker compose restart db backend
docker compose up -d --wait --wait-timeout 180
curl -fsS -H "Authorization: Bearer $token" "$base/workspaces/$wid" | jq -e '.name == "Restart verification"'
echo "Workspace persisted after database and backend restart."
