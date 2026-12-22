# <picture><img src="web/public/emblem.svg" alt="" width="40" height="40"></picture> permit-desk

A permit desk for special events. Organizers apply to hold a street fair, 5K, film shoot or similar. City staff route, review and issue the permit. AI helps with the fiddly parts: drafting the application from a plain-language description and checking attachments for gaps. People make every decision.

> **Status:** early. Applicants can draft, attach documents to, submit and withdraw applications; coordinators can route submitted applications to departments; reviewers can approve, reject or request changes. Coordinators also see venue clashes and issue permits. Applicants can also describe their event and get suggested form values from the local model, which they check before submitting.

The city (Elendel by default, and configurable), its departments and all data in this project are fictional.

Elendel and the venue names are an unofficial nod to Brandon Sanderson's Mistborn books. This project is not affiliated with or endorsed by the author or publisher, and the city emblem is original.

## How a permit moves

1. An applicant describes the event, checks the AI's suggestions, attaches documents and submits.
2. A coordinator sends it to the departments that need to review it.
3. Each department approves, rejects or asks for changes.
4. When all approve, the coordinator issues the permit.

![The draft form with AI suggestions, each marked as not checked yet and with a "Looks right" button.](docs/images/1-suggestions.png)

The [walkthrough](docs/walkthrough.md) shows each step.

## Run it

You need Docker with Compose.

```sh
docker compose up --build
```

The first run also downloads the local model, a few gigabytes. To run without it:

```sh
AI_PROVIDER=fake docker compose up --build web
```

Open <http://localhost:3000> and sign in as `applicant@example.com` with the password `permitdesk-demo`. Other [demo accounts](docs/features/sign-in.md#demo-accounts) cover each role. To change the city name or port, copy `.env.example` to `.env`.

## Develop

| Task | Command | Needs |
| --- | --- | --- |
| API tests and format check | `cd api && mvn verify` | JDK 25, Maven, Docker |
| Fix Java formatting | `cd api && mvn spotless:apply` | JDK 25, Maven |
| Web dev server | `cd web && npm ci && npm run dev` | Node 24, a running API |
| Score the local models | `docker compose run --rm evals` | Docker |
| Report on the CI eval set | `EVAL_SET=ci EVAL_BASELINE=evals/baseline.json evals/run.sh` | JDK 25, Maven, Ollama |
| Record the demo video | `docker compose run --rm record-demo` | Docker |
| Demo checks | `cd demo && npm ci && npm run typecheck && npm run format:check && npm test` | Node 24 |
| End-to-end and accessibility tests | `AI_PROVIDER=fake docker compose up --build --detach --wait web && docker compose run --rm e2e` | Docker |
| E2E checks | `cd e2e && npm ci && npm run typecheck && npm run format:check && npm run test:unit` | Node 24 |
| Web checks | `cd web && npm run lint && npm run format:check && npm test && npm run build` | Node 24 |

The web dev server expects the API on port 8080. To run it, start a PostgreSQL with database, user and password `permitdesk`, then `cd api && mvn spring-boot:run`.

## Stack

React, TypeScript and MUI, Java with Spring Boot, PostgreSQL and a local model in Ollama, run with Docker Compose.

## Documentation

Start at the [documentation index](docs/README.md).

- [Walkthrough with screenshots](docs/walkthrough.md)
- [How AI was used to build this](docs/ai-use.md)
- [What it does](docs/features/overview.md)
- [How it is built](docs/architecture/overview.md)
- [What happens next](docs/roadmap/action-items.md)

## License

[MIT](LICENSE)
