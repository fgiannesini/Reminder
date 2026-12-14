# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Commands

```bash
# Frontend (Node, dev/test only; the app itself needs no Node at runtime)
npm run vendor       # after bumping beercss: copy beer.min.css to static/vendor, then commit it

# Build the GraalVM native image (needs Docker, ~13 min, 8 GB RAM advised)
docker build -t reminder-native:local .
```

The application requires a PostgreSQL database. Set these environment variables before running:

- `POSTGRES_url` — JDBC URL
- `POSTGRES_username`
- `POSTGRES_password`

Integration tests spin up PostgreSQL automatically via TestContainers — no manual DB setup needed for tests.

## Architecture

- `js/view.js` is the only DOM access.
- Never edit `vendor/beer.min.css` by hand; `npm run vendor` generates it.
- Domain classes have no framework dependencies.

**REST API** (`/reminder/word/`):

- `POST /check` — evaluates a translation attempt; returns `MATCHED`, `CLOSED`, `ALMOST`, or `NOT_MATCHED`. `ALMOST`
  (one letter away,
  words of 4 letters or more) on a first attempt saves nothing and hides the translation; the client then sends
  `secondAttempt: true`, which is graded (`ALMOST` becomes `NOT_MATCHED`). The logic lives in
  `Dictionary.check` (find → match → respond → update, returns a `CheckResult`); the controller method is
  `@Transactional` to avoid a second `SELECT` before the `UPDATE`

`/next` and `/check` return the word's `Progress` (`phase`, `step`, `total`, `intervalDays`, from `Word.progress()`).
The backend sends facts only; the frontend writes the sentences (`progressMessage` in `state.js`).

**Duplicate words:** on CSV load, each entry is stored twice — `word→translation` and `translation→word` — so both
directions are practiced.

**Cards:** one `word` row per direction, identified by `id` (the same word can have several cards, e.g. two French
meanings); `(word, translation)` is unique. `dictionary.csv` takes two optional columns
(`pt;fr;pt sentence;fr sentence`,
European Portuguese, no `;` or `"`). A word shared by several cards needs sentences to tell them apart; no
parentheses in the CSV. `Dictionary.load` syncs cards and sentences with the database at startup.

**`RecentWordsWindow`:** sliding window of 50 recently-seen `wordToLearn` values. `next()` filters out candidates whose
`translation` matches any recent `wordToLearn`, preventing showing the inverse of a word seen in the last 50 turns. If
that leaves no candidate, it queries again without exclusion.

**Deployment:** Koyeb runs the `ghcr.io/<owner>/reminder:latest` Docker image (port 8000, `POSTGRES_*` variables set in
Koyeb). Native hints live in `web/NativeHints.java`: any new reflection,
resource or serialized DTO may need a hint. Startup is ~0.5 s native versus ~16 s on the JVM.
