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

`evals/` holds synthetic descriptions and certificates, each with expected values and planted defects. A script scores field accuracy and defects caught or missed; see [evals/README.md](../../evals/README.md). The baseline and the CI run described below are not built yet.

- Runs when prompts, models or extraction code change, and on demand.
- Fails if scores drop below a recorded baseline.
- Runs the local model in CI, so it needs no secret. It is slow on hosted runners, so the CI set stays small.

## CI (GitHub Actions)

On every pull request: format and lint (Spotless, ESLint, Prettier), build, tests, and a Compose smoke test, and the checks for the demo recorder. A separate workflow records the demo video with the fake AI provider; see [demo.md](../demo.md). Dependabot proposes updates. Code scanning is turned on in the repository settings. AI review comments on pull requests are advisory; a person approves.
