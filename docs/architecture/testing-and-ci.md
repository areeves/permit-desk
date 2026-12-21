# Testing and CI

## Tests

| Layer | Tools | Covers |
| --- | --- | --- |
| Unit | JUnit | routing, transitions, certificate comparisons |
| Integration | Spring Boot Test, Testcontainers | API, authorization, migrations |
| Frontend | Vitest, Testing Library | components and forms |
| End to end | Playwright, axe | the main path and automated accessibility checks, see [below](#end-to-end-and-accessibility) |

Automated accessibility checks catch only some problems. The summary of the end-to-end run lists what they do not cover.

## End to end and accessibility

`e2e/` drives the running app in Chromium, with the fake AI provider, and scans each main screen with axe.

- **Run it:** `AI_PROVIDER=fake docker compose up --build --detach --wait web`, then `docker compose run --rm e2e`. Results and `summary.md` go to `e2e/out/`.
- **Flows covered:**
  - Sign-in: the page, a refused sign-in announced as an alert, and signing in by keyboard alone.
  - An applicant's refused submit: the list of problems takes focus, and a link in it moves focus to its control.
  - An applicant describes an event, attaches documents and submits.
  - The coordinator routes the application to departments.
  - A reviewer sees it in their queue and approves it, and the other departments approve too.
  - The coordinator issues the permit by keyboard, and focus moves to the permit heading.
  - The applicant sees in the history that the permit was issued.
- **Not yet covered:** rejections, change requests, resubmission and a refused issue.
- **Shared steps:** the sign-in and applicant steps, and the sample people, event and documents, come from the demo recorder in `demo/src`. The tests run them without pauses and without the caption bar. The coordinator and reviewer tests have short drivers of their own, because they scan the screen between steps.
- **What fails the run:** serious and critical axe findings, from the WCAG 2.0 to 2.2 A and AA rules. Axe's best-practice rules also run. Moderate and minor findings, and rules axe could not decide, are listed in the summary and do not fail it.
- **The summary:** `summary.md` is added to the run's page in GitHub as lists. It ends with what the run does not cover.
- **When it runs:** the `E2E` workflow runs on request and on pull requests that change `web/`, `demo/`, `e2e/` or `compose.yaml`. The checks that need no running app (types, format, and the unit tests of the report) run in the `e2e` job of CI on every pull request. A failed run attaches traces and screenshots as `e2e-results`.
- **Versions:** `@playwright/test` in `e2e/package.json`, `playwright` in `demo/package.json` and the image tag in both Dockerfiles must match. Dependabot is told to leave them alone.
- **Data:** the tests use the seeded demo accounts. The event date is random, so a database that already holds earlier runs is fine.

## AI evaluation

`evals/` holds synthetic descriptions and certificates, each with expected values and planted defects. A script scores field accuracy and defects caught or missed; see [evals/README.md](../../evals/README.md).

- Runs in its own workflow (`evals.yml`) when prompts, model settings, extraction code or the evaluation itself change, and on demand.
- Scores `qwen3.5:4b` on the small set in `evals/ci-set.json` (six cases each of drafts and certificates), so the run stays short on hosted runners.
- Reports only. It never fails on a score. Two runs scored drafts at 59% against a recorded baseline of 69%, with the same misses both times, and the cause is not known: it may be the baseline runs or a difference in a single fresh run. One empty model answer also moves a score by about 15 points. The run fails only if it cannot run at all.
- The report is on the summary page of the run: found when present and invented when absent, for drafts and certificates, each beside the scores in `evals/baseline.json`, then every miss. The text reports are attached to the run as `eval-reports`.
- The baseline is the median of five runs, recorded with `evals/record-baseline.sh`. Record it again when the prompts or the model change on purpose.
- Runs the local model in the job, so it needs no secret.

## CI (GitHub Actions)

On every pull request: format and lint (Spotless, ESLint, Prettier), build, tests, and a Compose smoke test, and the checks for the demo recorder and the end-to-end package. A separate workflow records the demo video with the fake AI provider; see [demo.md](../demo.md). Another runs the end-to-end tests; see [above](#end-to-end-and-accessibility). Dependabot proposes updates. Code scanning is turned on in the repository settings. AI review comments on pull requests are advisory; a person approves.
