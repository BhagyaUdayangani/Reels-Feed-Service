package com.highlight.post.util;

import com.highlight.post.enums.Message;
import com.highlight.post.enums.Status;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.HashMap;
import java.util.Map;

public class CustomResponseHandler {

    private CustomResponseHandler() {}

    public static ResponseEntity<Object> responseBuilder(Status status, Object data, HttpStatus httpStatus, boolean error, Message message, String description) {
        return getObjectResponseEntity(status, data, httpStatus, error, message, description);
    }

    private static ResponseEntity<Object> getObjectResponseEntity(Status status, Object data, HttpStatus httpStatus, boolean error, Message message, String description) {
        Map<String, Object> response = new HashMap<>();

        // Building the "meta" object
        Map<String, Object> metaObject = new HashMap<>();
        metaObject.put("error", error);
        metaObject.put("message", message);
        metaObject.put("statusCode", httpStatus.value());
        metaObject.put("description", description);

        // Constructing the final response
        response.put("status", status);
        response.put("data", data);
        response.put("meta", metaObject);

        return new ResponseEntity<>(response, httpStatus);
    }
}

