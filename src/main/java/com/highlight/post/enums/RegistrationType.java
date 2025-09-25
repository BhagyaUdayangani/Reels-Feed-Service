package com.highlight.post.enums;

import lombok.Getter;

@Getter
public enum RegistrationType {
    REGISTRATION_TYPE_CLUB("CLUB"),
    REGISTRATION_TYPE_PLAYER("PLAYER"),
    REGISTRATION_TYPE_FAN("FAN"),
    REGISTRATION_TYPE_ADVERTISER("ADVERTISER"),
    REGISTRATION_TYPE_OTHER_PROFESSIONAL("OTHER_PROFESSIONAL");

    private final String value;

    RegistrationType(String value) {
        this.value = value;
    }
}

