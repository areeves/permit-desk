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

`evals/` holds synthetic descriptions and certificates, each with expected values and planted defects. A script scores field accuracy and defects caught or missed.

- Runs when prompts, models or extraction code change, and on demand.
- Fails if scores drop below a recorded baseline.
- Uses a real model, so it needs a repository secret and is skipped for forks.

## CI (GitHub Actions)

On every pull request: format and lint, build, tests, and container build. Dependabot and code scanning are enabled. AI review comments on pull requests are advisory; a person approves.
