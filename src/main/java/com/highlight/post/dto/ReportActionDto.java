package com.highlight.post.dto;

import lombok.*;

@ToString
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ReportActionDto {

    private Long id;
    private Long actionId;
    private String reporter;
    private String reason;
    private Long createdAt;
    private long updatedAt;
    private boolean status;

}
