# Future considerations

Ideas from a review of access control and background jobs. None is scheduled. Each could be its own small pull request.

## Role checks on service methods

Today a role is enforced only by URL prefix in `SecurityConfig`. The coordinator and reviewer services have no check of their own.

- This is safe now. The services are package-private and only their controllers call them.
- A new route outside `/api/v1/coordinator/**` or `/api/v1/reviewer/**` that reused a service would get no role check.
- Idea: add `@PreAuthorize` to the coordinator and reviewer service methods, as a second layer.
- Idea: add a test that fails when a route has no role rule, or no deliberate "any signed-in user" entry.

## Waking job workers instead of polling every second

`CertificateCheckWorker` and `DraftSuggestionWorker` each run one query per second (`app.ai.jobs.poll-delay`, default 1s) to find a `PENDING` row. This is a common, simple pattern. The cost is small, but it is wasted work when the site is quiet.

- Idea: the service that saves a job publishes an event, and the worker runs after that transaction commits.
- Idea: keep a slow poll, such as once a minute, as a safety net. It also picks up jobs left `PENDING` by a restart.
- The job tables stay the queues. This fits the next slice, which keeps them as queues.
- Tests need care: `DraftSuggestionApiTest` and `CertificateCheckApiTest` set the poll to 24h and run the worker by hand. A wake-up event must not start the worker behind those tests' backs, so it needs the same switch.

## What the admin role does

The `ADMIN` role exists and the demo has an admin user, but no endpoint is open to it. Admin gets 403 on every role area. See [open questions](open-questions.md).
