package com.highlight.post.dto;

import lombok.*;

import java.util.Set;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class UsersAnalyticsRequest {
    private String userName;
    private Set<String> authUserIds;
}