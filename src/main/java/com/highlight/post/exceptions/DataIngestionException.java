package com.highlight.post.exceptions;

public class DataIngestionException extends RuntimeException {
    public DataIngestionException(String message) {
        super(message);
    }

    public DataIngestionException(String message, Throwable cause) {
        super(message, cause);
    }
}

