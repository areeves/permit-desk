# Open questions

| Question | Proposed default |
| --- | --- |
| What happens when no routing rule applies? | The coordinator must still choose at least one department. |
| Should changing documents on resubmission reset approvals? | No. Only the venue, times and routing answers do. |
| Should coordinators see the history of an application? | Yes, with REV-6. Applicants and reviewers can already. |

## Decided

| Question | Decision |
| --- | --- |
| Name of the fictional city | Urithiru, as a configurable default |
| AI provider | Ollama in Docker Compose first, with a fake; public models later |
| Maven or Gradle | Maven |
| UI components | MUI |
| License | MIT |
| Host a live demo? | No |
| Do other departments review again after a resubmission? | Follow the [workflow](../architecture/workflow.md#resubmission). |
