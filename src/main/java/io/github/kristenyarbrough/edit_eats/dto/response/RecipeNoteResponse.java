package io.github.kristenyarbrough.edit_eats.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class RecipeNoteResponse {

    private Integer number;
    private List<RecipeNoteSegmentResponse> content;

}
