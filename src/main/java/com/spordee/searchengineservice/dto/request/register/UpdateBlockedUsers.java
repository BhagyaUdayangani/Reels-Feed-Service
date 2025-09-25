package com.spordee.searchengineservice.dto.request.register;


import lombok.*;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class UpdateBlockedUsers {

    private String authUserId;
    private String blockedUserId;
    private Boolean isBlocked;
    private Boolean isPlayer;
    private Boolean isFan;
    private Boolean isOtherProf;
    private Boolean isClub;

}
