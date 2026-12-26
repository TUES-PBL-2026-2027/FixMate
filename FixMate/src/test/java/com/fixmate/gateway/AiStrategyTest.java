package com.fixmate.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fixmate.domain.Device;
import com.fixmate.domain.MessageSender;
import com.fixmate.domain.Role;
import com.fixmate.domain.User;
import com.fixmate.domain.UserDevice;
import com.fixmate.repository.DeviceRepository;
import com.fixmate.repository.UserDeviceRepository;
import com.fixmate.repository.UserRepository;
import com.fixmate.tool.AiToolRegistry;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@Transactional
class AiStrategyTest {

    private static final Instant FIXED_TIME = Instant.parse("2026-04-05T10:00:00Z");

    private final AiToolRegistry toolRegistry;
    private final UserRepository userRepository;
    private final DeviceRepository deviceRepository;
    private final UserDeviceRepository userDeviceRepository;
    private final ObjectMapper objectMapper;

    @Autowired
    AiStrategyTest(
            AiToolRegistry toolRegistry,
            UserRepository userRepository,
            DeviceRepository deviceRepository,
            UserDeviceRepository userDeviceRepository,
            ObjectMapper objectMapper
    ) {
        this.toolRegistry = toolRegistry;
        this.userRepository = userRepository;
        this.deviceRepository = deviceRepository;
        this.userDeviceRepository = userDeviceRepository;
        this.objectMapper = objectMapper;
    }

    @Test
    void mockAiStrategy_usesToolsToGreetAndReadDeviceOrList() {
        User vesko = userRepository.save(new User(null, "vesko@example.com", "vesko", "hash", Role.USER, FIXED_TIME));
        Device washer = deviceRepository.save(
                new Device(null, "EcoBubble", "Washing Machine", "Samsung", "WW90T", "Error 4E: check inlet hose.")
        );
        UserDevice owned = userDeviceRepository.save(new UserDevice(null, vesko.getId(), washer, "SN-1", FIXED_TIME));

        MockAiStrategy strategy = new MockAiStrategy(toolRegistry);

        String manualReply = strategy.generateReply(new AiConversationContext(
                vesko.getId(),
                owned.getId(),
                "system",
                List.of(new AiTurn(MessageSender.USER, "My washer shows 4E"))
        ));
        assertTrue(manualReply.contains("Hi vesko!"));
        assertTrue(manualReply.contains("Error 4E: check inlet hose."));

        String devicesReply = strategy.generateReply(new AiConversationContext(
                vesko.getId(),
                null,
                "system",
                List.of(new AiTurn(MessageSender.USER, "What devices do I have?"))
        ));
        assertTrue(devicesReply.contains("Hi vesko!"));
        assertTrue(devicesReply.contains("EcoBubble"));
    }

    @Test
    void geminiAiStrategy_executesFunctionCallRoundTripAndReturnsFinalText() throws IOException {
        User vesko = userRepository.save(new User(null, "vesko@example.com", "vesko", "hash", Role.USER, FIXED_TIME));
        AtomicInteger requestCount = new AtomicInteger(0);

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1beta/models/gemini-2.5-flash:generateContent", exchange -> {
            int attempt = requestCount.incrementAndGet();
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String responseJson;
            if (attempt == 1) {
                responseJson = """
                        {
                          "candidates": [{
                            "content": {
                              "role": "model",
                              "parts": [{
                                "functionCall": {
                                  "name": "get_user_info",
                                  "args": {}
                                }
                              }]
                            }
                          }]
                        }
                        """;
            } else {
                assertTrue(body.contains("Username: vesko"));
                responseJson = """
                        {
                          "candidates": [{
                            "content": {
                              "role": "model",
                              "parts": [{
                                "text": "Hello vesko, I checked your account and I am ready to help!"
                              }]
                            }
                          }]
                        }
                        """;
            }
            byte[] responseBytes = responseJson.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, responseBytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(responseBytes);
            }
        });
        server.start();

        try {
            String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/v1beta/models";
            GeminiAiStrategy strategy = new GeminiAiStrategy(
                    toolRegistry,
                    objectMapper,
                    HttpClient.newHttpClient(),
                    "test-api-key",
                    "gemini-2.5-flash",
                    baseUrl
            );

            String reply = strategy.generateReply(new AiConversationContext(
                    vesko.getId(),
                    null,
                    "You are FixMate",
                    List.of(new AiTurn(MessageSender.USER, "Hi!"))
            ));

            assertEquals(2, requestCount.get());
            assertEquals("Hello vesko, I checked your account and I am ready to help!", reply);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void geminiAiStrategy_non2xxStatus_throwsAiGatewayException() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1beta/models/gemini-2.5-flash:generateContent", exchange -> {
            byte[] responseBytes = "{\"error\":\"unauthorized\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(401, responseBytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(responseBytes);
            }
        });
        server.start();

        try {
            String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/v1beta/models";
            GeminiAiStrategy strategy = new GeminiAiStrategy(
                    toolRegistry,
                    objectMapper,
                    HttpClient.newHttpClient(),
                    "bad-key",
                    "gemini-2.5-flash",
                    baseUrl
            );

            assertThrows(AiGatewayException.class, () -> strategy.generateReply(new AiConversationContext(
                    1L,
                    null,
                    "You are FixMate",
                    List.of(new AiTurn(MessageSender.USER, "Hi!"))
            )));
        } finally {
            server.stop(0);
        }
    }
}
