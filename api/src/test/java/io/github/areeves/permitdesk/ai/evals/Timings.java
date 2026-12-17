package io.github.areeves.permitdesk.ai.evals;

import io.github.areeves.permitdesk.ai.AiCall;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** How long the calls in one section took. Failed calls and a warm-up call are kept apart. */
class Timings {

    private final boolean firstIsWarmUp;
    private final List<Duration> times = new ArrayList<>();
    private final List<Integer> outputTokens = new ArrayList<>();
    private final List<Duration> failures = new ArrayList<>();
    private Duration warmUp;

    /**
     * @param firstIsWarmUp whether the first call may include loading the model into memory
     */
    Timings(boolean firstIsWarmUp) {
        this.firstIsWarmUp = firstIsWarmUp;
    }

    void succeeded(AiCall call) {
        if (isFirst() && firstIsWarmUp) {
            warmUp = call.latency();
            return;
        }
        times.add(call.latency());
        outputTokens.add(call.outputTokens());
    }

    void failed(Duration took) {
        failures.add(took);
    }

    String report() {
        var out = new StringBuilder();
        if (warmUp != null) {
            out.append("- First call, may include loading the model: ");
            out.append(seconds(warmUp.toMillis())).append('\n');
        }
        if (!times.isEmpty()) {
            var millis = times.stream().mapToLong(Duration::toMillis).sorted().toArray();
            var tokens = outputTokens.stream().mapToLong(Integer::longValue).sorted().toArray();
            out.append("- Time per call, ").append(times.size()).append(" calls: min ");
            out.append(seconds(millis[0]));
            out.append(", median ").append(seconds(Math.round(median(millis))));
            out.append(", max ").append(seconds(millis[millis.length - 1])).append('\n');
            out.append("- Median output tokens: ").append(Math.round(median(tokens))).append('\n');
        }
        for (Duration took : failures) {
            out.append("- Failed call took: ").append(seconds(took.toMillis())).append('\n');
        }
        return out.toString();
    }

    private boolean isFirst() {
        return warmUp == null && times.isEmpty() && failures.isEmpty();
    }

    private static double median(long[] sorted) {
        int middle = sorted.length / 2;
        if (sorted.length % 2 == 1) {
            return sorted[middle];
        }
        return (sorted[middle - 1] + sorted[middle]) / 2.0;
    }

    private static String seconds(long millis) {
        return String.format(Locale.ROOT, "%.1f s", millis / 1000.0);
    }
}
