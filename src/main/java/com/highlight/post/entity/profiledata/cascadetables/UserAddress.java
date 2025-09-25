package com.highlight.post.entity.profiledata.cascadetables;

import com.highlight.post.enums.AddressStatus;
import lombok.*;
import org.springframework.data.geo.Point;

@Getter
@Setter
@NoArgsConstructor
@Builder
@AllArgsConstructor
public class UserAddress {

    private String addressLineOne;
    private String addressLineTwo;
    private String userName;
    private String addressLineThree;
    private Point point;
    private AddressStatus addressStatus;
    private String zipCode;
    private String createdDate;
    private String updatedDate;

}

