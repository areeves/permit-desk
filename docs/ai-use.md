# How AI was used to build this project

I started with a simple idea for an app that uses AI in its operation, and picked a stack I wanted to learn more about. AI agents did the planning and implementation. I decided requirements and scope, and reviewed the code before merging.

## Why this stack

- **Java and Spring:** I had not used Java in many years and wanted a refresher, plus exposure to the Spring framework.
- **React with MUI:** I had some React experience and wanted to try MUI.

## Who did what

- **Me:** the idea, the stack, product rules, scope, code review and every merge.
- **Agents:** the plan, the code, the tests and the documentation.

When a product rule was undecided, the agent asked before building and suggested an answer. [Open questions](roadmap/open-questions.md) records many of the answers.

## How changes were reviewed and checked

- One slice of work per pull request, under a written [working agreement](architecture/working-agreement.md). Agents never merge.
- CI checks format, lint, build and tests, and starts the app as a smoke test. Tests need no AI model.
- [End-to-end tests](architecture/testing-and-ci.md#end-to-end-and-accessibility) run automated accessibility scans. These catch only some problems.
- Inside the app, the same principle holds: AI suggests and people decide.

## Friction and trade-offs

- **Review load.** There was a lot of code to review. I remember that being common with Java, though I can't be sure. My impression is that the backend would have been shorter in Python or TypeScript; I have not measured it.
- **Readability.** Some generated Java was deeply nested. A complexity limit was [tried](https://github.com/areeves/permit-desk/pull/20) and closed; the code was [refactored](https://github.com/areeves/permit-desk/pull/21) and guidance added to `CLAUDE.md`.
- **MUI.** I could have chosen a React library more specialized for this kind of application. I chose MUI as the more general-purpose one, which I had also seen in job listings.
- **Empty answers from the local model.** The model was not shown the field names, and was asked for fields in an unhelpful order. [Fixing both](https://github.com/areeves/permit-desk/pull/25), and measuring with a scoring script, made a large difference.
- **A score gate that failed at random.** CI first failed a change when AI scores dropped. It is now a [report only](architecture/testing-and-ci.md#ai-evaluation), and the cause of the variation is not known.
- **Slow local AI.** This was expected from the start. In production, the app would need a GPU, or an API that runs on one.
