package io.github.kristenyarbrough.edit_eats.dto.request;

import io.github.kristenyarbrough.edit_eats.domain.Difficulty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class CreateRecipeRequest {

    @NotBlank
    private String name;

    @NotNull
    @Min(0)
    private Integer prepMinutes;

    @NotNull
    @Min(0)
    private Integer cookMinutes;

    @Min(0)
    private Integer passiveMinutes;

    @NotNull
    @Min(1)
    private Integer servings;

    @NotNull
    private Difficulty difficulty;

    private String sourceUrl;
    private String imageUrl;
    private String storageInstructions;
    private String freezerInstructions;

    @Valid
    private List<CreateRecipeIngredientRequest> ingredients;

    @Valid
    private List<CreateRecipeIngredientSectionRequest> ingredientSections = new ArrayList<>();

    @Valid
    private List<CreateRecipeStepRequest> steps;

    @Valid
    private List<CreateRecipeInstructionSectionRequest> instructionSections = new ArrayList<>();

    @Valid
    private List<CreateRecipeNoteRequest> notes = new ArrayList<>();

    @Valid
    private List<CreateRecipeCategoryRequest> categories = new ArrayList<>();

}