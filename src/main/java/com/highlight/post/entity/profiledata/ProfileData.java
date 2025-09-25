package com.highlight.post.entity.profiledata;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.highlight.post.entity.primary_user_data.cascadetables.TeamsPlayed;
import com.highlight.post.entity.profiledata.cascadetables.*;
import com.highlight.post.entity.request.Achievements;
import com.highlight.post.entity.request.ClubExtraDetailsRequest;
import com.highlight.post.entity.request.InstituteDetails;
import lombok.*;

import java.util.List;
import java.util.Set;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@ToString
public class ProfileData {
    private String id;
    private String longDescription;
    private String shortDescription;
    private String authUserId;
    private String phoneNumber;
    private Set<String> languages;
    private Set<String> skills;
    private List<UserMobileNumber> userMobileNumbers;
    private List<Bookmarks> bookmarks;
    private List<UserAddress> userAddress;
    private List<UserExperience> userExperience;
    private List<UserVideo> userVideos;
    private long createdDate;
    private long updatedDate;
    private List<Achievements> achievements;
    private List<InstituteDetails> instituteDetails;
    private List<TeamsPlayed> teamsPlayedList;
    private List<CareerHighlight> careerHighlight;

    //fan
    private String famAllTimeSportingMoment;
    private List<String> topFiveFamAllTimePlayers;
    private List<String> topFiveFamCurrentTeams;
    private List<String> topFiveFamCurrentPlayers;

    // Club
    private String clubDescription;
    private List<ClubExtraDetailsRequest.Accomplishment> accomplishments;
    private List<String> values;
    private String teamGoal;
}
