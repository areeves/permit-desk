package io.github.areeves.permitdesk.ai;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "app.ai.provider", havingValue = "fake")
class FakeAiConfig {

    @Bean
    DraftExtractor draftExtractor() {
        return new FakeDraftExtractor();
    }

    @Bean
    CertificateExtractor certificateExtractor() {
        return new FakeCertificateExtractor();
    }
}
