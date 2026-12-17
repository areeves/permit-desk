#!/bin/sh
# Entrypoint of the `evals` Compose service: pulls the models, runs run.sh and copies the reports
# out. The checkout is mounted read-only, so the build happens in a copy.
set -eu
[ $# -gt 0 ] || set -- ${EVAL_MODELS:-qwen3.5:2b qwen3.5:4b}

for model in "$@"; do
    echo "Pulling $model (slow the first time)"
    reply=$(curl -fsS "$OLLAMA_BASE_URL/api/pull" -d "{\"model\":\"$model\",\"stream\":false}")
    case "$reply" in
        *'"success"'*) ;;
        *) echo "Could not pull $model: $reply" >&2; exit 1 ;;
    esac
done

mkdir -p /work/api
cp -R /src/api/pom.xml /src/api/src /work/api/
cp -R /src/evals /work/
/work/evals/run.sh "$@"
cp /work/api/target/evals/*.txt /reports/
echo "Reports are in evals/reports/"
