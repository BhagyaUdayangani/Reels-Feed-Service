package com.highlight.post.enums;

import lombok.Getter;

@Getter
public enum UserRole {

    ROLE_COACH("COACH"),
    ROLE_FAN("FAN"),
    ROLE_SYS_ADMIN("SYS_ADMIN"),
    ROLE_PLAYER("PLAYER"),
    ROLE_CLUB_OWNER("CLUB"),
    ROLE_GUEST("GUEST"),
    ROLE_ADVERTISER("ADVERTISER"),
    ROLE_SUB_ADMIN("SUB_ADMIN"),
    ROLE_OTHER_PROFESSIONAL("OTHER_PROFESSIONAL");

    private final String value;

    UserRole(String value) {
        this.value = value;
    }

}
