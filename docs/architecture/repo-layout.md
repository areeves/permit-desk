# Repo layout

Folders appear as they are needed.

```text
permit-desk/
├── api/                      Spring Boot service
│   └── src/main/java/.../permitdesk/
│       ├── application/      applications, their lifecycle and their documents
│       ├── storage/          where uploaded files live, behind an interface
│       ├── review/           routing, department reviews
│       ├── venue/            venues and clash detection
│       ├── ai/               provider interface, Ollama and fake adapters
│       ├── identity/         users and roles
│       └── common/           errors, config
├── web/                      React app
│   └── src/
│       ├── features/         one folder per feature
│       ├── components/       shared UI
│       └── api/              calls to the API, written by hand
├── evals/                    synthetic cases and AI scoring
├── demo/                     Playwright demo video recorder
├── e2e/                      Playwright tests
├── docs/
├── compose.yaml
└── .env.example
```

Each feature package holds its own controller, service, repository and entities. Other packages call its service, not its repository.
