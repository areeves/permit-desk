# Contributing

## Workflow

1. For a new feature, write or update a short spec under `docs/features/` first.
2. Branch from `main`. Use a prefix such as `feat/`, `fix/` or `docs/`.
3. Keep pull requests small and focused.
4. Use [Conventional Commits](https://www.conventionalcommits.org/) (`feat:`, `fix:`, `docs:`, `chore:`).
5. Open a pull request. CI must pass before merge, once CI exists.

## Standards

- Behavior changes come with tests.
- UI changes meet the accessibility target in the [architecture overview](docs/architecture/overview.md#quality-targets).
- Significant design choices get a [decision record](docs/architecture/decisions/README.md).
- Never commit secrets or real personal data.

## AI-assisted development

AI tools are welcome. The author of a pull request is responsible for its content. Agent instructions live in [AGENTS.md](AGENTS.md).
