package com.highlight.post.entity.request.queue;


import lombok.*;
import java.util.List;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class AddRequestDto {

    private String userName;

    private List<String> ids;

}
