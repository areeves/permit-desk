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

## Next slice: manual accessibility pass

A person works through the main screens with a screen reader and the keyboard, and records what the automated run cannot tell. See the "Not covered by this run" list in the [end-to-end summary](testing-and-ci.md#end-to-end-and-accessibility) and the [quality targets](overview.md#quality-targets).

- The aim is a short checklist in the docs and a list of findings. The automated tests stay as the guard against regressions.
- The summary also lists rules axe could not decide. Start with those.
- Undecided, so ask before building: where the checklist and findings live (a document in `docs/` or GitHub issues), which screen reader and browser pairs it names, and whether findings are fixed in the same pull request as the checklist or one by one.

Done before this: end-to-end and accessibility tests (`e2e/`). They cover sign-in, an applicant's refused submit, draft and submit, the coordinator's routing and a reviewer's approval, with an axe scan of each main screen. Serious and critical findings fail the run. Issuing the permit and the applicant's view of the outcome are not covered yet; see [testing and CI](testing-and-ci.md#end-to-end-and-accessibility).

Done before that: the evaluation report. The `Evals` workflow scores `qwen3.5:4b` on the small set in `evals/ci-set.json` and shows the scores beside `evals/baseline.json` on the summary page of the run. It never fails on a score: two later runs scored drafts at 59% against a recorded baseline of 69%, and the cause is not known. [AI evaluation](testing-and-ci.md#ai-evaluation) and [evals/README.md](../../evals/README.md#the-report-in-ci) have the rest. A gate can return once the cause is known and the scores are steady. Every suggestion request and certificate check is also kept as history ([AI integration](ai.md#history)); nothing reads that history for a report yet. The demo recorder shows the certificate check; see [demo video](../demo.md#keeping-it-current).
