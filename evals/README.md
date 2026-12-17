# AI evaluation

Synthetic inputs with known answers, for comparing models and prompts.

- `drafts.json`: event descriptions for AI-1.
- `certificates.json`: certificate texts for AI-2.

Each case lists the expected value per field. A field that is left out should come back empty, so an invented value counts as wrong. A planted defect (an expired date, injected instructions) is caught only if its field comes back right. A failed call gets no credit.

## Run it

With Docker, from the repository root:

```sh
docker compose run --rm evals
```

That starts Ollama, pulls `qwen3.5:2b` and `qwen3.5:4b` if needed, and scores both. Reports are printed and saved in `evals/reports/`. To score other models, name them after `evals` or set `EVAL_MODELS` (space separated).

On a Mac, Docker cannot use the Apple GPU. To use Ollama running natively instead:

```sh
OLLAMA_BASE_URL=http://host.docker.internal:11434 docker compose run --rm --no-deps evals
```

### Without Docker for the runner

You need JDK 25, Maven and [Ollama](https://ollama.com) with the models pulled.

```sh
ollama pull qwen3.5:2b
ollama pull qwen3.5:4b
evals/run.sh qwen3.5:2b qwen3.5:4b
```

This saves reports in `api/target/evals/`. The scoring logic has ordinary unit tests, which need no model.
