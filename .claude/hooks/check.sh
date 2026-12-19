#!/usr/bin/env bash
# Stop hook: fast checks on uncommitted changes. Exit 2 sends the errors back to Claude.
# Docker-based tests (./gradlew test) are left to CI.

# Already sent back once: let Claude stop, to avoid a loop.
grep -q '"stop_hook_active": *true' && exit 0

cd "$CLAUDE_PROJECT_DIR" || exit 0

changed() {
  [ -n "$(git status --porcelain -- "$@")" ]
}

run() {
  local output
  output=$("$@" 2>&1) && return
  printf '%s failed:\n%s\n' "$*" "$(tail -n 40 <<<"$output")" >&2
  exit 2
}

if changed src/main/java src/test/java '*.gradle.kts' gradle; then
  run ./gradlew compileJava compileTestJava -q
fi

if changed src/main/resources/static src/test/js package.json vitest.config.js; then
  run npm test
fi

exit 0
