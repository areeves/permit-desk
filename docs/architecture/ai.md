# AI integration

## Boundary

The rest of the app depends on a small interface, for example `DraftExtractor` and `CertificateExtractor`. Adapters:

- **Fake:** canned, deterministic responses. The default, used by tests and keyless runs.
- **LLM:** Spring AI, enabled by configuration. Start with one provider.

## Handling

- Ask for structured output and validate it against a schema before use.
- Run attachment checks as background jobs; the UI shows pending, done or failed.
- A failure or timeout never blocks submitting or reviewing.
- Record model, prompt version, latency and token use for each call.
- Keep prompts in versioned files.

## Safety

Uploaded documents and free text are untrusted. The model gets no tools and no database access, and its output only fills suggestions a person can see. Text inside a document cannot change a status or a decision.
