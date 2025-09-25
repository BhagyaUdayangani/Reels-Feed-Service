package com.highlight.post.entity.primary_user_data.cascadetables;

import lombok.*;

import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class ResidenceData {
    private List<String> citizenship;
    private String countryOfResidence;
    private String cityOfResidence;
    private String flag;
    private String iso3;
}
