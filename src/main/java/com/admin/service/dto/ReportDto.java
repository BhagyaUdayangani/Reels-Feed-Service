package com.admin.service.dto;

import com.highlight.post.dto.ReportActionDto;
import com.highlight.post.enums.ContentType;
import lombok.*;

import java.util.List;

@ToString
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ReportDto {

    private Long id;
    private ContentType contentType;
    private Boolean isPremium;
    private Integer actionCount;
    private Long postId;
    private Long flaggedAt;
    private Integer count;
    private String authUserId;
    private boolean status;
    private boolean flagged;
    private List<ReportActionDto> reportActions;

}
