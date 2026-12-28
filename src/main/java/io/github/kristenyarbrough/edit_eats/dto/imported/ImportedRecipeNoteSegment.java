package io.github.kristenyarbrough.edit_eats.dto.imported;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImportedRecipeNoteSegment {

    private String text;
    private Boolean bold;
    private Boolean italic;
    private String linkUrl;

}
