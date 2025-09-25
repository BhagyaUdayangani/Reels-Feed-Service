package com.highlight.post.dto;

import lombok.*;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class DeleteRequestDto {

    private String userName;

    private Long id;

}
