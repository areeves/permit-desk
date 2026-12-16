package io.github.areeves.permitdesk.ai;

import io.github.areeves.permitdesk.common.CityProperties;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "app.ai.provider", havingValue = "ollama")
@EnableConfigurationProperties(OllamaProperties.class)
class OllamaAiConfig {

    @Bean
    OllamaClient ollamaClient(OllamaProperties properties, CityProperties city) {
        var http =
                HttpClient.newBuilder()
                        .version(HttpClient.Version.HTTP_1_1)
                        .connectTimeout(Duration.ofSeconds(5))
                        .build();
        var requests = new JdkClientHttpRequestFactory(http);
        requests.setReadTimeout(properties.timeout());
        var api =
                OllamaApi.builder()
                        .baseUrl(properties.baseUrl())
                        .restClientBuilder(RestClient.builder().requestFactory(requests))
                        .build();
        // No retries: on a CPU a second attempt can double an already long wait.
        var model =
                OllamaChatModel.builder()
                        .ollamaApi(api)
                        .options(
                                OllamaChatOptions.builder()
                                        .model(properties.model())
                                        .temperature(0.0)
                                        .numCtx(16_384)
                                        .disableThinking()
                                        .build())
                        .retryTemplate(
                                new RetryTemplate(RetryPolicy.builder().maxRetries(0).build()))
                        .build();
        return new OllamaClient(ChatClient.create(model), properties.model(), city.name());
    }

    @Bean
    DraftExtractor draftExtractor(OllamaClient client, Clock clock) {
        return new OllamaDraftExtractor(client, clock);
    }

    @Bean
    CertificateExtractor certificateExtractor(OllamaClient client) {
        return new OllamaCertificateExtractor(client);
    }
}
