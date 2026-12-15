# permit-desk

A permit desk for special events. Organizers apply to hold a street fair, 5K, film shoot or similar. City staff route, review and issue the permit. AI helps with the fiddly parts: drafting the application from a plain-language description and checking attachments for gaps. People make every decision.

> **Status:** early. Applicants can draft, attach documents to, submit and withdraw applications; coordinators can route submitted applications to departments; reviewers can approve, reject or request changes. Coordinators also see venue clashes. Permit issuance is not built yet.

The city (Urithiru by default, and configurable), its departments and all data in this project are fictional.

## Run it

You need Docker with Compose.

```sh
docker compose up --build
```

Open <http://localhost:3000> and sign in as `applicant@example.com` with the password `permitdesk-demo`. Other [demo accounts](docs/features/sign-in.md#demo-accounts) cover each role. To change the city name or port, copy `.env.example` to `.env`.

## Develop

| Task | Command | Needs |
| --- | --- | --- |
| API tests and format check | `cd api && mvn verify` | JDK 25, Maven, Docker |
| Fix Java formatting | `cd api && mvn spotless:apply` | JDK 25, Maven |
| Web dev server | `cd web && npm ci && npm run dev` | Node 24, a running API |
| Web checks | `cd web && npm run lint && npm run format:check && npm test && npm run build` | Node 24 |

The web dev server expects the API on port 8080. To run it, start a PostgreSQL with database, user and password `permitdesk`, then `cd api && mvn spring-boot:run`.

## Stack

React, TypeScript and MUI, Java with Spring Boot, PostgreSQL and a local model in Ollama, run with Docker Compose.

## Documentation

Start at the [documentation index](docs/README.md).

- [What it does](docs/features/overview.md)
- [How it is built](docs/architecture/overview.md)
- [What happens next](docs/roadmap/action-items.md)

## License

[MIT](LICENSE)
