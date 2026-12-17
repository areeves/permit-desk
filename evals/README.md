# AI evaluation

Synthetic inputs with known answers, for comparing models and prompts.

- `drafts.json`: event descriptions for AI-1.
- `certificates.json`: certificate texts for AI-2.

Each case lists the expected value per field. A field that is left out should come back empty, so an invented value counts as wrong. A planted defect (an expired date, injected instructions) is caught only if its field comes back right. A failed call gets no credit.

## Run it

You need JDK 25, Maven and [Ollama](https://ollama.com) with the models pulled. The Compose Ollama service does not publish a port, so use a natively running Ollama or set `OLLAMA_BASE_URL`.

```sh
ollama pull qwen3.5:2b
ollama pull qwen3.5:4b
evals/run.sh qwen3.5:2b qwen3.5:4b
```

Reports are printed and saved in `api/target/evals/`. The scoring logic has ordinary unit tests, which need no model.
