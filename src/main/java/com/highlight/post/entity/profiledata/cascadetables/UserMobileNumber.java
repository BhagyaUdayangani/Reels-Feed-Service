package com.highlight.post.entity.profiledata.cascadetables;


import com.highlight.post.enums.UserTelephoneNumberTypes;
import lombok.*;

@AllArgsConstructor
@Builder
@NoArgsConstructor
@Getter
@Setter
public class UserMobileNumber {

    private String number;
    private UserTelephoneNumberTypes userTelephoneNumberTypes;
    private String countryCode;
    private String userName;
    private String createdDate;
    private String updatedDate;

}
