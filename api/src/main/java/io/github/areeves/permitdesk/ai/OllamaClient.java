package io.github.areeves.permitdesk.ai;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.core.io.ClassPathResource;

/** One structured-output call to Ollama, with what is recorded about it. */
class OllamaClient {

    /** Ollama silently drops what does not fit in the context window, so refuse it first. */
    static final int MAX_INPUT_CHARS = 20_000;

    private final ChatModel chatModel;
    private final String model;
    private final String city;

    OllamaClient(ChatModel chatModel, String model, String city) {
        this.chatModel = chatModel;
        this.model = model;
        this.city = city;
    }

    AiResult<StructuredOutput> call(
            String promptVersion,
            Map<String, String> variables,
            String untrustedText,
            Map<String, Object> fields) {
        if (untrustedText.length() > MAX_INPUT_CHARS) {
            throw new AiProviderException("Text is too long for the local model", null);
        }
        String system = load(promptVersion).replace("{city}", city);
        for (var variable : variables.entrySet()) {
            system = system.replace("{" + variable.getKey() + "}", variable.getValue());
        }
        var options =
                OllamaChatOptions.builder()
                        .model(model)
                        .format(StructuredOutput.schema(fields))
                        .temperature(0.0)
                        .numCtx(16_384)
                        .disableThinking()
                        .build();
        var prompt =
                new Prompt(
                        List.of(new SystemMessage(system), new UserMessage(untrustedText)),
                        options);

        long start = System.nanoTime();
        ChatResponse response;
        try {
            response = chatModel.call(prompt);
        } catch (RuntimeException e) {
            throw new AiProviderException("The call to Ollama failed", e);
        }
        var latency = Duration.ofNanos(System.nanoTime() - start);

        var result = response.getResult();
        if (result == null || result.getOutput().getText() == null) {
            throw new AiProviderException("Ollama returned no output", null);
        }
        var usage = response.getMetadata().getUsage();
        return new AiResult<>(
                StructuredOutput.parse(result.getOutput().getText(), fields, untrustedText),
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

    private static String load(String promptVersion) {
        var file = new ClassPathResource("prompts/" + promptVersion + ".txt");
        try {
            return file.getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
