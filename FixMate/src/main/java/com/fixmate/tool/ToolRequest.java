package com.fixmate.tool;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

public record ToolRequest(Long userId, Long sessionId, Map<String, Object> arguments) {

    public ToolRequest {
        Objects.requireNonNull(userId, "userId must not be null");
        arguments = arguments == null ? Map.of() : Collections.unmodifiableMap(arguments);
    }

    public ToolRequest(Long userId, Map<String, Object> arguments) {
        this(userId, null, arguments);
    }

    public String getStringArgument(String key) {
        Object value = arguments.get(key);
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }

    public Long getLongArgument(String key) {
        Object value = arguments.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value).trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    public Boolean getBooleanArgument(String key) {
        Object value = arguments.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof Boolean bool) {
            return bool;
        }
        String text = String.valueOf(value).trim();
        if ("true".equalsIgnoreCase(text)) {
            return true;
        }
        if ("false".equalsIgnoreCase(text)) {
            return false;
        }
        return null;
    }
}
