package io.github.areeves.permitdesk.ai;

import java.time.Duration;
import java.util.Map;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ResponseEntity;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.core.JacksonException;

/** One structured-output call to Ollama, with what is recorded about it. */
class OllamaClient {

    /** Ollama silently drops what does not fit in the context window, so refuse it first. */
    static final int MAX_INPUT_CHARS = 20_000;

    private final ChatClient chat;
    private final String model;
    private final String city;

    OllamaClient(ChatClient chat, String model, String city) {
        this.chat = chat;
        this.model = model;
        this.city = city;
    }

    <T> AiResult<T> call(
            String promptVersion,
            Map<String, Object> variables,
            String untrustedText,
            Class<T> type) {
        if (untrustedText.length() > MAX_INPUT_CHARS) {
            throw new AiProviderException("Text is too long for the local model", null);
        }
        long start = System.nanoTime();
        ResponseEntity<ChatResponse, T> response;
        try {
            response =
                    chat.prompt()
                            .system(
                                    system ->
                                            system.text(
                                                            new ClassPathResource(
                                                                    "prompts/"
                                                                            + promptVersion
                                                                            + ".txt"))
                                                    .param("city", city)
                                                    .params(variables))
                            .user(untrustedText)
                            .call()
                            .responseEntity(
                                    new StrictOutputConverter<>(type),
                                    spec -> spec.useProviderStructuredOutput());
        } catch (JacksonException e) {
            throw new AiProviderException("Ollama output did not validate", e);
        } catch (RuntimeException e) {
            throw new AiProviderException("The call to Ollama failed", e);
        }
        var latency = Duration.ofNanos(System.nanoTime() - start);

        if (response.entity() == null || response.response() == null) {
            throw new AiProviderException("Ollama output did not validate: empty", null);
        }
        var usage = response.response().getMetadata().getUsage();
        return new AiResult<>(
                response.entity(),
                new AiCall(
                        model,
                        promptVersion,
                        latency,
                        count(usage.getPromptTokens()),
                        count(usage.getCompletionTokens())));
    }

    private static int count(Integer tokens) {
        return tokens == null ? 0 : tokens;
    }
}
