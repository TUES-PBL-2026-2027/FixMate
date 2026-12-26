package com.fixmate.gateway;

public interface AiClientStrategy {

    String strategyName();

    String generateReply(AiConversationContext context);
}
