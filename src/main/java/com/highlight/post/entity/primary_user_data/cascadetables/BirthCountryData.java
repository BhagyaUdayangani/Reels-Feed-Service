package com.highlight.post.entity.primary_user_data.cascadetables;

import lombok.*;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class BirthCountryData {
    private String birthCountry;
    private String cityOfBirth;
    private String flag;
    private String iso3;

}
