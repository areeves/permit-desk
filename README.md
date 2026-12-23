# <picture><img src="web/public/emblem.svg" alt="" width="40" height="40"></picture> permit-desk

A permit desk for special events. Organizers apply to hold a street fair, 5K, film shoot or similar. City staff route, review and issue the permit. AI helps with the tedious parts: drafting the application from a plain-language description and checking attachments for gaps. People make every decision.

![The draft form with AI suggestions, each marked as not checked yet and with a "Looks right" button.](docs/images/1-suggestions.png)

The whole path works, from application to issued permit. The [walkthrough](docs/walkthrough.md) shows each step.

## What this shows

- **AI with people in control.** The model suggests and extracts; people make every decision, and every AI feature has a manual path. See [AI assistance](docs/features/ai-assistance.md).
- **Accessibility.** The target is WCAG 2.2 AA, with [automated scans and keyboard tests](docs/architecture/testing-and-ci.md#end-to-end-and-accessibility). These catch only some problems.
- **Testing.** Unit, integration, frontend and [end-to-end tests](docs/architecture/testing-and-ci.md), none of which need an AI model.
- **Measured model quality.** A [scoring script](evals/README.md) compares the local model with known answers, and CI reports the scores.
- **Agent-written, person-reviewed.** See [how AI was used to build this](docs/ai-use.md).

The city (Elendel by default, and configurable), its departments and all data in this project are fictional.

Elendel and the venue names are an unofficial nod to Brandon Sanderson's Mistborn books. This project is not affiliated with or endorsed by the author or publisher, and the city emblem is original.

## How a permit moves

1. An applicant describes the event, checks the AI's suggestions, attaches documents and submits.
2. A coordinator sends it to the departments that need to review it.
3. Each department approves, rejects or asks for changes.
4. When all approve, the coordinator issues the permit.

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

## Stack

React, TypeScript and MUI, Java with Spring Boot, PostgreSQL and a local model in Ollama, run with Docker Compose.

## Documentation

The [documentation index](docs/README.md) is grouped by reader: hiring managers, project managers and developers. To build or test the code, see [Develop](CONTRIBUTING.md#develop).

## License

[MIT](LICENSE)
