package io.github.kristenyarbrough.edit_eats.dto.request;

import lombok.Data;

@Data
public class CreateRecipeNoteSegmentRequest {

    private String text;
    private Boolean bold;
    private Boolean italic;
    private String linkUrl;

}
