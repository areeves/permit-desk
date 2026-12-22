# Architecture overview

A single-page React app, one Spring Boot service and PostgreSQL. The service is a modular monolith: packaged by feature, deployed as one unit.

```mermaid
flowchart LR
  browser[Browser] --> web[web: nginx + React]
  web -->|/api| api[api: Spring Boot]
  api --> db[(PostgreSQL)]
  api --> files[[file volume]]
  api --> llm[ollama: local model]
```

## Choices

| Area | Choice |
| --- | --- |
| Language and framework | Java 25, Spring Boot 4 |
| Build | Maven |
| Persistence | Spring Data JPA, Flyway migrations |
| Security | Spring Security, session cookie, CSRF protection, seeded demo users |
| API | REST, with a hand-written TypeScript client |
| AI | Spring AI 2 behind our own interface; Ollama first, plus a fake |
| Frontend | React 19, TypeScript, Vite, MUI, React Router, TanStack Query |
| Files | local volume behind a storage interface |
| Background work | job table in PostgreSQL, no message broker |

Use the newest Spring Boot 4 minor release that the chosen Spring AI release supports: currently Spring Boot 4.2 with Spring AI 2.1. Libraries are added when a feature first needs them.

## Configuration

The city name defaults to "Elendel". It is set in one place, `app.city.name` in the API configuration, and can be overridden with the `CITY_NAME` environment variable. The web app reads it from the API, so changing it needs no rebuild. Code, seed data, prompts and generated documents use the configured value.

## Quality targets

- **Accessibility:** WCAG 2.2 AA, which goes beyond the WCAG 2.0 AA level that Section 508 references.
- **Setup:** `docker compose up` on a fresh clone gives a working, seeded app, including the local model, with no API key. The first run downloads the model.
- **Authorization:** roles are enforced by URL prefix in `SecurityConfig`, the services limit applicants to their own applications and reviewers to their department's, and both are tested.

## More

- [Repo layout](repo-layout.md)
- [Domain model](domain-model.md)
- [Application workflow](workflow.md)
- [API](api.md)
- [AI integration](ai.md)
- [Testing and CI](testing-and-ci.md)
- [Decision records](decisions/README.md)
