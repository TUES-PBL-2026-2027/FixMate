package com.fixmate.tool;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class AiToolRegistry {

    private final Map<String, AgentTool> toolsByName;

    public AiToolRegistry(List<AgentTool> tools) {
        Objects.requireNonNull(tools, "tools must not be null");
        Map<String, AgentTool> registered = new LinkedHashMap<>();
        for (AgentTool tool : tools) {
            if (registered.put(tool.name(), tool) != null) {
                throw new IllegalStateException("Duplicate AI tool name: " + tool.name());
            }
        }
        this.toolsByName = Collections.unmodifiableMap(registered);
    }

    public Collection<AgentTool> getAllTools() {
        return toolsByName.values();
    }

    public boolean hasTool(String toolName) {
        return toolName != null && toolsByName.containsKey(toolName);
    }

    public String execute(String toolName, ToolRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        AgentTool tool = toolsByName.get(toolName);
        if (tool == null) {
            return "Unknown tool: " + toolName;
        }
        return tool.execute(request);
    }
}
