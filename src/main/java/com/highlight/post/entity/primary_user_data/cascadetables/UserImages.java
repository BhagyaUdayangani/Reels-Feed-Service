package com.highlight.post.entity.primary_user_data.cascadetables;

import com.highlight.post.enums.ImageType;
import lombok.*;

import java.io.Serializable;


@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class UserImages implements Serializable {

    private String imageUrl;
    private boolean isActive;
    private ImageType imageType;
    private String description;
    private long createdDate;
    private long updatedDate;

}
