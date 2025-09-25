package com.highlight.post.entity.request;

import com.highlight.post.dto.CreateReels;
import com.highlight.post.entity.Highlights;
import lombok.*;

import java.util.List;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class CreateReelsDto {

        private Long postId;

        private String userName;

        private Boolean isPremium;

        private List<CreateReels> reelsList;

        private Highlights refReel;

}
