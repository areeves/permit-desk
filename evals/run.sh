#!/bin/sh
# Scores a local model against the synthetic data set, through the app's Ollama adapter.
#
#   evals/run.sh                        qwen3.5:4b
#   evals/run.sh qwen3.5:2b qwen3.5:4b  both, one after the other
#   EVAL_SET=ci evals/run.sh            only the small set in evals/ci-set.json
#   EVAL_SET=ci EVAL_BASELINE=evals/baseline.json evals/run.sh
#                                       also show the baseline beside the scores in the
#                                       Markdown summary (target/evals/<model>.md)
#
# Needs JDK 25, Maven and Ollama running with the models pulled. OLLAMA_BASE_URL overrides
# http://localhost:11434.
set -eu
cd "$(dirname "$0")/../api"
[ $# -gt 0 ] || set -- qwen3.5:4b
extra=""
[ "${EVAL_SET:-}" != ci ] || extra="$extra -Devals.set=../evals/ci-set.json"
# A baseline path is relative to the repository root, as the caller sees it.
[ -z "${EVAL_BASELINE:-}" ] || extra="$extra -Devals.baseline=../$EVAL_BASELINE"
for model in "$@"; do
    # shellcheck disable=SC2086
    mvn -B -ntp -q test -Dtest=EvaluationRun -Dspotless.check.skip=true \
        -Devals.model="$model" -Devals.url="${OLLAMA_BASE_URL:-http://localhost:11434}" $extra
    cat "target/evals/$(printf '%s' "$model" | tr -c 'A-Za-z0-9.-' '-').txt"
done
