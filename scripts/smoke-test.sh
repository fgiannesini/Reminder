#!/usr/bin/env bash
# Starts the native image against a throwaway PostgreSQL and calls the real API.
# Usage: scripts/smoke-test.sh <image>
set -euo pipefail

image=$1
suffix=$$
network=reminder-smoke-$suffix
database=reminder-smoke-db-$suffix
app=reminder-smoke-app-$suffix
port=${SMOKE_PORT:-18000}
base=http://127.0.0.1:$port

cleanup() {
  status=$?
  if [ "$status" -ne 0 ]; then
    docker logs "$app" 2>&1 | tail -n 60 || true
  fi
  docker rm -f "$app" "$database" >/dev/null 2>&1 || true
  docker network rm "$network" >/dev/null 2>&1 || true
}
trap cleanup EXIT

get() {
  curl --fail --silent --show-error "$base$1"
}

docker network create "$network" >/dev/null
docker run -d --name "$database" --network "$network" -e POSTGRES_PASSWORD=smoke postgres >/dev/null
# -h 127.0.0.1: the image's temporary init server only listens on the socket
timeout 60 bash -c "until docker exec $database pg_isready -h 127.0.0.1 -U postgres >/dev/null 2>&1; do sleep 1; done"

docker run -d --name "$app" --network "$network" -p "127.0.0.1:$port:8000" \
  -e PORT=8000 \
  -e "POSTGRES_url=jdbc:postgresql://$database:5432/postgres" \
  -e POSTGRES_username=postgres \
  -e POSTGRES_password=smoke \
  "$image" >/dev/null

# The dictionary is loaded before the application answers successfully
timeout 120 bash -c "until curl --fail --silent $base/reminder/word/next >/dev/null; do sleep 1; done"

get / | grep -q 'word-to-learn-span'
get /js/main.js >/dev/null
get /vendor/beer.min.css >/dev/null

word=$(get /reminder/word/next)
echo "next: $word"
id=$(grep -oE '"id":[0-9]+' <<<"$word" | cut -d: -f2)
grep -q '"value":"' <<<"$word"
grep -q '"phase":"' <<<"$word"

answer=$(curl --fail --silent --show-error -H 'Content-Type: application/json' \
  -d "{\"id\":$id,\"proposedTranslation\":\"zzz\",\"secondAttempt\":false}" \
  "$base/reminder/word/check")
echo "check: $answer"
grep -q '"matching":"NOT_MATCHED"' <<<"$answer"
grep -q '"realTranslation":"' <<<"$answer"

get /reminder/word/remaining | grep -qE '"countToLearn":[1-9]'

echo "Smoke test passed"
