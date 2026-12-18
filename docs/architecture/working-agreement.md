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

## Next slice: certificate check (AI-2)

Read the uploaded certificate of insurance and flag one that expires before teardown ends, names a different organizer or has less than the required coverage. The model extracts the values; Java compares them.

- Follow the draft suggestions for the background work: a table that is also the job queue, a scheduled worker, and a page that announces pending, done and failed.
- Text comes from the PDF with Apache PDFBox. Scanned PDFs, PNGs and JPEGs have no text yet, so they need a clear "could not read this" state.
- `qwen3.5:4b` on hosted runners, December 2026: 30 of 30 values found, none invented, median 20 to 29 s per call.
- Undecided, so ask before building: the required coverage amount, who sees the flags, and whether a flag can stop a submission.

- Update the demo recorder (`demo/`) to show the check, and revisit the sample certificate values in `demo/src/documents.ts` once the required coverage is decided.

After that, "store suggested and accepted values". `draft_suggestion` holds only the latest request for an application, so that slice needs to keep earlier ones.
