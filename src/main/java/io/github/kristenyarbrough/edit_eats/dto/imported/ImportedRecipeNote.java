package io.github.kristenyarbrough.edit_eats.dto.imported;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImportedRecipeNote {

    private Integer number;
    private List<ImportedRecipeNoteSegment> content;

}
