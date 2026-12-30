package io.github.kristenyarbrough.edit_eats.dto.request;

import jakarta.validation.Valid;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class CreateRecipeNoteRequest {

    private Integer number;

    @Valid
    private List<CreateRecipeNoteSegmentRequest> content = new ArrayList<>();

}
