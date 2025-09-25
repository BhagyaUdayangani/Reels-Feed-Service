package com.highlight.post.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
public class RuntimeExceptions extends RuntimeException{

    public RuntimeExceptions(String message) {
        super(message);
    }

    public RuntimeExceptions(String message, Throwable cause) {
        super(message, cause);
    }

}
