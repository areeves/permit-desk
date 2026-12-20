#!/bin/sh
# Records evals/baseline.json: runs the small CI set several times and keeps the median of each
# score. Results vary between runs, so the median is steadier than any one run.
#
#   evals/record-baseline.sh                 qwen3.5:4b, five runs
#   evals/record-baseline.sh qwen3.5:4b 7    seven runs
#
# Needs what evals/run.sh needs, plus jq. It prints each run too, which shows how much the scores
# vary, and writes the same text as Markdown to api/target/evals/record.md.
set -eu
model="${1:-qwen3.5:4b}"
runs="${2:-5}"
root="$(cd "$(dirname "$0")/.." && pwd)"
slug="$(printf '%s' "$model" | tr -c 'A-Za-z0-9.-' '-')"
out="$root/api/target/evals"
baseline="$root/evals/baseline.json"

rm -rf "$out/runs"
mkdir -p "$out/runs"
run=1
while [ "$run" -le "$runs" ]; do
    echo "Run $run of $runs"
    EVAL_SET=ci "$root/evals/run.sh" "$model" > /dev/null
    cp "$out/$slug.json" "$out/runs/$run.json"
    run=$((run + 1))
done

jq -s --arg model "$model" '
    def median: sort | if length % 2 == 1 then .[length / 2 | floor]
                       else (.[length / 2 - 1] + .[length / 2]) / 2 end;
    def kind(k): {
        found: (map(.[k].found) | median),
        invented: (map(.[k].invented) | median)
    };
    {model: $model, drafts: kind("drafts"), certificates: kind("certificates")}
' "$out"/runs/*.json > "$baseline"

{
    echo "## Recorded baseline for $model"
    echo
    echo "Median of $runs runs, written to evals/baseline.json. Commit that file to keep it."
    echo
    echo "Each run, in percent:"
    echo
    jq -r -s '
        to_entries[] | "- Run \(.key + 1): drafts found \(.value.drafts.found | round), "
            + "invented \(.value.drafts.invented | round); certificates found "
            + "\(.value.certificates.found | round), invented \(.value.certificates.invented | round)"
    ' "$out"/runs/*.json
    echo
    echo "The baseline:"
    echo
    echo '```json'
    cat "$baseline"
    echo '```'
} | tee "$out/record.md"
# The summary of the last single run would only confuse next to the recorded baseline.
rm -f "$out/$slug.md"
