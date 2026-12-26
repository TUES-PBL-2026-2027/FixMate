package com.fixmate.service.exception;

public class InvalidChatInputException extends RuntimeException {

    public InvalidChatInputException(String message) {
        super(message);
    }
}
