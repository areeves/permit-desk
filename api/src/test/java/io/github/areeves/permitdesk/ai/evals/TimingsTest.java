package io.github.areeves.permitdesk.ai.evals;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.areeves.permitdesk.ai.AiCall;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class TimingsTest {

    @Test
    void reportsMinMedianMaxAndTokens() {
        var timings = new Timings(false);
        timings.succeeded(call(9, 90));
        timings.succeeded(call(2, 20));
        timings.succeeded(call(4, 40));

        assertThat(timings.report())
                .contains("3 calls: min 2.0 s, median 4.0 s, max 9.0 s")
                .contains("Median output tokens: 40");
    }

    @Test
    void anEvenNumberOfCallsAveragesTheMiddleTwo() {
        var timings = new Timings(false);
        timings.succeeded(call(2, 20));
        timings.succeeded(call(5, 50));

        assertThat(timings.report()).contains("median 3.5 s");
    }

    @Test
    void aWarmUpCallIsLeftOutOfTheStats() {
        var timings = new Timings(true);
        timings.succeeded(call(60, 10));
        timings.succeeded(call(3, 30));

        assertThat(timings.report())
                .contains("loading the model: 60.0 s")
                .contains("1 calls: min 3.0 s, median 3.0 s, max 3.0 s");
    }

    @Test
    void failedCallsAreLeftOutOfTheStats() {
        var timings = new Timings(true);
        timings.failed(Duration.ofSeconds(600));
        timings.succeeded(call(3, 30));

        assertThat(timings.report())
                .contains("Failed call took: 600.0 s")
                .contains("max 3.0 s")
                .doesNotContain("loading the model");
    }

    private static AiCall call(int seconds, int outputTokens) {
        return new AiCall("test", "test-v1", Duration.ofSeconds(seconds), 0, outputTokens);
    }
}
