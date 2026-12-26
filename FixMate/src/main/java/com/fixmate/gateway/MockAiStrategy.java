package com.fixmate.gateway;

import com.fixmate.tool.AiToolRegistry;
import com.fixmate.tool.GetDeviceManualTool;
import com.fixmate.tool.GetUserDevicesTool;
import com.fixmate.tool.GetUserInfoTool;
import com.fixmate.tool.ToolRequest;
import java.util.Map;
import java.util.Objects;

public class MockAiStrategy implements AiClientStrategy {

    public static final String STRATEGY_NAME = "mock";

    private final AiToolRegistry toolRegistry;

    public MockAiStrategy(AiToolRegistry toolRegistry) {
        this.toolRegistry = Objects.requireNonNull(toolRegistry, "toolRegistry must not be null");
    }

    @Override
    public String strategyName() {
        return STRATEGY_NAME;
    }

    @Override
    public String generateReply(AiConversationContext context) {
        Objects.requireNonNull(context, "context must not be null");

        String userInfo = toolRegistry.execute(
                GetUserInfoTool.TOOL_NAME,
                new ToolRequest(context.userId(), context.sessionId(), Map.of())
        );
        String greeting = buildGreeting(userInfo);

        if (context.userDeviceId() != null) {
            String manual = toolRegistry.execute(
                    GetDeviceManualTool.TOOL_NAME,
                    new ToolRequest(context.userId(), context.sessionId(), Map.of("userDeviceId", context.userDeviceId()))
            );
            return greeting + " Here is what I found for your device:\n" + manual;
        }

        String devicesSummary = toolRegistry.execute(
                GetUserDevicesTool.TOOL_NAME,
                new ToolRequest(context.userId(), context.sessionId(), Map.of())
        );
        return greeting + " Here are your registered devices:\n" + devicesSummary
                + "\nTell me which device has an issue and I will help diagnose it.";
    }

    private String buildGreeting(String userInfo) {
        String prefix = "Username: ";
        if (userInfo.startsWith(prefix)) {
            int commaIndex = userInfo.indexOf(',');
            String username = commaIndex > prefix.length()
                    ? userInfo.substring(prefix.length(), commaIndex).trim()
                    : userInfo.substring(prefix.length()).trim();
            if (!username.isEmpty()) {
                return "Hi " + username + "!";
            }
        }
        return "Hi!";
    }
}
