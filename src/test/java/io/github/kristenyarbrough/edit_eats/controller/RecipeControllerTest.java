package io.github.kristenyarbrough.edit_eats.controller;

import io.github.kristenyarbrough.edit_eats.domain.RecipeIngredientSection;
import io.github.kristenyarbrough.edit_eats.dto.request.*;
import io.github.kristenyarbrough.edit_eats.dto.response.*;
import io.github.kristenyarbrough.edit_eats.service.RecipeImportService;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;
import io.github.kristenyarbrough.edit_eats.domain.Difficulty;
import io.github.kristenyarbrough.edit_eats.domain.Recipe;
import io.github.kristenyarbrough.edit_eats.domain.Unit;

import io.github.kristenyarbrough.edit_eats.service.RecipeService;
import org.springframework.http.MediaType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@WebMvcTest(RecipeController.class)
class RecipeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private RecipeService recipeService;

    @MockitoBean
    private RecipeImportService recipeImportService;

    @Test
    void shouldCreateRecipe() throws Exception {

        CreateRecipeRequest request = createRequest();

        Recipe recipe = Recipe.builder()
                .id(1L)
                .name("Scrambled Eggs")
                .prepMinutes(2)
                .cookMinutes(5)
                .servings(2)
                .difficulty(Difficulty.EASY)
                .createdAt(LocalDateTime.now())
                .lastModifiedAt(LocalDateTime.now())
                .build();

        when(recipeService.createRecipe(any(CreateRecipeRequest.class)))
                .thenReturn(recipe);

        mockMvc.perform(post("/api/recipes")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Scrambled Eggs"))
                .andExpect(jsonPath("$.servings").value(2))
                .andExpect(jsonPath("$.difficulty").value("EASY"))
                .andExpect(jsonPath("$.prepMinutes").value(2))
                .andExpect(jsonPath("$.cookMinutes").value(5));

        verify(recipeService).createRecipe(any(CreateRecipeRequest.class));

    }

    @Test
    void shouldGetRecipe() throws Exception {

        RecipeResponse response = RecipeResponse.builder()
                .id(1L)
                .name("Scrambled Eggs")
                .prepMinutes(2)
                .cookMinutes(5)
                .servings(2)
                .totalMinutes(7)
                .formattedTotalTime("7 mins")
                .difficulty(Difficulty.EASY)
                .createdAt(LocalDateTime.now())
                .lastModifiedAt(LocalDateTime.now())
                .build();

        when(recipeService.getRecipe(1L))
                .thenReturn(response);

        mockMvc.perform(get("/api/recipes/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Scrambled Eggs"))
                .andExpect(jsonPath("$.prepMinutes").value(2))
                .andExpect(jsonPath("$.cookMinutes").value(5))
                .andExpect(jsonPath("$.servings").value(2))
                .andExpect(jsonPath("$.difficulty").value("EASY"))
                .andExpect(jsonPath("$.totalMinutes").value(7))
                .andExpect(jsonPath("$.formattedTotalTime").value("7 mins"));

        verify(recipeService).getRecipe(1L);

    }

    @Test
    void shouldGetRecipeWithNestedSections() throws Exception {

        RecipeStepResponse topLevelStep = RecipeStepResponse.builder()
                .stepNumber(1)
                .instruction("Prepare the ingredients.")
                .build();

        RecipeStepResponse nestedStep = RecipeStepResponse.builder()
                .stepNumber(2)
                .instruction("Add the sauce.")
                .build();

        RecipeIngredientResponse nestedIngredient = RecipeIngredientResponse.builder()
                .ingredientId(2L)
                .ingredientName("Salt")
                .quantity(new BigDecimal("1"))
                .unit(Unit.TSP)
                .optional(false)
                .build();

        RecipeIngredientSectionResponse garnishSection =
                RecipeIngredientSectionResponse.builder()
                        .name("Garnish")
                        .ingredients(List.of(nestedIngredient))
                        .sections(List.of())
                        .build();

        RecipeIngredientSectionResponse sauceSection =
                RecipeIngredientSectionResponse.builder()
                        .name("Sauce")
                        .ingredients(List.of())
                        .sections(List.of(garnishSection))
                        .build();

        RecipeInstructionSectionResponse sauceInstructionSection =
                RecipeInstructionSectionResponse.builder()
                        .name("Sauce")
                        .steps(List.of(nestedStep))
                        .sections(List.of())
                        .build();

        RecipeInstructionSectionResponse methodSection =
                RecipeInstructionSectionResponse.builder()
                        .name("Method")
                        .steps(List.of())
                        .sections(List.of(sauceInstructionSection))
                        .build();

        RecipeResponse response = RecipeResponse.builder()
                .id(1L)
                .name("Scrambled Eggs")
                .ingredients(List.of())
                .ingredientSections(List.of(sauceSection))
                .steps(List.of(topLevelStep))
                .instructionSections(List.of(methodSection))
                .categories(List.of())
                .build();

        when(recipeService.getRecipe(1L))
                .thenReturn(response);

        mockMvc.perform(get("/api/recipes/1"))
                .andExpect(status().isOk())

                // Top-level step
                .andExpect(jsonPath("$.steps.length()").value(1))
                .andExpect(jsonPath("$.steps[0].instruction")
                        .value("Prepare the ingredients."))

                // Nested ingredient sections
                .andExpect(jsonPath("$.ingredientSections.length()").value(1))
                .andExpect(jsonPath("$.ingredientSections[0].name")
                        .value("Sauce"))
                .andExpect(jsonPath("$.ingredientSections[0].ingredients.length()")
                        .value(0))
                .andExpect(jsonPath("$.ingredientSections[0].sections.length()")
                        .value(1))
                .andExpect(jsonPath("$.ingredientSections[0].sections[0].name")
                        .value("Garnish"))
                .andExpect(jsonPath(
                        "$.ingredientSections[0].sections[0].ingredients[0].ingredientName")
                        .value("Salt"))

                // Nested instruction sections
                .andExpect(jsonPath("$.instructionSections.length()").value(1))
                .andExpect(jsonPath("$.instructionSections[0].name")
                        .value("Method"))
                .andExpect(jsonPath("$.instructionSections[0].steps.length()")
                        .value(0))
                .andExpect(jsonPath("$.instructionSections[0].sections.length()")
                        .value(1))
                .andExpect(jsonPath("$.instructionSections[0].sections[0].name")
                        .value("Sauce"))
                .andExpect(jsonPath(
                        "$.instructionSections[0].sections[0].steps[0].instruction")
                        .value("Add the sauce."));;

        verify(recipeService).getRecipe(1L);

    }

    @Test
    void shouldReturn404WhenRecipeDoesNotExist() throws Exception {

        when(recipeService.getRecipe(99L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Recipe not found: 99"));

        mockMvc.perform(get("/api/recipes/99"))
                .andExpect(status().isNotFound());

        verify(recipeService).getRecipe(99L);
    }

    @Test
    void shouldReturn400WhenNameIsBlank() throws Exception {

        CreateRecipeRequest request = createRequest();
        request.setName("");

        assertInvalidRequest(request);

    }

    @Test
    void shouldReturn400WhenNameIsWhitespace() throws Exception {

        CreateRecipeRequest request = createRequest();
        request.setName("  ");

        assertInvalidRequest(request);

    }

    @Test
    void shouldReturn400WhenPrepMinutesIsNull() throws Exception {

        CreateRecipeRequest request = createRequest();
        request.setPrepMinutes(null);

        assertInvalidRequest(request);

    }

    @Test
    void shouldReturn400WhenCookMinutesIsNull() throws Exception {

        CreateRecipeRequest request = createRequest();
        request.setCookMinutes(null);

        assertInvalidRequest(request);

    }

    @Test
    void shouldReturn400WhenServingsIsLessThan1() throws Exception {

        CreateRecipeRequest request = createRequest();
        request.setServings(0);

        assertInvalidRequest(request);

    }

    @Test
    void shouldReturn400WhenDifficultyIsNull() throws Exception {

        CreateRecipeRequest request = createRequest();
        request.setDifficulty(null);

        assertInvalidRequest(request);

    }

    @Test
    void shouldCreateRecipeWhenIngredientsAreOnlyInSection() throws Exception {

        CreateRecipeRequest request = createRequest();
        request.setIngredients(List.of());

        CreateRecipeIngredientSectionRequest ingredientSection = new CreateRecipeIngredientSectionRequest();

        ingredientSection.setName("Sauce");
        ingredientSection.setIngredients(List.of(createIngredient()));

        request.setIngredientSections(List.of(ingredientSection));

        mockMvc.perform(post("/api/recipes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        verify(recipeService).createRecipe(any(CreateRecipeRequest.class));

    }

    @Test
    void shouldCreateRecipeWhenStepsAreOnlyInSection() throws Exception {

        CreateRecipeRequest request = createRequest();
        request.setSteps(List.of());

        CreateRecipeInstructionSectionRequest instructionSection = new CreateRecipeInstructionSectionRequest();

        instructionSection.setName("Prepare sauce");
        instructionSection.setSteps(List.of(createStep()));

        request.setInstructionSections(List.of(instructionSection));

        mockMvc.perform(post("/api/recipes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        verify(recipeService).createRecipe(any(CreateRecipeRequest.class));

    }

    @Test
    void shouldCreateRecipeWhenIngredientQuantityIsNull() throws Exception {

        CreateRecipeRequest request = createRequest();

        CreateRecipeIngredientRequest ingredient = createIngredient();
        ingredient.setQuantity(null);

        request.setIngredients(List.of(ingredient));

        mockMvc.perform(post("/api/recipes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        verify(recipeService).createRecipe(any(CreateRecipeRequest.class));

    }

    @Test
    void shouldReturn400WhenIngredientIdIsNull() throws Exception {

        CreateRecipeRequest request = createRequest();

        CreateRecipeIngredientRequest ingredient = createIngredient();
        ingredient.setIngredientId(null);

        request.setIngredients(List.of(ingredient));

        assertInvalidRequest(request);
    }

    @Test
    void shouldReturn400WhenSubstitutionNameIsBlank() throws Exception {

        CreateRecipeRequest request = createRequest();

        CreateRecipeIngredientSubstitutionRequest substitution =
                new CreateRecipeIngredientSubstitutionRequest();
        substitution.setName("");

        CreateRecipeIngredientRequest ingredient = createIngredient();
        ingredient.setSubstitutions(List.of(substitution));

        request.setIngredients(List.of(ingredient));

        assertInvalidRequest(request);

    }

    @Test
    void shouldReturn400WhenSubstitutionNameIsWhiteSpace() throws Exception {

        CreateRecipeRequest request = createRequest();

        CreateRecipeIngredientSubstitutionRequest substitution =
                new CreateRecipeIngredientSubstitutionRequest();
        substitution.setName(" ");

        CreateRecipeIngredientRequest ingredient = createIngredient();
        ingredient.setSubstitutions(List.of(substitution));

        request.setIngredients(List.of(ingredient));

        assertInvalidRequest(request);

    }

    @Test
    void shouldReturn400WhenNestedSubstitutionNameIsBlank() throws Exception {

        CreateRecipeRequest request = createRequest();

        CreateRecipeIngredientSubstitutionRequest substitution =
                new CreateRecipeIngredientSubstitutionRequest();
        substitution.setName("");

        CreateRecipeIngredientRequest ingredient = createIngredient();
        ingredient.setSubstitutions(List.of(substitution));

        CreateRecipeIngredientSectionRequest section =
                new CreateRecipeIngredientSectionRequest();
        section.setName("Sauce");
        section.setIngredients(List.of(ingredient));

        request.setIngredientSections(List.of(section));

        assertInvalidRequest(request);

    }

    @Test
    void shouldReturn400WhenUpdateSubstitutionNameIsBlank() throws Exception {

        UpdateRecipeRequest request = updateValidRequest();

        CreateRecipeIngredientSubstitutionRequest substitution =
                new CreateRecipeIngredientSubstitutionRequest();
        substitution.setName("");

        CreateRecipeIngredientRequest ingredient = createIngredient();
        ingredient.setSubstitutions(List.of(substitution));

        request.setIngredients(List.of(ingredient));

        mockMvc.perform(put("/api/recipes/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(recipeService);

    }

    @Test
    void shouldCreateRecipeWhenIngredientUnitIsNull() throws Exception {

        CreateRecipeRequest request = createRequest();

        CreateRecipeIngredientRequest ingredient = createIngredient();
        ingredient.setUnit(null);

        request.setIngredients(List.of(ingredient));

        mockMvc.perform(post("/api/recipes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        verify(recipeService).createRecipe(any(CreateRecipeRequest.class));

    }

    @Test
    void shouldCreateRecipeWhenIngredientQuantityAndUnitAreNull() throws Exception {

        CreateRecipeRequest request = createRequest();

        CreateRecipeIngredientRequest ingredient = createIngredient();
        ingredient.setQuantity(null);
        ingredient.setUnit(null);

        request.setIngredients(List.of(ingredient));

        mockMvc.perform(post("/api/recipes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        verify(recipeService).createRecipe(any(CreateRecipeRequest.class));

    }

    @Test
    void shouldReturn400WhenIngredientQuantityIsZero() throws Exception {

        CreateRecipeRequest request = createRequest();

        CreateRecipeIngredientRequest ingredient = createIngredient();
        ingredient.setQuantity(BigDecimal.ZERO);

        request.setIngredients(List.of(ingredient));

        assertInvalidRequest(request);
    }

    @Test
    void shouldReturn400WhenIngredientQuantityIsNegative() throws Exception {

        CreateRecipeRequest request = createRequest();

        CreateRecipeIngredientRequest ingredient = createIngredient();
        ingredient.setQuantity(new BigDecimal("-1"));

        request.setIngredients(List.of(ingredient));

        assertInvalidRequest(request);
    }

    @Test
    void shouldReturn400WhenStepInstructionIsBlank() throws Exception {

        CreateRecipeRequest request = createRequest();

        CreateRecipeStepRequest step = createStep();
        step.setInstruction("");

        request.setSteps(List.of(step));

        assertInvalidRequest(request);
    }

    @Test
    void shouldDeleteRecipe() throws Exception {

        doNothing()
                .when(recipeService)
                .deleteRecipe(1L);

        mockMvc.perform(delete("/api/recipes/1"))
                .andExpect(status().isNoContent());

        verify(recipeService).deleteRecipe(1L);

    }

    @Test
    void shouldReturnNotFoundWhenDeletingNonExistentRecipe() throws Exception {

        doThrow(new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Recipe not found: 99"))
                .when(recipeService)
                .deleteRecipe(99L);

        mockMvc.perform(delete("/api/recipes/99"))
                .andExpect(status().isNotFound());

        verify(recipeService).deleteRecipe(99L);

    }

    @Test
    void shouldUpdateRecipe() throws Exception {

        UpdateRecipeRequest request = updateValidRequest();

        Recipe recipe = createRecipe();

        recipe.setName("Creamy Scrambled Eggs");
        recipe.setPrepMinutes(5);
        recipe.setCookMinutes(10);
        recipe.setServings(4);
        recipe.setDifficulty(Difficulty.MEDIUM);

        when(recipeService.updateRecipe(
                eq(1L),
                any(UpdateRecipeRequest.class)))
                .thenReturn(recipe);

        mockMvc.perform(put("/api/recipes/1")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Creamy Scrambled Eggs"))
                .andExpect(jsonPath("$.prepMinutes").value(5))
                .andExpect(jsonPath("$.cookMinutes").value(10))
                .andExpect(jsonPath("$.servings").value(4))
                .andExpect(jsonPath("$.difficulty").value("MEDIUM"));

        verify(recipeService).updateRecipe(
                eq(1L),
                any(UpdateRecipeRequest.class));

    }

    @Test
    void shouldUpdateRecipeWithNestedSections() throws Exception {

        UpdateRecipeRequest request = updateValidRequest();

        CreateRecipeIngredientSectionRequest ingredientSection =
                new CreateRecipeIngredientSectionRequest();
        ingredientSection.setName("Sauce");

        CreateRecipeIngredientSectionRequest nestedIngredientSection =
                new CreateRecipeIngredientSectionRequest();
        nestedIngredientSection.setName("Garnish");
        nestedIngredientSection.setIngredients(List.of(createIngredient()));

        ingredientSection.setSections(List.of(nestedIngredientSection));

        request.setIngredientSections(List.of(ingredientSection));

        CreateRecipeInstructionSectionRequest instructionSection =
                new CreateRecipeInstructionSectionRequest();
        instructionSection.setName("Prepare sauce");

        CreateRecipeInstructionSectionRequest nestedInstructionSection =
                new CreateRecipeInstructionSectionRequest();
        nestedInstructionSection.setName("Finish");

        CreateRecipeStepRequest nestedStep = new CreateRecipeStepRequest();
        nestedStep.setInstruction("Serve immediately.");

        nestedInstructionSection.setSteps(List.of(nestedStep));
        instructionSection.setSections(List.of(nestedInstructionSection));

        request.setInstructionSections(List.of(instructionSection));

        Recipe recipe = createRecipe();

        when(recipeService.updateRecipe(eq(1L), any(UpdateRecipeRequest.class)))
                .thenReturn(recipe);

        mockMvc.perform(put("/api/recipes/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        ArgumentCaptor<UpdateRecipeRequest> captor =
                ArgumentCaptor.forClass(UpdateRecipeRequest.class);

        verify(recipeService).updateRecipe(eq(1L), captor.capture());

        UpdateRecipeRequest capturedRequest = captor.getValue();

        assertEquals(1, capturedRequest.getIngredientSections().size());

        CreateRecipeIngredientSectionRequest capturedIngredientSection =
                capturedRequest.getIngredientSections().get(0);

        assertEquals("Sauce", capturedIngredientSection.getName());
        assertEquals(1, capturedIngredientSection.getSections().size());

        assertEquals("Garnish",
                capturedIngredientSection.getSections().get(0).getName());

        assertEquals(1,
                capturedIngredientSection.getSections().get(0).getIngredients().size());

        assertEquals(1, capturedRequest.getInstructionSections().size());

        CreateRecipeInstructionSectionRequest capturedInstructionSection =
                capturedRequest.getInstructionSections().get(0);

        assertEquals("Prepare sauce", capturedInstructionSection.getName());
        assertEquals(1, capturedInstructionSection.getSections().size());

        assertEquals("Finish",
                capturedInstructionSection.getSections().get(0).getName());

        assertEquals("Serve immediately.",
                capturedInstructionSection.getSections().get(0).getSteps().get(0).getInstruction());

    }

    @Test
    void shouldImportRecipeDraftFromTextWithNestedSections() throws Exception {

        String text = """
                Lasagne
                Serves: 6
                Prep: 20 minutes
                Cook: 60 minutes
                
                Ingredients
                Sauce
                2 tbsp olive oil
                Meat
                500 g beef mince
                
                Method
                Make the sauce
                Heat the oil.
                Brown the meat
                Brown the mince.
                """;

        RecipeDraftResponse draft = RecipeDraftResponse.builder()
                .name("Lasagne")
                .prepMinutes(20)
                .cookMinutes(60)
                .activeMinutes(80)
                .passiveMinutes(0)
                .totalMinutes(80)
                .servings(6)
                .difficulty(Difficulty.MEDIUM)
                .ingredientSections(List.of(
                        ImportedIngredientSectionResponse.builder()
                                .name("Sauce")
                                .ingredients(List.of(
                                        ImportedIngredientResponse.builder()
                                                .ingredientName("Olive oil")
                                                .quantity(new BigDecimal("2"))
                                                .unit(Unit.TBSP)
                                                .optional(false)
                                                .build()
                                ))
                                .sections(List.of(
                                        ImportedIngredientSectionResponse.builder()
                                                .name("Meat")
                                                .ingredients(List.of(
                                                        ImportedIngredientResponse.builder()
                                                                .ingredientName("Beef mince")
                                                                .quantity(new BigDecimal("500"))
                                                                .unit(Unit.G)
                                                                .optional(false)
                                                                .build()
                                                ))
                                                .sections(List.of())
                                                .build()
                                ))
                                .build()
                ))
                .instructionSections(List.of(
                        RecipeInstructionSectionResponse.builder()
                                .name("Make the sauce")
                                .steps(List.of(
                                        RecipeStepResponse.builder()
                                                .stepNumber(1)
                                                .instruction("Heat the oil.")
                                                .build()
                                ))
                                .sections(List.of(
                                        RecipeInstructionSectionResponse.builder()
                                                .name("Brown the meat")
                                                .steps(List.of(
                                                        RecipeStepResponse.builder()
                                                                .stepNumber(2)
                                                                .instruction("Brown the mince.")
                                                                .build()
                                                ))
                                                .sections(List.of())
                                                .build()
                                ))
                                .build()
                ))
                .ingredients(List.of())
                .steps(List.of())
                .categories(List.of())
                .build();

        when(recipeImportService.importRecipeDraftFromText(text))
                .thenReturn(draft);

        mockMvc.perform(post("/api/recipes/import/text").param("text", text))
                .andExpect(status().isOk())

                // Ingredient section
                .andExpect(jsonPath("$.ingredientSections[0].name")
                        .value("Sauce"))
                .andExpect(jsonPath("$.ingredientSections[0].ingredients[0].ingredientName")
                        .value("Olive oil"))

                // Nested ingredient section
                .andExpect(jsonPath("$.ingredientSections[0].sections[0].name")
                        .value("Meat"))
                .andExpect(jsonPath("$.ingredientSections[0].sections[0].ingredients[0].ingredientName")
                        .value("Beef mince"))

                // Instruction section
                .andExpect(jsonPath("$.instructionSections[0].name")
                        .value("Make the sauce"))
                .andExpect(jsonPath("$.instructionSections[0].steps[0].instruction")
                        .value("Heat the oil."))

                // Nested instruction section
                .andExpect(jsonPath("$.instructionSections[0].sections[0].name")
                        .value("Brown the meat"))
                .andExpect(jsonPath("$.instructionSections[0].sections[0].steps[0].instruction")
                        .value("Brown the mince."));

        verify(recipeImportService).importRecipeDraftFromText(text);

    }

    @Test
    void shouldReturn404WhenUpdatingRecipeDoesNotExist() throws Exception {

        UpdateRecipeRequest request = updateValidRequest();

        when(recipeService.updateRecipe(
                eq(99L),
                any(UpdateRecipeRequest.class)))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Recipe not found: 99"));

        mockMvc.perform(put("/api/recipes/99")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());

        verify(recipeService).updateRecipe(
                eq(99L),
                any(UpdateRecipeRequest.class));

    }

    @Test
    void shouldReturn400WhenUpdatingRecipeWithBlankName() throws Exception {

        UpdateRecipeRequest request = updateValidRequest();
        request.setName("");

        mockMvc.perform(put("/api/recipes/1")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(recipeService);

    }

    @Test
    void shouldReturn400WhenUpdatingRecipeWithInvalidRequest() throws Exception {

        UpdateRecipeRequest request = new UpdateRecipeRequest();

        request.setName("");
        request.setPrepMinutes(5);
        request.setCookMinutes(10);
        request.setServings(4);
        request.setDifficulty(Difficulty.MEDIUM);

        mockMvc.perform(put("/api/recipes/1")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(recipeService);

    }

    @Test
    void shouldImportRecipeDraftFromUrl() throws Exception {

        RecipeDraftResponse draft = RecipeDraftResponse.builder()
                .name("Scrambled Eggs")
                .prepMinutes(2)
                .cookMinutes(5)
                .activeMinutes(7)
                .passiveMinutes(0)
                .totalMinutes(7)
                .servings(2)
                .difficulty(Difficulty.EASY)
                .sourceUrl("https://example.com/scrambled-eggs")
                .ingredients(List.of(
                        ImportedIngredientResponse.builder()
                                .ingredientName("Eggs")
                                .quantity(new BigDecimal("4"))
                                .unit(Unit.EACH)
                                .preparation(null)
                                .optional(false)
                                .build()
                ))
                .steps(List.of(
                        RecipeStepResponse.builder()
                                .stepNumber(1)
                                .instruction("Whisk eggs.")
                                .build()
                ))
                .categories(List.of())
                .build();

        when(recipeImportService.importRecipeDraftFromUrl(
                "https://example.com/scrambled-eggs"))
                .thenReturn(draft);

        mockMvc.perform(
                post("/api/recipes/import/url")
                        .param("url", "https://example.com/scrambled-eggs")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Scrambled Eggs"))
                .andExpect(jsonPath("$.prepMinutes").value(2))
                .andExpect(jsonPath("$.cookMinutes").value(5))
                .andExpect(jsonPath("$.activeMinutes").value(7))
                .andExpect(jsonPath("$.passiveMinutes").value(0))
                .andExpect(jsonPath("$.totalMinutes").value(7))
                .andExpect(jsonPath("$.servings").value(2))
                .andExpect(jsonPath("$.difficulty").value("EASY"))
                .andExpect(jsonPath("$.sourceUrl")
                        .value("https://example.com/scrambled-eggs"))
                .andExpect(jsonPath("$.ingredients[0].ingredientName").value("Eggs"))
                .andExpect(jsonPath("$.ingredients[0].quantity").value(4))
                .andExpect(jsonPath("$.ingredients[0].unit").value("EACH"))
                .andExpect(jsonPath("$.steps[0].stepNumber").value(1))
                .andExpect(jsonPath("$.steps[0].instruction").value("Whisk eggs."))
                .andExpect(jsonPath("$.categories").isEmpty());

        verify(recipeImportService).importRecipeDraftFromUrl("https://example.com/scrambled-eggs");

    }

    @Test
    void shouldImportRecipeDraftWithNestedSections() throws Exception {

        RecipeDraftResponse draft = RecipeDraftResponse.builder()
                .name("Lasagne")
                .prepMinutes(20)
                .cookMinutes(60)
                .activeMinutes(80)
                .passiveMinutes(30)
                .totalMinutes(110)
                .servings(6)
                .difficulty(Difficulty.MEDIUM)
                .sourceUrl("https://example.com/lasagne")
                .ingredientSections(List.of(
                        ImportedIngredientSectionResponse.builder()
                                .name("Sauce")
                                .ingredients(List.of(
                                        ImportedIngredientResponse.builder()
                                                .ingredientName("Olive oil")
                                                .quantity(new BigDecimal("2"))
                                                .unit(Unit.TBSP)
                                                .optional(false)
                                                .build()
                                ))
                                .sections(List.of(
                                        ImportedIngredientSectionResponse.builder()
                                                .name("Meat")
                                                .ingredients(List.of(
                                                        ImportedIngredientResponse.builder()
                                                                .ingredientName("Beef mince")
                                                                .quantity(new BigDecimal("500"))
                                                                .unit(Unit.G)
                                                                .optional(false)
                                                                .build()
                                                ))
                                                .sections(List.of())
                                                .build()
                                ))
                                .build()
                ))
                .instructionSections(List.of(
                        RecipeInstructionSectionResponse.builder()
                                .name("Make the sauce")
                                .steps(List.of(
                                        RecipeStepResponse.builder()
                                                .stepNumber(1)
                                                .instruction("Heat the oil.")
                                                .build()
                                ))
                                .sections(List.of(
                                        RecipeInstructionSectionResponse.builder()
                                                .name("Brown the meat")
                                                .steps(List.of(
                                                        RecipeStepResponse.builder()
                                                                .stepNumber(2)
                                                                .instruction("Brown the mince.")
                                                                .build()
                                                ))
                                                .sections(List.of())
                                                .build()
                                ))
                                .build()
                ))
                .ingredients(List.of())
                .steps(List.of())
                .categories(List.of())
                .build();

        when(recipeImportService.importRecipeDraftFromUrl(
                "https://example.com/lasagne"))
                .thenReturn(draft);

        mockMvc.perform(
                post("/api/recipes/import/url")
                        .param("url", "https://example.com/lasagne")
        )
                .andExpect(status().isOk())

                // Ingredient section
                .andExpect(jsonPath("$.ingredientSections[0].name")
                        .value("Sauce"))
                .andExpect(jsonPath("$.ingredientSections[0].ingredients[0].ingredientName")
                        .value("Olive oil"))

                // Nested ingredient section
                .andExpect(jsonPath("$.ingredientSections[0].sections[0].name")
                        .value("Meat"))
                .andExpect(jsonPath("$.ingredientSections[0].sections[0].ingredients[0].ingredientName")
                        .value("Beef mince"))

                // Instruction section
                .andExpect(jsonPath("$.instructionSections[0].name")
                        .value("Make the sauce"))
                .andExpect(jsonPath("$.instructionSections[0].steps[0].instruction")
                        .value("Heat the oil."))

                // Nested instruction section
                .andExpect(jsonPath("$.instructionSections[0].sections[0].name")
                        .value("Brown the meat"))
                .andExpect(jsonPath("$.instructionSections[0].sections[0].steps[0].instruction")
                        .value("Brown the mince."));

        verify(recipeImportService).importRecipeDraftFromUrl(
                "https://example.com/lasagne");

    }

    @Test
    void shouldCreateRecipeWithNestedSections() throws Exception {

        CreateRecipeRequest request = createRequest();

        CreateRecipeIngredientSectionRequest ingredientSection =
                new CreateRecipeIngredientSectionRequest();
        ingredientSection.setName("Sauce");

        CreateRecipeIngredientSectionRequest nestedIngredientSection =
                new CreateRecipeIngredientSectionRequest();
        nestedIngredientSection.setName("Garnish");

        nestedIngredientSection.setIngredients(List.of(createIngredient()));

        ingredientSection.setSections(List.of(nestedIngredientSection));

        request.setIngredientSections(List.of(ingredientSection));

        CreateRecipeInstructionSectionRequest instructionSection =
                new CreateRecipeInstructionSectionRequest();
        instructionSection.setName("Prepare sauce");

        CreateRecipeInstructionSectionRequest nestedInstructionSection =
                new CreateRecipeInstructionSectionRequest();
        nestedInstructionSection.setName("Finish");

        CreateRecipeStepRequest nestedStep = new CreateRecipeStepRequest();
        nestedStep.setInstruction("Serve immediately.");

        nestedInstructionSection.setSteps(List.of(nestedStep));
        instructionSection.setSections(List.of(nestedInstructionSection));

        request.setInstructionSections(List.of(instructionSection));

        Recipe recipe = Recipe.builder()
                .id(1L)
                .name("Scrambled Eggs")
                .prepMinutes(2)
                .cookMinutes(5)
                .servings(2)
                .difficulty(Difficulty.EASY)
                .createdAt(LocalDateTime.now())
                .lastModifiedAt(LocalDateTime.now())
                .build();

        when(recipeService.createRecipe(any(CreateRecipeRequest.class)))
                .thenReturn(recipe);

        mockMvc.perform(post("/api/recipes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        ArgumentCaptor<CreateRecipeRequest> captor =
                ArgumentCaptor.forClass(CreateRecipeRequest.class);

        verify(recipeService).createRecipe(captor.capture());

        CreateRecipeRequest capturedRequest = captor.getValue();

        assertEquals(1, capturedRequest.getIngredientSections().size());

        CreateRecipeIngredientSectionRequest capturedIngredientSection =
                capturedRequest.getIngredientSections().get(0);

        assertEquals("Sauce", capturedIngredientSection.getName());
        assertEquals(1, capturedIngredientSection.getSections().size());
        assertEquals("Garnish",
                capturedIngredientSection.getSections().get(0).getName());

        assertEquals(1,
                capturedIngredientSection.getSections().get(0).getIngredients().size());

        assertEquals(1, capturedRequest.getInstructionSections().size());

        CreateRecipeInstructionSectionRequest capturedInstructionSection =
                capturedRequest.getInstructionSections().get(0);

        assertEquals("Prepare sauce", capturedInstructionSection.getName());
        assertEquals(1, capturedInstructionSection.getSections().size());
        assertEquals("Finish",
                capturedInstructionSection.getSections().get(0).getName());

        assertEquals("Serve immediately.",
                capturedInstructionSection.getSections().get(0).getSteps().get(0).getInstruction());

    }

    private CreateRecipeRequest createRequest() {

        CreateRecipeRequest request = new CreateRecipeRequest();

        request.setName("Scrambled Eggs");
        request.setPrepMinutes(2);
        request.setCookMinutes(5);
        request.setServings(2);
        request.setDifficulty(Difficulty.EASY);

        request.setIngredients(List.of(createIngredient()));
        request.setSteps(List.of(createStep()));

        return request;
    }

    private CreateRecipeIngredientRequest createIngredient() {

        CreateRecipeIngredientRequest request = new CreateRecipeIngredientRequest();

        request.setIngredientId(1L);
        request.setQuantity(new BigDecimal("4"));
        request.setUnit(Unit.EACH);
        request.setOptional(false);

        return request;

    }

    private CreateRecipeStepRequest createStep() {

        CreateRecipeStepRequest request = new CreateRecipeStepRequest();

        request.setInstruction("Whisk eggs.");

        return request;

    }

    private void assertInvalidRequest(CreateRecipeRequest request) throws Exception {

        mockMvc.perform(post("/api/recipes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(recipeService, never()).createRecipe(any());

    }

    private UpdateRecipeRequest updateValidRequest() {

        UpdateRecipeRequest request = new UpdateRecipeRequest();

        request.setName("Creamy Scrambled Eggs");
        request.setPrepMinutes(5);
        request.setCookMinutes(10);
        request.setServings(4);
        request.setDifficulty(Difficulty.MEDIUM);

        CreateRecipeStepRequest step = new CreateRecipeStepRequest();
        step.setInstruction("Cook the eggs.");

        request.setSteps(List.of(step));

        CreateRecipeIngredientRequest ingredient = new CreateRecipeIngredientRequest();

        ingredient.setIngredientId(1L);
        ingredient.setQuantity(new BigDecimal("2"));
        ingredient.setUnit(Unit.EACH);

        request.setIngredients(List.of(ingredient));

        request.setCategories(List.of());

        return request;

    }

    private Recipe createRecipe() {

        return Recipe.builder()
                .id(1L)
                .name("Creamy Scrambled Eggs")
                .prepMinutes(5)
                .cookMinutes(10)
                .servings(4)
                .difficulty(Difficulty.MEDIUM)
                .build();

    }

}
