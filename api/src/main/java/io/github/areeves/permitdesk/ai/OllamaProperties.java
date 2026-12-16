package io.github.areeves.permitdesk.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** How to reach the local model. The defaults live in application.yaml. */
@Validated
@ConfigurationProperties("app.ai.ollama")
public record OllamaProperties(
        @NotBlank String baseUrl, @NotBlank String model, @NotNull Duration timeout) {}
