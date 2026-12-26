package com.fixmate.tool;

import java.util.Map;

public interface AgentTool {

    String name();

    String description();

    Map<String, Object> parametersSchema();

    String execute(ToolRequest request);
}
