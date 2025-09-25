package com.highlight.post.entity.request;

import com.highlight.post.entity.Highlights;
import lombok.*;

import java.util.List;

@Getter
@Setter
@Builder
@ToString(exclude = {"highlights"})
@AllArgsConstructor
@NoArgsConstructor
public class ReelStatusRequest {

    private String authUserId;
    private List<Long> reelIds;
    private List<Highlights> highlights;

}
