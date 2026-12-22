# Roadmap

The planned milestones are complete. Nothing further is scheduled.

## Milestones delivered

- **Decide:** specs written and open questions answered.
- **Walking skeleton:** API, web app, database and CI.
- **Apply:** sign-in, drafts, submission and attachments.
- **Review and issue:** routing, department decisions, venue clashes and permits.
- **AI assistance:** draft from a description, certificate check and evaluation.
- **Portfolio polish:** end-to-end and accessibility tests, demo video, walkthrough and theme.

## Open questions

- **What can the admin role do?** Nothing yet: the role and a demo admin exist, but no endpoint is open to them. Leave it until there is a use, such as managing departments or users.

## Future ideas

Product ideas are listed under [Later](features/overview.md#later). These engineering ideas came from a review of access control and background jobs. Each could be its own small pull request.

### Role checks on service methods

Today a role is enforced only by URL prefix in `SecurityConfig`. The coordinator and reviewer services have no check of their own.

- This is safe now. The services are package-private and only their controllers call them.
- A new route outside `/api/v1/coordinator/**` or `/api/v1/reviewer/**` that reused a service would get no role check.
- Idea: add `@PreAuthorize` to the coordinator and reviewer service methods, as a second layer.
- Idea: add a test that fails when a route has no role rule, or no deliberate "any signed-in user" entry.

### Waking job workers instead of polling every second

`CertificateCheckWorker` and `DraftSuggestionWorker` each run one query per second (`app.ai.jobs.poll-delay`, default 1s) to find a `PENDING` row. This is a common, simple pattern. The cost is small, but it is wasted work when the site is quiet.

- Idea: the service that saves a job publishes an event, and the worker runs after that transaction commits.
- Idea: keep a slow poll, such as once a minute, as a safety net. It also picks up jobs left `PENDING` by a restart.
- The job tables stay the queues.
- Tests need care: `DraftSuggestionApiTest` and `CertificateCheckApiTest` set the poll to 24h and run the worker by hand. A wake-up event must not start the worker behind those tests' backs, so it needs the same switch.

## Decided

- **What happens when no routing rule applies?** The coordinator must still choose at least one department.
- **Does changing documents on resubmission reset approvals?** No. See [resubmission](architecture/workflow.md#resubmission).
- **Can coordinators see the history of an application?** Yes, once it has left draft.
- **Name of the fictional city:** Elendel, as a configurable default (was Urithiru)
- **AI provider:** Ollama in Docker Compose first, with a fake; public models later
- **Maven or Gradle:** Maven
- **UI components:** MUI
- **License:** MIT
- **Host a live demo?** No
- **Do other departments review again after a resubmission?** Follow the [workflow](architecture/workflow.md#resubmission).
- **Which applications can an application clash with?** Any that still hold their venue and times (not draft, rejected or withdrawn).
- **What is kept of AI requests, for how long, and who can read it?** The text the model read and the values, kept while the application exists, readable by coordinators only (decided for the stored history).
- **Which flows do the first end-to-end tests cover?** Sign-in, an applicant's draft and submit, the coordinator's routing and a reviewer's decision. Issuing the permit and the applicant's outcome were added afterwards.
- **Which axe findings fail the run?** Serious and critical ones. Moderate and minor ones, and rules axe could not decide, are listed in the summary.
- **When do the end-to-end tests run?** On request, and on pull requests that change `web/`, `demo/`, `e2e/` or `compose.yaml`.
- **Does a venue clash stop routing?** No, it is a warning. Only a permit that is already issued for the same venue and time stops another permit; a clash with an approved one is a warning (decided for REV-5).
