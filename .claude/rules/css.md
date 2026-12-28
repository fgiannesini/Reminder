---
paths:
  - "src/main/resources/static/css/app.css"
---

# BeerCSS first

Use what BeerCSS already provides before writing any custom CSS.

1. Look in `src/main/resources/static/vendor/beer.min.css` for a class, element style or variable that does the job.
2. If one exists, apply it in the HTML or JS rather than redoing it in `app.css`.
3. Write custom CSS only for what BeerCSS cannot do, and reuse its variables (`--speed1` to `--speed4`, `--primary`,
   `--surface`, ...) instead of hard-coded values.

Never edit `beer.min.css`.
