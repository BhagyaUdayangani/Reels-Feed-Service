package com.highlight.post.exceptions;

public class InvalidPostRequestException extends RuntimeException {
    public InvalidPostRequestException(String message) {
        super(message);
    }
}
