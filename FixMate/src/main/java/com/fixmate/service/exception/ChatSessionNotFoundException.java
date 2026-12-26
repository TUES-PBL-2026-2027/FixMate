package com.fixmate.service.exception;

public class ChatSessionNotFoundException extends RuntimeException {

    public ChatSessionNotFoundException(Long id) {
        super("Chat session with id " + id + " was not found");
    }
}
