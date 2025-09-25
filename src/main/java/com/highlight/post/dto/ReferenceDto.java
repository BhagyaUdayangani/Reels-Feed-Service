package com.highlight.post.dto;

import com.highlight.post.enums.Sport;
import lombok.*;

import java.util.List;

@Getter
@Setter
@ToString
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReferenceDto {

    private Long id;
    private String authUserId;
    private String fullName;
    private Sport sport;
    private String profileImageUrl;
    private List<String> tags;
    private String role;
    private Boolean status;
    private Boolean premium;
    private Boolean verified;
    private String caption;
    private Long createdAt;

}
