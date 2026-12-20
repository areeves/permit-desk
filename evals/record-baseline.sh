#!/bin/sh
# Records evals/baseline.json: runs the small CI set several times and keeps the median of each
# score. Results vary between runs, so the median is steadier than any one run.
#
#   evals/record-baseline.sh                 qwen3.5:4b, five runs
#   evals/record-baseline.sh qwen3.5:4b 7    seven runs
#
# Needs what evals/run.sh needs, plus jq. Run it on the same kind of machine as the gate: the
# scores come from the model, so the hardware should not matter, but time limits do.
set -eu
model="${1:-qwen3.5:4b}"
runs="${2:-5}"
root="$(cd "$(dirname "$0")/.." && pwd)"
slug="$(printf '%s' "$model" | tr -c 'A-Za-z0-9.-' '-')"
out="$root/api/target/evals"
baseline="$root/evals/baseline.json"

# Keep the allowed drop from the current file, or start at 10 points.
drop=10
[ ! -f "$baseline" ] || drop="$(jq -r '.allowedDrop // 10' "$baseline")"

rm -rf "$out/runs"
mkdir -p "$out/runs"
run=1
while [ "$run" -le "$runs" ]; do
    echo "Run $run of $runs"
    EVAL_SET=ci "$root/evals/run.sh" "$model" > /dev/null
    cp "$out/$slug.json" "$out/runs/$run.json"
    run=$((run + 1))
done

jq -s --arg model "$model" --argjson drop "$drop" '
    def median: sort | if length % 2 == 1 then .[length / 2 | floor]
                       else (.[length / 2 - 1] + .[length / 2]) / 2 end;
    def kind(k): {
        found: (map(.[k].found) | median),
        invented: (map(.[k].invented) | median)
    };
    {model: $model, allowedDrop: $drop, drafts: kind("drafts"), certificates: kind("certificates")}
' "$out"/runs/*.json > "$baseline"

echo "Wrote $baseline from $runs runs:"
cat "$baseline"
