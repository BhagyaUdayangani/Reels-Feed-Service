package com.highlight.post.entity.primary_user_data;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.highlight.post.entity.primary_user_data.cascadetables.BirthCountryData;
import com.highlight.post.entity.primary_user_data.cascadetables.ResidenceData;
import com.highlight.post.entity.primary_user_data.cascadetables.UserImages;
import com.highlight.post.enums.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.List;
import java.util.Set;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ToString
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PrimaryUserDetails {

    @NotNull
    private String id;

    private String firstName;

    private String lastName;

    private String fullName;

    private RegistrationType registrationType;

    private long birthDay;

    @Email
    private String userEmail;

    private String phoneNumber;

    private SportsGender sportsGender;

    private String countryCode;

    private Set<String> languages;

    private boolean isPremium;

    private String authUserId;

    private UserStatus userStatus;

    private boolean isOpenJob;

    private boolean isVerified;

    private long createdDate;

    private long updatedDate;

    private List<String> roles;

    private List<UserImages> userImage;

    private String height;

    private String weight;

    private String favClubTeam;

    private String favPlayer;

    private Sport favSport;

    private BirthCountryData birthCountryData;

    private ResidenceData residenceData;

    private Sport primarySport;

    // OTHER_PROFESSIONAL
    private Profession profession;

    private String quickIntroduction;

    private String longIntroduction;

    private Set<Sport> secondaryFavSports;

    private String favAllTimePlayer;

    private String favNationalTeam;

    private String clubName;

    private Sport clubSport;

    private String clubNickName;

    private SportsGender clubGender;

    private long clubStartDate;

    private String clubCountry;

    private String clubCity;

    private ClubLevel clubLevel;

    private String league;

    private List<AgeGroup> ageGroup;

    private Set<String> colors;

    private String website;

    private String representativeName;

    private String representativeEmail;

    private String representativePhone;

    private String representativeClubPosition;

    private String firstDocument;

    private String secondDocument;

    private Approves approveStage;

    @Builder.Default
    private boolean isPrivate = false;

    private Set<String> blockList;

    private Set<String> blockedByList;
}