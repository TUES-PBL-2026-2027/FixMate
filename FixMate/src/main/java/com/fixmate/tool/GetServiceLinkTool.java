package com.fixmate.tool;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class GetServiceLinkTool implements AgentTool {

    public static final String TOOL_NAME = "get_service_link";
    private static final String BASE_SERVICE_URL = "https://service.fixmate.local/book";

    @Override
    public String name() {
        return TOOL_NAME;
    }

    @Override
    public String description() {
        return "Returns an authorized repair service booking URL for a device brand and category.";
    }

    @Override
    public Map<String, Object> parametersSchema() {
        return Map.of(
                "type", "OBJECT",
                "properties", Map.of(
                        "brand", Map.of("type", "STRING", "description", "Device brand, e.g. Samsung"),
                        "category", Map.of("type", "STRING", "description", "Device category, e.g. Washing Machine")
                )
        );
    }

    @Override
    public String execute(ToolRequest request) {
        String brand = request.getStringArgument("brand");
        String category = request.getStringArgument("category");

        StringBuilder url = new StringBuilder(BASE_SERVICE_URL);
        boolean hasQuery = false;
        if (brand != null) {
            url.append("?brand=").append(encodeParam(brand));
            hasQuery = true;
        }
        if (category != null) {
            url.append(hasQuery ? "&category=" : "?category=").append(encodeParam(category));
        }
        return "You can book an authorized service appointment here: " + url;
    }

    private String encodeParam(String value) {
        return URLEncoder.encode(value.toLowerCase(Locale.ROOT), StandardCharsets.UTF_8);
    }
}
