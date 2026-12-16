package io.github.areeves.permitdesk.ai;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class FakeAiConfigTest {

    private final ApplicationContextRunner runner =
            new ApplicationContextRunner().withUserConfiguration(FakeAiConfig.class);

    @Test
    void providesBothExtractorsWhenSelected() {
        runner.withPropertyValues("app.ai.provider=fake")
                .run(
                        context -> {
                            assertThat(context).hasSingleBean(DraftExtractor.class);
                            assertThat(context).hasSingleBean(CertificateExtractor.class);
                        });
    }

    @Test
    void staysOutOfTheWayWhenAnotherProviderIsSelected() {
        runner.withPropertyValues("app.ai.provider=ollama")
                .run(
                        context -> {
                            assertThat(context).doesNotHaveBean(DraftExtractor.class);
                            assertThat(context).doesNotHaveBean(CertificateExtractor.class);
                        });
    }
}
