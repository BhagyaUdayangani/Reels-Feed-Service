package com.highlight.post.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.highlight.post.entity.primary_user_data.PrimaryUserDetails;
import lombok.*;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserSummaryData<T> {

    PrimaryUserDetails primaryData;
    T profileData;
    T tokenData;
    T sports;
    T followersData;
    T highlightsData;
    T tricksData;
    T imagesData;
}