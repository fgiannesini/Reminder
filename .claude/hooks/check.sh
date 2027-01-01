#!/usr/bin/env bash
# Stop hook: tests for uncommitted changes. Exit 2 sends the errors back to Claude.
# The Java tests need Docker: without it they are only compiled, and the user is told.

# Already sent back once: let Claude stop, to avoid a loop.
grep -q '"stop_hook_active": *true' && exit 0

cd "$CLAUDE_PROJECT_DIR" || exit 0

changed() {
  [ -n "$(git status --porcelain -- "$@")" ]
}

run() {
  local output
  output=$("$@" 2>&1) && return
  printf '%s failed:\n%s\n' "$*" "$(grep -A 5 -E 'FAILED|error:' <<<"$output" | head -n 40)" >&2
  printf '%s\n' "$(tail -n 20 <<<"$output")" >&2
  if grep -qE 'Rule violated|exceed global threshold' <<<"$output"; then
    printf 'Couverture en baisse : ajoute des tests, ne change pas le seuil sans l’accord de l’utilisateur.\n' >&2
    [ "$1" = ./gradlew ] &&
      awk -F, 'NR > 1 && $6 + $8 > 0 { printf "%s.%s : %d ligne(s), %d branche(s) non couverte(s)\n", $2, $3, $8, $6 }' \
        build/reports/jacoco/test/jacocoTestReport.csv >&2
  fi
  exit 2
}

warning=

if changed src/main/java src/main/resources/application.yml src/main/resources/dictionary.csv \
  src/test/java src/test/resources '*.gradle.kts' gradle gradle.properties; then
  if docker info >/dev/null 2>&1; then
    run ./gradlew check --console=plain
  else
    run ./gradlew compileJava compileTestJava --console=plain
    warning='Docker est arrêté : les tests Java n’ont pas été lancés (rdctl start).'
  fi
fi

if changed src/main/resources/static src/test/js src/test/resources/contract package.json package-lock.json vitest.config.js; then
  run npm test
fi

[ -n "$warning" ] && printf '{"systemMessage": "%s"}\n' "$warning"
exit 0
