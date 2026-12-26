package com.fixmate.gateway;

import com.fixmate.domain.MessageSender;
import com.fixmate.tool.AgentTool;
import com.fixmate.tool.AiToolRegistry;
import com.fixmate.tool.ToolRequest;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

public class GeminiAiStrategy implements AiClientStrategy {

    public static final String STRATEGY_NAME = "gemini";

    private static final Logger LOGGER = LoggerFactory.getLogger(GeminiAiStrategy.class);
    private static final int MAX_TOOL_ROUNDS = 5;
    private static final int HTTP_OK_MIN = 200;
    private static final int HTTP_OK_MAX = 299;
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30);
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final AiToolRegistry toolRegistry;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String apiKey;
    private final String model;
    private final String baseUrl;

    public GeminiAiStrategy(
            AiToolRegistry toolRegistry,
            ObjectMapper objectMapper,
            HttpClient httpClient,
            String apiKey,
            String model,
            String baseUrl
    ) {
        this.toolRegistry = Objects.requireNonNull(toolRegistry, "toolRegistry must not be null");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
        this.httpClient = Objects.requireNonNull(httpClient, "httpClient must not be null");
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("GEMINI_API_KEY must not be blank when using GeminiAiStrategy");
        }
        if (model == null || model.isBlank()) {
            throw new IllegalArgumentException("Gemini model must not be blank");
        }
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalArgumentException("Gemini baseUrl must not be blank");
        }
        this.apiKey = apiKey.trim();
        this.model = model.trim();
        this.baseUrl = baseUrl.trim();
    }

    @Override
    public String strategyName() {
        return STRATEGY_NAME;
    }

    @Override
    public String generateReply(AiConversationContext context) {
        Objects.requireNonNull(context, "context must not be null");
        List<Map<String, Object>> contents = buildInitialContents(context);
        List<Map<String, Object>> toolDeclarations = buildToolDeclarations();

        for (int round = 0; round < MAX_TOOL_ROUNDS; round++) {
            JsonNode responseJson = sendGenerateContentRequest(context.systemPrompt(), contents, toolDeclarations);
            JsonNode parts = extractFirstCandidateParts(responseJson);

            List<JsonNode> functionCalls = extractFunctionCalls(parts);
            if (functionCalls.isEmpty()) {
                return extractTextReply(parts);
            }

            appendModelFunctionCalls(contents, parts);
            appendToolResponses(contents, context.userId(), context.sessionId(), functionCalls);
        }

        throw new AiGatewayException("AI assistant exceeded maximum tool-calling steps");
    }

    private List<Map<String, Object>> buildInitialContents(AiConversationContext context) {
        List<Map<String, Object>> contents = new ArrayList<>();
        for (AiTurn turn : context.history()) {
            String role = turn.sender() == MessageSender.USER ? "user" : "model";
            contents.add(Map.of(
                    "role", role,
                    "parts", List.of(Map.of("text", turn.content()))
            ));
        }
        return contents;
    }

    private List<Map<String, Object>> buildToolDeclarations() {
        List<Map<String, Object>> declarations = new ArrayList<>();
        for (AgentTool tool : toolRegistry.getAllTools()) {
            Map<String, Object> declaration = new LinkedHashMap<>();
            declaration.put("name", tool.name());
            declaration.put("description", tool.description());
            Map<String, Object> schema = tool.parametersSchema();
            if (hasSchemaProperties(schema)) {
                declaration.put("parameters", schema);
            }
            declarations.add(declaration);
        }
        return declarations;
    }

    private boolean hasSchemaProperties(Map<String, Object> schema) {
        if (schema == null || schema.isEmpty()) {
            return false;
        }
        Object properties = schema.get("properties");
        return !(properties instanceof Map<?, ?> propsMap && propsMap.isEmpty());
    }

    private JsonNode sendGenerateContentRequest(
            String systemPrompt,
            List<Map<String, Object>> contents,
            List<Map<String, Object>> toolDeclarations
    ) {
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("systemInstruction", Map.of("parts", List.of(Map.of("text", systemPrompt))));
        requestBody.put("contents", contents);
        if (!toolDeclarations.isEmpty()) {
            requestBody.put("tools", List.of(Map.of("functionDeclarations", toolDeclarations)));
        }

        String jsonPayload = objectMapper.writeValueAsString(requestBody);
        URI endpoint = URI.create(baseUrl + "/" + model + ":generateContent");

        HttpRequest httpRequest = HttpRequest.newBuilder(endpoint)
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                .build();

        HttpResponse<String> response = executeHttpRequest(httpRequest);
        if (response.statusCode() < HTTP_OK_MIN || response.statusCode() > HTTP_OK_MAX) {
            LOGGER.warn("Gemini API error {}: {}", response.statusCode(), response.body());
            throw new AiGatewayException("Gemini API request failed with HTTP status " + response.statusCode());
        }

        try {
            return objectMapper.readTree(response.body());
        } catch (JacksonException ex) {
            throw new AiGatewayException("Failed to parse Gemini API response", ex);
        }
    }

    private HttpResponse<String> executeHttpRequest(HttpRequest request) {
        try {
            return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AiGatewayException("Gemini API request was interrupted", ex);
        } catch (IOException ex) {
            throw new AiGatewayException("Unable to reach Gemini API", ex);
        }
    }

    private JsonNode extractFirstCandidateParts(JsonNode responseJson) {
        JsonNode candidates = responseJson.path("candidates");
        if (!candidates.isArray() || candidates.isEmpty()) {
            throw new AiGatewayException("Gemini API returned no response candidates");
        }
        JsonNode parts = candidates.get(0).path("content").path("parts");
        if (!parts.isArray() || parts.isEmpty()) {
            throw new AiGatewayException("Gemini API returned an empty response");
        }
        return parts;
    }

    private List<JsonNode> extractFunctionCalls(JsonNode parts) {
        List<JsonNode> calls = new ArrayList<>();
        for (JsonNode part : parts) {
            if (part.has("functionCall")) {
                calls.add(part.get("functionCall"));
            }
        }
        return calls;
    }

    private void appendModelFunctionCalls(List<Map<String, Object>> contents, JsonNode parts) {
        List<Map<String, Object>> modelParts = new ArrayList<>();
        for (JsonNode part : parts) {
            if (part.has("functionCall")) {
                modelParts.add(objectMapper.convertValue(part, MAP_TYPE));
            }
        }
        contents.add(Map.of("role", "model", "parts", modelParts));
    }

    private void appendToolResponses(
            List<Map<String, Object>> contents,
            Long userId,
            Long sessionId,
            List<JsonNode> functionCalls
    ) {
        List<Map<String, Object>> responseParts = new ArrayList<>();
        for (JsonNode call : functionCalls) {
            String toolName = call.path("name").asString();
            Map<String, Object> args = call.has("args") && call.get("args").isObject()
                    ? objectMapper.convertValue(call.get("args"), MAP_TYPE)
                    : Map.of();

            String toolOutput = toolRegistry.execute(toolName, new ToolRequest(userId, sessionId, args));
            responseParts.add(Map.of(
                    "functionResponse", Map.of(
                            "name", toolName,
                            "response", Map.of("result", toolOutput)
                    )
            ));
        }
        contents.add(Map.of("role", "user", "parts", responseParts));
    }

    private String extractTextReply(JsonNode parts) {
        StringBuilder reply = new StringBuilder();
        for (JsonNode part : parts) {
            if (part.has("text")) {
                if (!reply.isEmpty()) {
                    reply.append("\n");
                }
                reply.append(part.get("text").asString());
            }
        }
        String text = reply.toString().trim();
        if (text.isEmpty()) {
            throw new AiGatewayException("Gemini API returned no text reply");
        }
        return text;
    }
}
