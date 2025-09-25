package com.highlight.post.entity.request;

import com.highlight.post.enums.Sport;
import com.highlight.post.enums.UserRole;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.List;
import java.util.Set;

@Getter
@Setter
@Builder
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class ReelRequest {

    private String userName;
    private UserRole role;
    private Sport primarySport;
    private Set<Sport> secondarySport;
    private String country;
    private Long regDate;
    @Size(max = 700, message = "followersIds list cannot have more than 700 elements")
    private List<String> followersIds;
    private Integer postCount;

}
