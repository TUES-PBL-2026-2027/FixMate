package com.fixmate.gateway;

import com.fixmate.domain.MessageSender;
import java.util.Objects;

public record AiTurn(MessageSender sender, String content) {

    public AiTurn {
        Objects.requireNonNull(sender, "sender must not be null");
        Objects.requireNonNull(content, "content must not be null");
    }
}
