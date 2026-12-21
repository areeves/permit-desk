# Open questions

| Question | Proposed default |
| --- | --- |
| What happens when no routing rule applies? | The coordinator must still choose at least one department. |
| Should changing documents on resubmission reset approvals? | No. Only the venue, times and routing answers do. |
| Should coordinators see the history of an application? | Yes, with REV-6. Applicants and reviewers can already. |
| What can the admin role do? | Nothing yet. Leave it until there is a use, such as managing departments or users. |

## Decided

| Question | Decision |
| --- | --- |
| Name of the fictional city | Elendel, as a configurable default (was Urithiru) |
| AI provider | Ollama in Docker Compose first, with a fake; public models later |
| Maven or Gradle | Maven |
| UI components | MUI |
| License | MIT |
| Host a live demo? | No |
| Do other departments review again after a resubmission? | Follow the [workflow](../architecture/workflow.md#resubmission). |
| Which applications can an application clash with? | Any that still hold their venue and times (not draft, rejected or withdrawn). |
| What is kept of AI requests, for how long, and who can read it? | The text the model read and the values, kept while the application exists, readable by coordinators only (decided for the stored history). |
| Which flows do the first end-to-end tests cover? | Sign-in, an applicant's draft and submit, the coordinator's routing and a reviewer's decision. Issuing the permit and the applicant's outcome were added afterwards. |
| Which axe findings fail the run? | Serious and critical ones. Moderate and minor ones, and rules axe could not decide, are listed in the summary. |
| When do the end-to-end tests run? | On request, and on pull requests that change `web/`, `demo/`, `e2e/` or `compose.yaml`. |
| Does a venue clash stop routing? | No, it is a warning. Only a permit that is already issued for the same venue and time stops another permit; a clash with an approved one is a warning (decided for REV-5). |
