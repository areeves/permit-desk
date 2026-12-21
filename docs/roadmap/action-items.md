# Action items

Each milestone ends with something runnable. Check items off as pull requests merge.

## M0: Decide

- [x] Review these documents
- [x] Answer the [open questions](open-questions.md)

## M1: Walking skeleton

- [x] Scaffold `api/` and `web/`
- [x] `compose.yaml` with web, api and PostgreSQL
- [x] First Flyway migration and seed data
- [x] CI: lint, test, build
- [x] One screen that reads from the API

## M2: Apply

- [x] Sign-in and roles
- [x] Draft, edit and submit (APP-1, 3, 6)
- [x] Attachments and missing-item checks (APP-4, 5)

## M3: Review and issue

- [x] State machine and history, with actor type (REV-6)
- [x] Routing rules and coordinator queue (REV-1, 2)
- [x] Department decisions and change requests (REV-4, APP-7)
- [x] Venue clashes (REV-3)
- [x] Permit issuance (REV-5)

## M4: AI assistance

- [x] Provider interface and fake adapter
- [x] Ollama service in Compose and its adapter
- [x] Synthetic data set and scoring script
- [x] Fix empty answers from the local model, measured with the scoring script
- [x] Draft from description (APP-2, AI-1)
- [x] Certificate check (AI-2)
- [x] Store suggested and accepted values
- [x] Evaluation report in CI (reports only; a gate was tried and dropped)

## M5: Portfolio polish

- [x] End-to-end and accessibility tests (automated; issuing the permit is not covered yet)
- [x] Manual accessibility checklist and findings list ([checklist](../accessibility/manual-pass.md), [findings](../accessibility/findings.md))
- [ ] Manual accessibility pass: a person runs the checklist with NVDA and Chrome, then each finding is fixed in its own pull request
- [x] Demo video recorder, including the certificate check (`docker compose run --rm record-demo`, see [demo.md](../demo.md))
- [ ] README with screenshots and a short walkthrough
- [ ] Notes on how AI was used to build the project

## Later

Not scheduled. See [future considerations](future-considerations.md): role checks on service methods, waking job workers instead of polling, and the admin role.
