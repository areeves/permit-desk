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

## Next slice: end-to-end and accessibility tests

Test the main path in a browser and scan each main screen for accessibility problems. See [testing and CI](testing-and-ci.md) and the [quality targets](overview.md#quality-targets).

- The tools are already chosen: Playwright and axe. The demo recorder (`demo/`) already drives the main path, so look at what it can share before writing a second driver.
- Automated checks catch only some problems. The manual accessibility pass is a separate item in the roadmap; this slice only prepares for it.
- Undecided, so ask before building: which flows the first tests cover, which axe findings fail the run (all, or serious and critical only), and whether it runs on every pull request or only when `web/` changes.

Done before this: the evaluation report. The `Evals` workflow scores `qwen3.5:4b` on the small set in `evals/ci-set.json` and shows the scores beside `evals/baseline.json` on the summary page of the run. It never fails on a score, because a limit on six cases per kind failed at random; see [AI evaluation](testing-and-ci.md#ai-evaluation) and [evals/README.md](../../evals/README.md#the-report-in-ci). A gate can return if the set grows enough to make scores steady. Every suggestion request and certificate check is also kept as history ([AI integration](ai.md#history)); nothing reads that history for a report yet.

Separate follow-up: the demo recorder shows the certificate check in [pull request 39](https://github.com/areeves/permit-desk/pull/39), which is waiting for review. Remove this note when it merges.
