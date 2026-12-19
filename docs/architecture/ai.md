# AI integration

## Boundary

The rest of the app depends on a small interface, for example `DraftExtractor` and `CertificateExtractor`. Adapters:

- **Ollama:** the first real adapter, through Spring AI. The default under Docker Compose.
- **Fake:** canned, deterministic responses. Used by tests, and selectable with `AI_PROVIDER=fake`.

The provider is chosen with `AI_PROVIDER` (`app.ai.provider`): `ollama` is the default under Compose, and `fake` is the default when the API runs on its own. `AI_PROVIDER=fake docker compose up web` starts the app without the Ollama service.

A public model can be added later as another adapter.

## Local model

- Compose runs the official `ollama/ollama` image and pulls the model on first start into a volume. A Compose profile or override lets you leave it out when using the fake.
- Start with a 4B model such as Qwen3.5 4B, and try 2B. The evaluation set decides. The model name is configuration.
- Inference on a CPU is slow, so requests run in the background with generous timeouts.
- No vision at first: Java extracts the text from PDF certificates (Apache PDFBox) and the model reads the text. Scanned documents are not supported yet: they get a clear "could not be read" state.
- On a Mac, Docker cannot use the Apple GPU. To go faster, run Ollama natively and point `OLLAMA_BASE_URL` at it.

## Handling

- Ask for structured output and validate it against a schema before use.
- Run model calls as background jobs; the UI shows pending, done or failed. Draft suggestions are rows in `draft_suggestion`, picked up one at a time by a scheduled worker in the API, so a job interrupted by a restart runs again. Certificate checks work the same way in `certificate_check`.
- A failure or timeout never blocks submitting or reviewing.
- Record model, prompt version, latency and token use for each call.
- Keep prompts in versioned files.
- Ollama uses the schema to constrain the output and does not show it to the model, so the prompt names and describes each field. The model answers in schema order, so output records declare their order, likeliest fields first.

## History

Every request is kept, so quality can be measured against real use.

- `draft_suggestion` and `certificate_check` hold one row per request. The newest row for an application is its current one. Both tables are still the job queues: the worker picks the oldest `PENDING` row.
- A draft suggestion row keeps the description the applicant wrote, the suggested values, and `accepted`: what the application held for each suggested field when the applicant checked it. A field that is not in `accepted` was never checked, because it already matched the suggestion or is still waiting. Edits made after a check are not recorded.
- A certificate check row keeps the text read from the PDF and the values the model read. A new upload or a removed certificate retires the current check (`retired_at`). It stays as history, and the one check that is not retired is the current one. A check that has not run yet is deleted instead, because it has nothing to keep and a worker that is already reading it must not write to it. A certificate has no step where a person accepts values, so checks record no accepted values.
- Each row keeps the model, prompt version, latency and token use.
- A row is kept while its application exists and goes with it (`on delete cascade`). There is no purge job.
- Only coordinators read the history, with `GET /coordinator/applications/{id}/ai-history`, and only once the application has left draft. Applicants see their current suggestions and check, and reviewers see neither.
- The description and the certificate text can hold personal details. This project's data is synthetic. Before real use, decide again what to keep and for how long.
- Nothing reads the history to produce a report yet.

## Safety

Uploaded documents and free text are untrusted. The model gets no tools and no database access, and its output only fills suggestions a person can see. Text inside a document cannot change a status or a decision.
