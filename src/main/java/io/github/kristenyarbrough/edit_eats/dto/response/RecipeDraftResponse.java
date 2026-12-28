package io.github.kristenyarbrough.edit_eats.dto.response;

import io.github.kristenyarbrough.edit_eats.domain.Difficulty;
import io.github.kristenyarbrough.edit_eats.dto.imported.ImportedRecipeNote;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class RecipeDraftResponse {

    private String name;

    private Integer prepMinutes;
    private Integer cookMinutes;
    private Integer activeMinutes;
    private Integer passiveMinutes;
    private Integer totalMinutes;

    private Integer servings;
    private Difficulty difficulty;

    private String sourceUrl;
    private String imageUrl;

    private String storageInstructions;
    private String freezerInstructions;

    private List<ImportedIngredientResponse> ingredients;
    private List<ImportedIngredientSectionResponse> ingredientSections;

    private List<RecipeStepResponse> steps;
    private List<RecipeInstructionSectionResponse> instructionSections;

    private List<ImportedRecipeNote> notes;

    private List<RecipeCategoryResponse> categories;

}
