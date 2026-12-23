# Contributing

## Workflow

1. For a new feature, write or update a short spec under `docs/features/` first.
2. Branch from `main`. Use a prefix such as `feat/`, `fix/` or `docs/`.
3. Keep pull requests small and focused.
4. Use [Conventional Commits](https://www.conventionalcommits.org/) (`feat:`, `fix:`, `docs:`, `chore:`).
5. Open a pull request. CI must pass before merge.

## Develop

| Task | Command | Needs |
| --- | --- | --- |
| API tests and format check | `cd api && mvn verify` | JDK 25, Maven, Docker |
| Fix Java formatting | `cd api && mvn spotless:apply` | JDK 25, Maven |
| Web dev server | `cd web && npm ci && npm run dev` | Node 24, a running API |
| Score the local models | `docker compose run --rm evals` | Docker |
| Report on the CI eval set | `EVAL_SET=ci EVAL_BASELINE=evals/baseline.json evals/run.sh` | JDK 25, Maven, Ollama |
| Record the demo video | `docker compose run --rm record-demo` | Docker |
| Demo checks | `cd demo && npm ci && npm run typecheck && npm run format:check && npm test` | Node 24 |
| End-to-end and accessibility tests | `AI_PROVIDER=fake docker compose up --build --detach --wait web && docker compose run --rm e2e` | Docker |
| E2E checks | `cd e2e && npm ci && npm run typecheck && npm run format:check && npm run test:unit` | Node 24 |
| Web checks | `cd web && npm run lint && npm run format:check && npm test && npm run build` | Node 24 |

The web dev server expects the API on port 8080. To run it, start a PostgreSQL with database, user and password `permitdesk`, then `cd api && mvn spring-boot:run`.

## Standards

- Behavior changes come with tests.
- UI changes meet the accessibility target in the [architecture overview](docs/architecture/overview.md#quality-targets).
- Significant design choices get a [decision record](docs/architecture/decisions/README.md).
- Never commit secrets or real personal data.

## AI-assisted development

AI tools are welcome. The author of a pull request is responsible for its content. Agent instructions live in [AGENTS.md](AGENTS.md).
