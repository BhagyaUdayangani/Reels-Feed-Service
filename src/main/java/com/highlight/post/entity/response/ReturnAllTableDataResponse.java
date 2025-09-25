package com.highlight.post.entity.response;

import com.highlight.post.dto.UserSportsDto;
import com.highlight.post.entity.primary_user_data.PrimaryUserDetails;
import com.highlight.post.entity.profiledata.ProfileData;
import lombok.*;

import java.util.ArrayList;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ReturnAllTableDataResponse {
    private ProfileData profileData;
    private PrimaryUserDetails primaryData;
    private ArrayList<UserSportsDto> sports;

}
