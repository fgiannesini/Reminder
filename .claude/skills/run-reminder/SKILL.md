---
name: run-reminder
description: Build, run, start, drive, screenshot and test the Reminder flashcard app (Spring Boot REST backend + vanilla JS page). Use to see a change working in the real app, try the UI or the /reminder/word API, or take a screenshot.
---

# Run Reminder

`.claude/skills/run-reminder/driver.mjs` starts a throwaway PostgreSQL container, the built jar and a headless Edge,
then executes commands read from stdin against the real page and API. It tears everything down at the end.

Verified on Windows 11 with Git Bash. Paths are relative to the repository root.

## Prerequisites

JDK 25, Node 22+ (the driver has no npm dependencies), Edge or Chrome, and Docker (Rancher Desktop here).

Start Docker if `docker info` fails. Rancher Desktop can answer once and then restart its daemon, so require a few
successes in a row:

```bash
docker info >/dev/null 2>&1 || rdctl start
ok=0; for i in $(seq 1 90); do docker info >/dev/null 2>&1 && ok=$((ok+1)) || ok=0; [ $ok -ge 4 ] && break; sleep 5; done; docker info --format '{{.ServerVersion}}'
```

Leave Rancher Desktop running when done, even if you started it: it is slow to start.

## Build

```bash
./gradlew bootJar
```

The driver runs `build/libs/Reminder-1.0.jar` and does not rebuild it. Static files are inside the jar, so rebuild
after any Java, HTML, JS or CSS change.

## Run (agent path)

```bash
node .claude/skills/run-reminder/driver.mjs <<'EOF'
theme light
ss start
right
ss matched
next
answer zzz
ss not-matched
size 390 844
theme dark
ss mobile-dark
console
quit
EOF
```

About 15 s. Screenshots and `app.log` land in `build/run-reminder/` (override with `RUN_OUT`). Open the PNGs with Read.
The exit code is 1 if any command printed `ERROR`.

| Command                      | Effect                                                                         |
|------------------------------|--------------------------------------------------------------------------------|
| `state`                      | Word, progress, header counts, feedback panel, error banner as JSON            |
| `answer <text>`              | Type into the input, press Enter, wait for the result (no text = empty answer) |
| `right`                      | Answer correctly (translation read from the database)                          |
| `translation`                | Print the expected answer for the current word                                 |
| `next`                       | Click "Suivant" (only after an answer)                                         |
| `reload`                     | Reload the page                                                                |
| `ss <name>`                  | Screenshot to `<name>.png`                                                     |
| `size <w> <h>`               | Viewport; widths under 600 emulate mobile                                      |
| `theme light\|dark`          | Emulate `prefers-color-scheme`                                                 |
| `click <selector>`           | Real mouse click                                                               |
| `eval <js>`                  | Evaluate in the page                                                           |
| `api <METHOD> <path> [json]` | Call the backend, e.g. `api GET /reminder/word/remaining`                      |
| `sql <query>`                | `psql` on the throwaway database (table `word`)                                |
| `console`                    | Browser console messages and exceptions                                        |
| `quit`                       | Stop everything (end of input does the same)                                   |

To reach a later learning phase without answering dozens of times, edit rows then reload. Due words are served first,
but one of 5 candidates is picked at random, so edit at least 20 rows:

```bash
node .claude/skills/run-reminder/driver.mjs <<'EOF'
sql update word set checked_count = 3, sm_repetitions = 7, interval_days = 100, ease_factor = 2.5, next_review = now() - interval '1 day' where word in (select word from word order by word limit 20)
reload
state
right
ss mastered
quit
EOF
```

## Run (human path)

```bash
docker run -d --rm --name reminder-manual-db -e POSTGRES_PASSWORD=run -p 127.0.0.1:55433:5432 postgres
until docker exec reminder-manual-db pg_isready -h 127.0.0.1 -U postgres; do sleep 1; done
POSTGRES_url=jdbc:postgresql://127.0.0.1:55433/postgres POSTGRES_username=postgres POSTGRES_password=run \
  java -jar build/libs/Reminder-1.0.jar
```

Open http://localhost:8080. Ctrl-C stops the app; then `docker rm -f reminder-manual-db`.

## Test

```bash
./gradlew test      # JUnit; integration tests use TestContainers, so Docker must be up
npm ci && npm test  # frontend unit tests (Vitest + happy-dom)
```

## Gotchas

- The app seeds and **deletes** rows at startup to match `dictionary.csv`. Never point a local run at a real database.
  The driver overrides `POSTGRES_*` for this reason.
- An answer one letter away is not graded: the panel says "Presque" and the next `answer` on the same word is the
  second attempt.
- Pressing Enter in the input again after a result re-grades the same card. This is intended (it recovers progress lost
  to a typo): not a bug to fix. Send `next` between two answers to grade two different cards.
- The word served is random among 5 candidates, and `next` can serve the same word again. Don't assert a specific word;
  use `right` rather than a hard-coded answer.
- The page follows the OS theme, so screenshots are dark on a dark-mode machine unless you send `theme light`.
- The header counts are refreshed after an answer, without blocking the UI. `answer` waits 300 ms for this.
- `POST /reminder/word/check` with an unknown `wordToLearn` returns 500.
- The web server answers before the startup seeding ends: on an empty database `/remaining` returns zeros for a few
  seconds. The driver waits for a non-zero count; do the same on the human path.
- The default port is 18080 (`RUN_APP_PORT`), the database port 55432 (`RUN_DB_PORT`). One driver at a time: the
  container name `reminder-run-db` is fixed.
- This runs the JVM jar. Production is the GraalVM native image (`Dockerfile`), which this driver does not exercise, so
  a missing hint in `NativeHints.java` will not show up here.

## Troubleshooting

- `FAILED Docker daemon unreachable`, right after `rdctl start` had succeeded once: the daemon was restarting. Run the
  wait loop in Prerequisites and retry.
- `Conflict. The container name "/reminder-run-db" is already in use`: another driver is running, or one was killed
  hard. If none is running: `docker rm -f reminder-run-db`.
