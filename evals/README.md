# AI evaluation

Synthetic inputs with known answers, for comparing models and prompts.

- `drafts.json`: event descriptions for AI-1.
- `certificates.json`: certificate texts for AI-2.

Each case lists the expected value per field. A field that is left out should come back empty, so an invented value counts as wrong. A planted defect (an expired date, injected instructions) is caught only if its field comes back right. A failed call gets no credit.

## Reading a report

For drafts and for certificates, separately:

- **Found when present:** of the values that are in the text, how many came back right.
- **Invented when absent:** of the fields that should be empty, how many got a value anyway. Lower is better. Read it with the line above: a model that always answers null invents nothing.
- **Fields right overall:** both together. About half the draft fields should be empty, so always answering null scores about 50% here.
- **Time per call:** min, median and max of the calls that succeeded. A model's first call is shown on its own, because it may include loading the model. Failed calls are shown on their own too.
- **Median output tokens:** helps explain a change in time.

Results vary between runs of the same model, so run a change several times before believing it.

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

## The report in CI

The `Evals` workflow scores `qwen3.5:4b` on a small set of cases, listed by id in `ci-set.json`, and reports the result. It never fails on a score.

To read it, open the run on GitHub and choose the summary page. It lists, for drafts and for certificates separately:

- **Found when present**, with the baseline beside it.
- **Invented when absent**, with the baseline beside it. Lower is better.
- Failed calls.
- Every miss, with the case, the field, the expected value and what the model returned.

The same text is attached to the run as `eval-reports`, with the full reports.

It starts when prompts, model settings, extraction code, `evals/` or the workflow change. The paths are listed in `.github/workflows/evals.yml`. You can also start it from the Actions tab.

To get the same report yourself:

```sh
EVAL_SET=ci EVAL_BASELINE=evals/baseline.json evals/run.sh qwen3.5:4b
```

The Markdown report is then `api/target/evals/qwen3.5-4b.md`.

### Recording the baseline

Record it again when a prompt or model change is meant to move the scores:

```sh
evals/record-baseline.sh
```

This runs the CI set five times, prints each run, and writes the median of each score to `baseline.json`. It needs `jq`. Or start the `Evals` workflow by hand with "record_baseline" ticked, and copy the baseline from its summary page into `baseline.json`.

With six cases per kind, one wrong field moves a score by several points. The printed runs show how much the scores vary, so read a change against that spread.
