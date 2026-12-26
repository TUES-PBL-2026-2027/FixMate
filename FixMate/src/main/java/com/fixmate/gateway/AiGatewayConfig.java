package com.fixmate.gateway;

import com.fixmate.tool.AiToolRegistry;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;

@Configuration
public class AiGatewayConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger(AiGatewayConfig.class);
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);

    @Bean
    public AiClientStrategy aiClientStrategy(
            AiToolRegistry toolRegistry,
            ObjectMapper objectMapper,
            @Value("${fixmate.ai.provider:auto}") String provider,
            @Value("${fixmate.ai.gemini.api-key:}") String geminiApiKey,
            @Value("${fixmate.ai.gemini.model:gemini-3.5-flash-lite}") String geminiModel,
            @Value("${fixmate.ai.gemini.base-url}") String geminiBaseUrl
    ) {
        String normalizedProvider = provider == null ? "auto" : provider.trim().toLowerCase(Locale.ROOT);
        boolean hasApiKey = geminiApiKey != null && !geminiApiKey.isBlank();

        if ("gemini".equals(normalizedProvider) || ("auto".equals(normalizedProvider) && hasApiKey)) {
            LOGGER.info("Using GeminiAiStrategy with model {}", geminiModel);
            HttpClient httpClient = HttpClient.newBuilder()
                    .connectTimeout(CONNECT_TIMEOUT)
                    .build();
            return new GeminiAiStrategy(
                    toolRegistry,
                    objectMapper,
                    httpClient,
                    geminiApiKey,
                    geminiModel,
                    geminiBaseUrl
            );
        }

        if (!"mock".equals(normalizedProvider) && !"auto".equals(normalizedProvider)) {
            throw new IllegalArgumentException("Unsupported AI provider: " + provider);
        }

        LOGGER.info("Using MockAiStrategy (offline mode)");
        return new MockAiStrategy(toolRegistry);
    }
}
