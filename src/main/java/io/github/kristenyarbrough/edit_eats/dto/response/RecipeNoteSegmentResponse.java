package io.github.kristenyarbrough.edit_eats.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class RecipeNoteSegmentResponse {

    private String text;
    private Boolean bold;
    private Boolean italic;
    private String linkUrl;

}
