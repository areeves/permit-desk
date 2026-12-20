# Testing and CI

## Tests

| Layer | Tools | Covers |
| --- | --- | --- |
| Unit | JUnit | routing, transitions, certificate comparisons |
| Integration | Spring Boot Test, Testcontainers | API, authorization, migrations |
| Frontend | Vitest, Testing Library | components and forms |
| End to end | Playwright, axe | the main path and automated accessibility checks |

Automated accessibility checks catch only some problems, so main screens also get a manual pass.

## AI evaluation

`evals/` holds synthetic descriptions and certificates, each with expected values and planted defects. A script scores field accuracy and defects caught or missed; see [evals/README.md](../../evals/README.md).

- Runs in its own workflow (`evals.yml`) when prompts, model settings, extraction code or the evaluation itself change, and on demand.
- Scores `qwen3.5:4b` on the small set in `evals/ci-set.json` (six cases each of drafts and certificates), so the run stays short on hosted runners.
- Reports only. It never fails on a score. Two runs scored drafts at 59% against a recorded baseline of 69%, with the same misses both times, and the cause is not known: it may be the baseline runs or a difference in a single fresh run. One empty model answer also moves a score by about 15 points. The run fails only if it cannot run at all.
- The report is on the summary page of the run: found when present and invented when absent, for drafts and certificates, each beside the scores in `evals/baseline.json`, then every miss. The text reports are attached to the run as `eval-reports`.
- The baseline is the median of five runs, recorded with `evals/record-baseline.sh`. Record it again when the prompts or the model change on purpose.
- Runs the local model in the job, so it needs no secret.

## CI (GitHub Actions)

On every pull request: format and lint (Spotless, ESLint, Prettier), build, tests, and a Compose smoke test, and the checks for the demo recorder. A separate workflow records the demo video with the fake AI provider; see [demo.md](../demo.md). Dependabot proposes updates. Code scanning is turned on in the repository settings. AI review comments on pull requests are advisory; a person approves.
