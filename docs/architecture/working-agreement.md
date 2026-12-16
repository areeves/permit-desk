# Working agreement for agent-written changes

## Process

- One slice of work per branch and pull request. A person reviews and merges; agents never merge.
- Prefer many small files over a few large ones.
- Open the pull request as a draft, because CI runs only on pull requests and on pushes to `main`. Mark it ready when CI is green.
- Say in the pull request where code and docs disagreed and which one changed. List new open questions there too.
- Commit messages and pull request descriptions end with the attribution lines the agent's environment specifies.

## Backend conventions

- Role access is by URL prefix, set in `SecurityConfig`: `/api/v1/applications/**` for applicants, `/api/v1/coordinator/**` for coordinators and `/api/v1/reviewer/**` for reviewers.
- Other packages call a module's service, never its repository.
- Request flags are `Boolean`, not `boolean`: Jackson 3 answers 400 for a missing primitive.
- Model calls go through Spring AI's `ChatClient`, with the expected output declared as a record. Untrusted text is passed without template parameters.
- Code is formatted by Spotless (google-java-format, AOSP style); CI fails on any difference.

## Frontend conventions

- The accessibility target is [WCAG 2.2 AA](overview.md#quality-targets). Library components do not cover it alone: a refused form lists each problem, links it to its control and moves focus to the list.
- MUI components with `sx` for one-off styling. Repeated styles may drift between views, so shared styled components or a theme should replace them once a pattern appears in three or more places.

## When Maven or Docker cannot run locally

CI is then the only check for the Java side. To get formatting fixes without a local Maven:

1. In a draft pull request, temporarily add two steps to the `api` job before `mvn verify`: `mvn -B -ntp -q spotless:apply -DskipTests`, then `git diff | sed 's/^/PATCH|/'`.
2. Read the job log with `gh api repos/areeves/permit-desk/actions/jobs/<job id>/logs` and keep the lines containing `PATCH|`, without that prefix.
3. `git apply` them, restore `ci.yml`, and push.

Other notes: `gh pr` uses GraphQL, which may be blocked, so use `gh api` REST calls (`POST .../pulls/<n>/ccr/ready_for_review` marks a draft ready). A failed CI job cannot always be re-run; push an empty commit instead.

## Next slice: synthetic data set and scoring script (M4)

Starting point, to be confirmed in the pull request:

- Add `evals/` with synthetic descriptions and certificate texts, each with expected values and planted defects. See [Testing and CI](testing-and-ci.md#ai-evaluation).
- Add a script that runs them through the Ollama adapter and reports field accuracy and defects caught or missed. The CI gate is a later slice.
- Use it to compare the 4B model with 2B. The Ollama adapter has only been tested against a stub server so far.
- Check [open-questions.md](../roadmap/open-questions.md) before building.
