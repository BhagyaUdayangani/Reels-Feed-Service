package com.highlight.post.enums;

import lombok.Getter;

@Getter
public enum CommonMessages {
    REQUEST_SUCCESS("Success Request"),
    BAD_CREDENTIALS("Bad Credentials"),
    FORBIDDEN_ACCESS("FORBIDDEN Access"),
    REQUEST_FAIL("Fail Request"),
    REQUEST_NO_LONGER_USED("No Longer Used"),
    INTERNAL_SERVER_ERROR("INTERNAL SERVER ERROR"),
    NULL_ERROR("Highlight Reel not found"),
    REQUEST_CONFLICT("CONFLICT Request");

    private final String code;

    CommonMessages(String  code) {
        this.code = code;
    }

}
