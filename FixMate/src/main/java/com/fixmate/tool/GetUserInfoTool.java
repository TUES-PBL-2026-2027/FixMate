package com.fixmate.tool;

import com.fixmate.repository.UserRepository;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class GetUserInfoTool implements AgentTool {

    public static final String TOOL_NAME = "get_user_info";

    private final UserRepository userRepository;

    public GetUserInfoTool(UserRepository userRepository) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository must not be null");
    }

    @Override
    public String name() {
        return TOOL_NAME;
    }

    @Override
    public String description() {
        return "Returns the authenticated user's display username and email so you can address them by name.";
    }

    @Override
    public Map<String, Object> parametersSchema() {
        return Map.of("type", "OBJECT", "properties", Map.of());
    }

    @Override
    public String execute(ToolRequest request) {
        return userRepository.findById(request.userId())
                .map(user -> "Username: " + user.getUsername() + ", Email: " + user.getEmail())
                .orElse("User not found.");
    }
}
