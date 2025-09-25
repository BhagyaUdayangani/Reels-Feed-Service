package com.highlight.post.entity.profiledata.cascadetables;

import lombok.*;

@AllArgsConstructor
@Builder
@NoArgsConstructor
@Setter
@Getter
public class Bookmarks {

    private String postId;
    private String userName;
    private String createdDate;
    private String updatedDate;
}
