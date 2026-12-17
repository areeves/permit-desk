#!/bin/sh
# Scores a local model against the synthetic data set, through the app's Ollama adapter.
#
#   evals/run.sh                        qwen3.5:4b
#   evals/run.sh qwen3.5:2b qwen3.5:4b  both, one after the other
#
# Needs JDK 25, Maven and Ollama running with the models pulled. OLLAMA_BASE_URL overrides
# http://localhost:11434.
set -eu
cd "$(dirname "$0")/../api"
[ $# -gt 0 ] || set -- qwen3.5:4b
for model in "$@"; do
    mvn -B -ntp -q test -Dtest=EvaluationRun -Dspotless.check.skip=true \
        -Devals.model="$model" -Devals.url="${OLLAMA_BASE_URL:-http://localhost:11434}"
    cat "target/evals/$(printf '%s' "$model" | tr -c 'A-Za-z0-9.-' '-').txt"
done
