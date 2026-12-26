package io.github.kristenyarbrough.edit_eats.service;

import io.github.kristenyarbrough.edit_eats.domain.*;
import io.github.kristenyarbrough.edit_eats.dto.request.*;
import io.github.kristenyarbrough.edit_eats.dto.response.*;
import io.github.kristenyarbrough.edit_eats.repository.*;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import javax.swing.text.html.Option;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
class RecipeServiceTest {

    @Mock
    private RecipeRepository recipeRepository;

    @Mock
    private IngredientRepository ingredientRepository;

    @Mock
    private RecipeIngredientRepository recipeIngredientRepository;

    @Mock
    private RecipeIngredientSectionRepository recipeIngredientSectionRepository;

    @Mock
    private RecipeStepRepository recipeStepRepository;

    @Mock
    private RecipeInstructionSectionRepository recipeInstructionSectionRepository;

    @Mock
    private RecipeCategoryRepository recipeCategoryRepository;

    @Mock
    private RecipeCategoryAssignmentRepository recipeCategoryAssignmentRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private RecipeService recipeService;

    @Test
    void shouldThrowWhenIngredientDoesNotExist() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        CreateRecipeRequest request = createValidRequest();

        request.setIngredients(List.of(createIngredientRequest()));
        request.setSteps(List.of(createStepRequest()));
        request.setCategories(List.of(createCategoryRequest()));

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =  assertThrows(
                ResponseStatusException.class,
                () -> recipeService.createRecipe(request));

        assertEquals("Ingredient not found: 1", exception.getReason());

        verify(ingredientRepository).findByIdAndUserId(1L, user.getId());
        verify(recipeIngredientRepository, never()).saveAll(any());

    }

    @Test
    void shouldCreateRecipe() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        CreateRecipeRequest request = createValidRequest();

        Ingredient ingredient = createIngredient();

        Ingredient substitutionIngredient = Ingredient.builder()
                .id(2L)
                .name("Smoked sausage")
                .defaultUnit(Unit.G)
                .build();

        CreateRecipeIngredientRequest ingredientRequest = createIngredientRequest();

        CreateRecipeIngredientSubstitutionRequest substitutionRequest =
                new CreateRecipeIngredientSubstitutionRequest();

        substitutionRequest.setIngredientId(2L);
        substitutionRequest.setQuantity(new BigDecimal("200"));
        substitutionRequest.setUnit(Unit.G);

        ingredientRequest.setSubstitutions(List.of(substitutionRequest));
        ingredientRequest.setAlternativeQuantity(new BigDecimal("2"));
        ingredientRequest.setAlternativeUnit(Unit.OZ);

        request.setIngredients(List.of(ingredientRequest));

        request.setSteps(List.of(createStepRequest()));

        RecipeCategory category = createCategory();

        request.setCategories(List.of(createCategoryRequest()));

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(ingredient));

        when(ingredientRepository.findByIdAndUserId(2L, user.getId()))
                .thenReturn(Optional.of(substitutionIngredient));

        when(recipeCategoryRepository.findById(1L))
                .thenReturn(Optional.of(category));

        Recipe recipe = createRecipe(request, true, false, false);

        assertAll("created recipe",
                () -> assertNotNull(recipe),
                () -> assertEquals(1L, recipe.getId()),
                () -> assertEquals("Scrambled Eggs", recipe.getName()),
                () -> assertEquals(2, recipe.getServings()),
                () -> assertEquals(Difficulty.EASY, recipe.getDifficulty())
        );

        ArgumentCaptor<Recipe> recipeCaptor = ArgumentCaptor.forClass(Recipe.class);

        verify(recipeRepository).save(recipeCaptor.capture());

        Recipe savedRecipe = recipeCaptor.getValue();

        assertAll("recipe",
                () -> assertEquals("Scrambled Eggs", savedRecipe.getName()),
                () -> assertEquals(2, savedRecipe.getServings()),
                () -> assertEquals(Difficulty.EASY, savedRecipe.getDifficulty())
        );

        verify(ingredientRepository).findByIdAndUserId(1L, user.getId());
        verify(recipeCategoryRepository).findById(1L);

        List<RecipeIngredient> savedIngredients = captureSavedIngredients();

        assertEquals(1, savedIngredients.size());

        RecipeIngredient savedIngredient = savedIngredients.get(0);

        assertEquals(1, savedIngredient.getSubstitutions().size());

        RecipeIngredientSubstitution savedSubstitution = savedIngredient.getSubstitutions().get(0);

        assertAll("recipe ingredient substitution",
                () -> assertEquals(substitutionIngredient, savedSubstitution.getIngredient()),
                () -> assertEquals(new BigDecimal("200"), savedSubstitution.getQuantity()),
                () -> assertEquals(Unit.G, savedSubstitution.getUnit()),
                () -> assertEquals(savedIngredient, savedSubstitution.getRecipeIngredient())
        );

        assertAll("recipe ingredient",
                () -> assertEquals(new BigDecimal("4"), savedIngredient.getQuantity()),
                () -> assertEquals(Unit.EACH, savedIngredient.getUnit()),
                () -> assertEquals(new BigDecimal("2"), savedIngredient.getAlternativeQuantity()),
                () -> assertEquals(Unit.OZ, savedIngredient.getAlternativeUnit()),
                () -> assertFalse(savedIngredient.getOptional()),
                () -> assertEquals(ingredient, savedIngredient.getIngredient()),
                () -> assertEquals(recipe, savedIngredient.getRecipe())
        );

        List<RecipeStep> savedSteps = captureSavedSteps();

        assertEquals(1, savedSteps.size());

        RecipeStep savedStep = savedSteps.get(0);

        assertAll("recipe step",
                () -> assertEquals(1, savedStep.getStepNumber()),
                () -> assertEquals("Whisk eggs.", savedStep.getInstruction()),
                () -> assertEquals(recipe, savedStep.getRecipe())
        );

        List<RecipeCategoryAssignment> assignments = captureSavedCategories();

        assertEquals(1, assignments.size());

        RecipeCategoryAssignment assignment = assignments.get(0);

        assertAll("category assignment",
                () -> assertEquals(category, assignment.getRecipeCategory()),
                () -> assertEquals(recipe, assignment.getRecipe())
        );

        verifyNoMoreInteractions(
                recipeRepository,
                ingredientRepository,
                recipeIngredientRepository,
                recipeStepRepository,
                recipeCategoryRepository,
                recipeCategoryAssignmentRepository
        );

    }

    @Test
    void shouldCreateRecipeWithNestedSections() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        CreateRecipeRequest request = createValidRequest();

        Ingredient eggs = createIngredient();

        request.setIngredients(List.of(createIngredientRequest()));
        request.setSteps(List.of(createStepRequest()));
        request.setCategories(List.of());

        CreateRecipeIngredientSectionRequest sauceSection =
                new CreateRecipeIngredientSectionRequest();
        sauceSection.setName("Sauce");

        CreateRecipeIngredientSectionRequest garnishSection =
                new CreateRecipeIngredientSectionRequest();
        garnishSection.setName("Garnish");
        garnishSection.setIngredients(List.of(createIngredientRequest()));

        sauceSection.setSections(List.of(garnishSection));

        request.setIngredientSections(List.of(sauceSection));

        CreateRecipeInstructionSectionRequest prepareSection =
                new CreateRecipeInstructionSectionRequest();
        prepareSection.setName("Prepare sauce");

        CreateRecipeInstructionSectionRequest finishSection =
                new CreateRecipeInstructionSectionRequest();
        finishSection.setName("Finish");

        CreateRecipeStepRequest nestedStep = createStepRequest("Serve immediately.");

        finishSection.setSteps(List.of(nestedStep));
        prepareSection.setSections(List.of(finishSection));

        request.setInstructionSections(List.of(prepareSection));

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(eggs));

        Recipe recipe = createRecipe(request, false, true, true);

        assertNotNull(recipe);

        ArgumentCaptor<RecipeIngredientSection> ingredientSectionCaptor =
                ArgumentCaptor.forClass(RecipeIngredientSection.class);

        verify(recipeIngredientSectionRepository, times(2))
                .save(ingredientSectionCaptor.capture());

        List<RecipeIngredientSection> savedIngredientSections =
                ingredientSectionCaptor.getAllValues();

        RecipeIngredientSection savedSauce = savedIngredientSections.get(0);
        RecipeIngredientSection savedGarnish = savedIngredientSections.get(1);

        assertAll("ingredient sections",
                () -> assertEquals("Sauce", savedSauce.getName()),
                () -> assertEquals(recipe, savedSauce.getRecipe()),
                () -> assertNull(savedSauce.getParentSection()),
                () -> assertEquals(0, savedSauce.getSortOrder()),

                () -> assertEquals("Garnish", savedGarnish.getName()),
                () -> assertEquals(recipe, savedGarnish.getRecipe()),
                () -> assertEquals(savedSauce, savedGarnish.getParentSection()),
                () -> assertEquals(0, savedGarnish.getSortOrder())
        );

        ArgumentCaptor<RecipeInstructionSection> instructionSectionCaptor =
                ArgumentCaptor.forClass(RecipeInstructionSection.class);

        verify(recipeInstructionSectionRepository, times(2))
                .save(instructionSectionCaptor.capture());

        List<RecipeInstructionSection> savedInstructionSections =
                instructionSectionCaptor.getAllValues();

        RecipeInstructionSection savedPrepare = savedInstructionSections.get(0);
        RecipeInstructionSection savedFinish = savedInstructionSections.get(1);

        assertAll("instruction sections",
                () -> assertEquals("Prepare sauce", savedPrepare.getName()),
                () -> assertEquals(recipe, savedPrepare.getRecipe()),
                () -> assertNull(savedPrepare.getParentSection()),
                () -> assertEquals(0, savedPrepare.getSortOrder()),

                () -> assertEquals("Finish", savedFinish.getName()),
                () -> assertEquals(recipe, savedFinish.getRecipe()),
                () -> assertEquals(savedPrepare, savedFinish.getParentSection()),
                () -> assertEquals(0, savedFinish.getSortOrder())
        );

        ArgumentCaptor<RecipeIngredient> nestedIngredientCaptor =
                ArgumentCaptor.forClass(RecipeIngredient.class);

        verify(recipeIngredientRepository).save(nestedIngredientCaptor.capture());

        RecipeIngredient nestedIngredient = nestedIngredientCaptor.getValue();

        assertAll("nested ingredient",
                () -> assertEquals(eggs, nestedIngredient.getIngredient()),
                () -> assertEquals(recipe, nestedIngredient.getRecipe()),
                () -> assertEquals(savedGarnish, nestedIngredient.getSection())
        );

        ArgumentCaptor<RecipeStep> nestedStepCaptor =
                ArgumentCaptor.forClass(RecipeStep.class);

        verify(recipeStepRepository).save(nestedStepCaptor.capture());

        RecipeStep nestedRecipeStep = nestedStepCaptor.getValue();

        assertAll("nested step",
                () -> assertEquals(recipe, nestedRecipeStep.getRecipe()),
                () -> assertEquals("Serve immediately.",
                        nestedRecipeStep.getInstruction()),
                () -> assertEquals(2, nestedRecipeStep.getStepNumber()),
                () -> assertEquals(savedFinish, nestedRecipeStep.getSection())
        );

    }

    @Test
    void shouldGetRecipeWithNestedIngredientSections() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = createRecipe();

        Ingredient eggs = Ingredient.builder()
                .id(1L)
                .name("Eggs")
                .build();

        Ingredient salt = Ingredient.builder()
                .id(2L)
                .name("Salt")
                .build();

        Ingredient duckEggs = Ingredient.builder()
                .id(3L)
                .name("Duck eggs")
                .build();

        RecipeIngredientSection sauceSection =
                RecipeIngredientSection.builder()
                        .id(1L)
                        .recipe(recipe)
                        .name("Sauce")
                        .parentSection(null)
                        .sortOrder(0)
                        .build();

        RecipeIngredientSection garnishSection =
                RecipeIngredientSection.builder()
                        .id(2L)
                        .recipe(recipe)
                        .name("Garnish")
                        .parentSection(sauceSection)
                        .sortOrder(0)
                        .build();

        RecipeIngredient topLevelIngredient =
                RecipeIngredient.builder()
                        .recipe(recipe)
                        .ingredient(eggs)
                        .quantity(BigDecimal.ONE)
                        .unit(Unit.EACH)
                        .alternativeQuantity(new BigDecimal("6"))
                        .alternativeUnit(Unit.OZ)
                        .optional(false)
                        .section(null)
                        .substitutions(List.of(
                                RecipeIngredientSubstitution.builder()
                                        .ingredient(duckEggs)
                                        .quantity(BigDecimal.ONE)
                                        .unit(Unit.EACH)
                                        .build()
                        ))
                        .build();

        RecipeIngredient nestedIngredient =
                RecipeIngredient.builder()
                        .recipe(recipe)
                        .ingredient(salt)
                        .quantity(BigDecimal.ONE)
                        .unit(Unit.TSP)
                        .alternativeQuantity(new BigDecimal("0.5"))
                        .alternativeUnit(Unit.CUP)
                        .optional(false)
                        .section(garnishSection)
                        .build();

        RecipeStep topLevelStep = RecipeStep.builder()
                .recipe(recipe)
                .stepNumber(1)
                .instruction("Prepare the ingredients.")
                .section(null)
                .build();

        when(recipeRepository.findByIdAndUserId(recipe.getId(), user.getId()))
                .thenReturn(Optional.of(recipe));

        when(recipeIngredientRepository.findByRecipeId(recipe.getId()))
                .thenReturn(List.of(topLevelIngredient, nestedIngredient));

        when(recipeIngredientSectionRepository.findByRecipeIdOrderBySortOrder(recipe.getId()))
                .thenReturn(List.of(sauceSection, garnishSection));

        when(recipeStepRepository.findByRecipeIdOrderByStepNumber(recipe.getId()))
                .thenReturn(List.of(topLevelStep));

        when(recipeInstructionSectionRepository.findByRecipeIdOrderBySortOrder(recipe.getId()))
                .thenReturn(List.of());

        when(recipeCategoryAssignmentRepository.findByRecipeId(recipe.getId()))
                .thenReturn(List.of());

        assertNull(topLevelIngredient.getSection());
        assertEquals(garnishSection, nestedIngredient.getSection());

        assertEquals(eggs, topLevelIngredient.getIngredient());
        assertEquals(salt, nestedIngredient.getIngredient());

        RecipeResponse response = recipeService.getRecipe(recipe.getId());

        assertNotNull(response);

        assertEquals(1, response.getIngredients().size());
        assertEquals("Eggs", response.getIngredients().get(0).getIngredientName());
        assertEquals(new BigDecimal("6"),
                response.getIngredients().get(0).getAlternativeQuantity());
        assertEquals(Unit.OZ,
                response.getIngredients().get(0).getAlternativeUnit());

        assertEquals(1, response.getIngredients().get(0).getSubstitutions().size());
        assertEquals("Duck eggs",
                response.getIngredients().get(0).getSubstitutions().get(0).getIngredientName());

        assertEquals(1, response.getSteps().size());
        assertEquals("Prepare the ingredients.", response.getSteps().get(0).getInstruction());

        assertEquals(1, response.getIngredientSections().size());

        RecipeIngredientSectionResponse sauceResponse = response.getIngredientSections().get(0);

        assertEquals("Sauce", sauceResponse.getName());

        assertTrue(sauceResponse.getIngredients().isEmpty());

        assertEquals(1, sauceResponse.getSections().size());

        RecipeIngredientSectionResponse garnishResponse = sauceResponse.getSections().get(0);

        assertEquals("Garnish", garnishResponse.getName());

        assertEquals(1, garnishResponse.getIngredients().size());

        assertEquals("Salt", garnishResponse.getIngredients().get(0).getIngredientName());
        assertEquals(new BigDecimal("0.5"),
                garnishResponse.getIngredients().get(0).getAlternativeQuantity());
        assertEquals(Unit.CUP,
                garnishResponse.getIngredients().get(0).getAlternativeUnit());

        assertEquals(0, response.getInstructionSections().size());

    }

    @Test
    void shouldGetRecipeWithNestedInstructionSections() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = Recipe.builder()
                .id(1L)
                .name("Scrambled Eggs")
                .build();

        RecipeInstructionSection methodSection = RecipeInstructionSection.builder()
                .id(1L)
                .recipe(recipe)
                .name("Method")
                .sortOrder(0)
                .build();

        RecipeInstructionSection sauceSection = RecipeInstructionSection.builder()
                .id(2L)
                .recipe(recipe)
                .name("Sauce")
                .parentSection(methodSection)
                .sortOrder(0)
                .build();

        RecipeStep topLevelStep = RecipeStep.builder()
                .id(1L)
                .recipe(recipe)
                .stepNumber(1)
                .instruction("Prepare the ingredients.")
                .section(null)
                .build();

        RecipeStep nestedStep = RecipeStep.builder()
                .id(2L)
                .recipe(recipe)
                .stepNumber(2)
                .instruction("Add the sauce.")
                .section(sauceSection)
                .build();

        when(recipeRepository.findByIdAndUserId(1L, user.getId())).thenReturn(Optional.of(recipe));
        when(recipeIngredientRepository.findByRecipeId(1L))
                .thenReturn(List.of());
        when(recipeIngredientSectionRepository.findByRecipeIdOrderBySortOrder(1L))
                .thenReturn(List.of());
        when(recipeStepRepository.findByRecipeIdOrderByStepNumber(1L))
                .thenReturn(List.of(topLevelStep, nestedStep));
        when(recipeInstructionSectionRepository.findByRecipeIdOrderBySortOrder(1L))
                .thenReturn(List.of(methodSection, sauceSection));
        when(recipeCategoryAssignmentRepository.findByRecipeId(1L))
                .thenReturn(List.of());

        RecipeResponse response = recipeService.getRecipe(1L);

        assertEquals(1, response.getSteps().size());
        assertEquals("Prepare the ingredients.", response.getSteps().get(0).getInstruction());

        assertEquals(1, response.getInstructionSections().size());

        RecipeInstructionSectionResponse methodResponse =
                response.getInstructionSections().get(0);

        assertEquals("Method", methodResponse.getName());
        assertEquals(0, methodResponse.getSteps().size());

        assertEquals(1, methodResponse.getSections().size());

        RecipeInstructionSectionResponse sauceResponse =
                methodResponse.getSections().get(0);

        assertEquals("Sauce", sauceResponse.getName());
        assertEquals(1, sauceResponse.getSteps().size());
        assertEquals("Add the sauce.",
                sauceResponse.getSteps().get(0).getInstruction());

    }

    @Test
    void shouldGetRecipeWithCompleteNestedStructure() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = Recipe.builder()
                .id(1L)
                .name("Scrambled Eggs")
                .build();

        // Ingredients
        Ingredient eggs = Ingredient.builder()
                .id(1L)
                .name("Eggs")
                .build();

        Ingredient salt = Ingredient.builder()
                .id(2L)
                .name("Salt")
                .build();

        RecipeIngredient topLevelIngredient = RecipeIngredient.builder()
                .id(1L)
                .recipe(recipe)
                .ingredient(eggs)
                .quantity(new BigDecimal("2"))
                .unit(Unit.EACH)
                .section(null)
                .build();

        RecipeIngredient nestedIngredient = RecipeIngredient.builder()
                .id(2L)
                .recipe(recipe)
                .ingredient(salt)
                .quantity(new BigDecimal("1"))
                .unit(Unit.TSP)
                .section(null)
                .build();

        // Ingredient sections
        RecipeIngredientSection sauceSection = RecipeIngredientSection.builder()
                .id(1L)
                .recipe(recipe)
                .name("Sauce")
                .sortOrder(0)
                .build();

        RecipeIngredientSection garnishSection = RecipeIngredientSection.builder()
                .id(2L)
                .recipe(recipe)
                .name("Garnish")
                .sortOrder(0)
                .parentSection(sauceSection)
                .build();

        nestedIngredient.setSection(garnishSection);

        // Instruction sections
        RecipeInstructionSection methodSection = RecipeInstructionSection.builder()
                .id(1L)
                .recipe(recipe)
                .name("Method")
                .sortOrder(0)
                .build();

        RecipeInstructionSection sauceInstructionSection = RecipeInstructionSection.builder()
                .id(2L)
                .recipe(recipe)
                .name("Sauce")
                .sortOrder(0)
                .parentSection(methodSection)
                .build();

        // Steps
        RecipeStep topLevelStep = RecipeStep.builder()
                .id(1L)
                .recipe(recipe)
                .stepNumber(1)
                .instruction("Prepare the ingredients.")
                .section(null)
                .build();

        RecipeStep nestedStep = RecipeStep.builder()
                .id(2L)
                .recipe(recipe)
                .stepNumber(2)
                .instruction("Add the sauce.")
                .section(sauceInstructionSection)
                .build();

        when(recipeRepository.findByIdAndUserId(1L, user.getId())).thenReturn(Optional.of(recipe));
        when(recipeIngredientRepository.findByRecipeId(1L))
                .thenReturn(List.of(topLevelIngredient, nestedIngredient));
        when(recipeIngredientSectionRepository.findByRecipeIdOrderBySortOrder(1L))
                .thenReturn(List.of(sauceSection, garnishSection));
        when(recipeStepRepository.findByRecipeIdOrderByStepNumber(1L))
                .thenReturn(List.of(topLevelStep, nestedStep));
        when(recipeInstructionSectionRepository.findByRecipeIdOrderBySortOrder(1L))
                .thenReturn(List.of(methodSection, sauceInstructionSection));
        when(recipeCategoryAssignmentRepository.findByRecipeId(1L))
                .thenReturn(List.of());

        RecipeResponse response = recipeService.getRecipe(1L);

        // Top level ingredients
        assertEquals(1, response.getIngredients().size());
        assertEquals("Eggs", response.getIngredients().get(0).getIngredientName());

        // Nested ingredient sections
        assertEquals(1, response.getIngredientSections().size());

        RecipeIngredientSectionResponse sauceResponse = response.getIngredientSections().get(0);

        assertEquals("Sauce", sauceResponse.getName());
        assertEquals(0, sauceResponse.getIngredients().size());
        assertEquals(1, sauceResponse.getSections().size());

        RecipeIngredientSectionResponse garnishResponse = sauceResponse.getSections().get(0);

        assertEquals("Garnish", garnishResponse.getName());
        assertEquals(1, garnishResponse.getIngredients().size());
        assertEquals("Salt", garnishResponse.getIngredients().get(0).getIngredientName());

        // Top level steps
        assertEquals(1, response.getSteps().size());
        assertEquals("Prepare the ingredients.",
                response.getSteps().get(0).getInstruction());

        // Nested instruction sections
        assertEquals(1, response.getInstructionSections().size());

        RecipeInstructionSectionResponse methodResponse =
                response.getInstructionSections().get(0);

        assertEquals("Method", methodResponse.getName());
        assertEquals(0, methodResponse.getSteps().size());
        assertEquals(1, methodResponse.getSections().size());

        RecipeInstructionSectionResponse sauceInstructionResponse =
                methodResponse.getSections().get(0);

        assertEquals("Sauce", sauceResponse.getName());
        assertEquals(1, sauceInstructionResponse.getSteps().size());
        assertEquals("Add the sauce.",
                sauceInstructionResponse.getSteps().get(0).getInstruction());

    }

    @Test
    void shouldGetRecipeWithMixedTopLevelAndNestedInstructionSteps() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = Recipe.builder()
                .id(1L)
                .name("Scrambled Eggs")
                .build();

        RecipeInstructionSection methodSection = RecipeInstructionSection.builder()
                .id(1L)
                .recipe(recipe)
                .name("Method")
                .sortOrder(0)
                .build();

        RecipeInstructionSection sauceSection = RecipeInstructionSection.builder()
                .id(2L)
                .recipe(recipe)
                .name("Sauce")
                .sortOrder(1)
                .build();

        RecipeStep topLevelStep1 = RecipeStep.builder()
                .id(1L)
                .recipe(recipe)
                .stepNumber(1)
                .instruction("Crack the eggs into a bowl.")
                .section(null)
                .build();

        RecipeStep nestedStep = RecipeStep.builder()
                .id(2L)
                .recipe(recipe)
                .stepNumber(2)
                .instruction("Add the sauce.")
                .section(sauceSection)
                .build();

        RecipeStep topLevelStep2 = RecipeStep.builder()
                .id(3L)
                .recipe(recipe)
                .stepNumber(3)
                .instruction("Cook the eggs.")
                .section(null)
                .build();

        when(recipeRepository.findByIdAndUserId(1L, user.getId())).thenReturn(Optional.of(recipe));
        when(recipeIngredientRepository.findByRecipeId(1L))
                .thenReturn(List.of());
        when(recipeIngredientSectionRepository.findByRecipeIdOrderBySortOrder(1L))
                .thenReturn(List.of());
        when(recipeStepRepository.findByRecipeIdOrderByStepNumber(1L))
                .thenReturn(List.of(topLevelStep1, nestedStep, topLevelStep2));
        when(recipeInstructionSectionRepository.findByRecipeIdOrderBySortOrder(1L))
                .thenReturn(List.of(methodSection, sauceSection));
        when(recipeCategoryAssignmentRepository.findByRecipeId(1L))
                .thenReturn(List.of());

        RecipeResponse response = recipeService.getRecipe(1L);

        // Only top-level steps should appear directly on the recipe
        assertEquals(2, response.getSteps().size());

        assertEquals("Crack the eggs into a bowl.",
                response.getSteps().get(0).getInstruction());

        assertEquals("Cook the eggs.",
                response.getSteps().get(1).getInstruction());

        // Root instruction sections should be returned
        assertEquals(2, response.getInstructionSections().size());

        RecipeInstructionSectionResponse methodResponse =
                response.getInstructionSections().get(0);

        assertEquals("Method", methodResponse.getName());
        assertTrue(methodResponse.getSteps().isEmpty());

        RecipeInstructionSectionResponse sauceResponse =
                response.getInstructionSections().get(1);

        assertEquals("Sauce", sauceResponse.getName());

        // The nested step should only appear inside its section
        assertEquals(1, sauceResponse.getSteps().size());
        assertEquals("Add the sauce.",
                sauceResponse.getSteps().get(0).getInstruction());

    }

    @Test
    void shouldGetRecipeWithBothIngredientAndInstructionSectionHierarchies() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = Recipe.builder()
                .id(1L)
                .name("Scrambled Eggs")
                .build();

        // Ingredients
        Ingredient eggs = Ingredient.builder()
                .id(1L)
                .name("Eggs")
                .build();

        Ingredient salt = Ingredient.builder()
                .id(2L)
                .name("Salt")
                .build();

        // Ingredient sections
        RecipeIngredientSection ingredientsSection = RecipeIngredientSection.builder()
                .id(1L)
                .recipe(recipe)
                .name("Ingredients")
                .sortOrder(0)
                .build();

        RecipeIngredientSection garnishSection = RecipeIngredientSection.builder()
                .id(2L)
                .recipe(recipe)
                .name("Garnish")
                .sortOrder(0)
                .parentSection(ingredientsSection)
                .build();

        RecipeIngredient eggsIngredient = RecipeIngredient.builder()
                .id(1L)
                .recipe(recipe)
                .ingredient(eggs)
                .quantity(new BigDecimal("2"))
                .unit(Unit.EACH)
                .section(ingredientsSection)
                .build();

        RecipeIngredient saltIngredient = RecipeIngredient.builder()
                .id(2L)
                .recipe(recipe)
                .ingredient(salt)
                .quantity(new BigDecimal("1"))
                .unit(Unit.TSP)
                .section(garnishSection)
                .build();

        // Instruction sections
        RecipeInstructionSection methodSection = RecipeInstructionSection.builder()
                .id(1L)
                .recipe(recipe)
                .name("Method")
                .sortOrder(0)
                .build();

        RecipeInstructionSection sauceSection = RecipeInstructionSection.builder()
                .id(2L)
                .recipe(recipe)
                .name("Sauce")
                .sortOrder(0)
                .parentSection(methodSection)
                .build();

        // Steps
        RecipeStep prepareStep = RecipeStep.builder()
                .id(1L)
                .recipe(recipe)
                .stepNumber(1)
                .instruction("Prepare the ingredients.")
                .section(methodSection)
                .build();

        RecipeStep sauceStep = RecipeStep.builder()
                .id(2L)
                .recipe(recipe)
                .stepNumber(2)
                .instruction("Add the sauce.")
                .section(sauceSection)
                .build();

        when(recipeRepository.findByIdAndUserId(1L, user.getId())).thenReturn(Optional.of(recipe));
        when(recipeIngredientRepository.findByRecipeId(1L))
                .thenReturn(List.of(eggsIngredient, saltIngredient));
        when(recipeIngredientSectionRepository.findByRecipeIdOrderBySortOrder(1L))
                .thenReturn(List.of(ingredientsSection, garnishSection));
        when(recipeStepRepository.findByRecipeIdOrderByStepNumber(1L))
                .thenReturn(List.of(prepareStep, sauceStep));
        when(recipeInstructionSectionRepository.findByRecipeIdOrderBySortOrder(1L))
                .thenReturn(List.of(methodSection, sauceSection));
        when(recipeCategoryAssignmentRepository.findByRecipeId(1L))
                .thenReturn(List.of());

        RecipeResponse response = recipeService.getRecipe(1L);

        // Ingredient hierarchy
        assertEquals(1, response.getIngredientSections().size());

        RecipeIngredientSectionResponse ingredientsResponse =
                response.getIngredientSections().get(0);

        assertEquals("Ingredients", ingredientsResponse.getName());
        assertEquals(1, ingredientsResponse.getIngredients().size());
        assertEquals("Eggs",
                ingredientsResponse.getIngredients().get(0).getIngredientName());

        assertEquals(1, ingredientsResponse.getSections().size());

        RecipeIngredientSectionResponse garnishResponse = ingredientsResponse.getSections().get(0);

        assertEquals("Garnish", garnishResponse.getName());
        assertEquals(1, garnishResponse.getIngredients().size());
        assertEquals("Salt", garnishResponse.getIngredients().get(0).getIngredientName());

        // Instruction hierarchy
        assertEquals(1, response.getInstructionSections().size());

        RecipeInstructionSectionResponse methodResponse = response.getInstructionSections().get(0);

        assertEquals("Method", methodResponse.getName());
        assertEquals(1, methodResponse.getSteps().size());
        assertEquals("Prepare the ingredients.",
                methodResponse.getSteps().get(0).getInstruction());

        assertEquals(1, methodResponse.getSections().size());

        RecipeInstructionSectionResponse sauceResponse =
                methodResponse.getSections().get(0);

        assertEquals("Sauce", sauceResponse.getName());
        assertEquals(1, sauceResponse.getSteps().size());
        assertEquals("Add the sauce.",
                sauceResponse.getSteps().get(0).getInstruction());

    }


    @Test
    void shouldOrderIngredientSectionsBySortOrder() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = Recipe.builder()
                .id(1L)
                .name("Scrambled Eggs")
                .build();

        RecipeIngredientSection firstSection = RecipeIngredientSection.builder()
                .id(1L)
                .recipe(recipe)
                .name("Egg Mixture")
                .sortOrder(0)
                .parentSection(null)
                .build();

        RecipeIngredientSection secondSection = RecipeIngredientSection.builder()
                .id(2L)
                .recipe(recipe)
                .name("Garnish")
                .sortOrder(1)
                .parentSection(null)
                .build();

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(recipe));

        when(recipeIngredientRepository.findByRecipeId(1L))
                .thenReturn(List.of());

        // Deliberately return the sections out of sort order
        when(recipeIngredientSectionRepository.findByRecipeIdOrderBySortOrder(1L))
                .thenReturn(List.of(secondSection, firstSection));

        when(recipeStepRepository.findByRecipeIdOrderByStepNumber(1L))
                .thenReturn(List.of());

        when(recipeInstructionSectionRepository.findByRecipeIdOrderBySortOrder(1L))
                .thenReturn(List.of());

        when(recipeCategoryAssignmentRepository.findByRecipeId(1L))
                .thenReturn(List.of());

        RecipeResponse response = recipeService.getRecipe(1L);

        assertEquals(2, response.getIngredientSections().size());

        assertEquals("Egg Mixture", response.getIngredientSections().get(0).getName());

        assertEquals("Garnish", response.getIngredientSections().get(1).getName());

    }

    @Test
    void shouldOrderInstructionSectionsBySortOrder() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = Recipe.builder()
                .id(1L)
                .name("Scrambled Eggs")
                .build();

        RecipeInstructionSection firstSection = RecipeInstructionSection.builder()
                .id(1L)
                .recipe(recipe)
                .name("Prepare")
                .sortOrder(0)
                .parentSection(null)
                .build();

        RecipeInstructionSection secondSection = RecipeInstructionSection.builder()
                .id(2L)
                .recipe(recipe)
                .name("Cook")
                .sortOrder(1)
                .parentSection(null)
                .build();

        RecipeStep firstStep = RecipeStep.builder()
                .id(1L)
                .recipe(recipe)
                .stepNumber(1)
                .instruction("Prepare the ingredients.")
                .section(firstSection)
                .build();

        RecipeStep secondStep = RecipeStep.builder()
                .id(2L)
                .recipe(recipe)
                .stepNumber(2)
                .instruction("Cook the eggs.")
                .section(secondSection)
                .build();

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(recipe));

        when(recipeIngredientRepository.findByRecipeId(1L))
                .thenReturn(List.of());

        when(recipeIngredientSectionRepository.findByRecipeIdOrderBySortOrder(1L))
                .thenReturn(List.of());

        when(recipeStepRepository.findByRecipeIdOrderByStepNumber(1L))
                .thenReturn(List.of(firstStep, secondStep));

        // Deliberately return the sections out of sort order
        when(recipeInstructionSectionRepository.findByRecipeIdOrderBySortOrder(1L))
                .thenReturn(List.of(secondSection, firstSection));

        when(recipeCategoryAssignmentRepository.findByRecipeId(1L))
                .thenReturn(List.of());

        RecipeResponse response = recipeService.getRecipe(1L);

        assertEquals(2, response.getInstructionSections().size());

        assertEquals("Prepare", response.getInstructionSections().get(0).getName());

        assertEquals("Cook", response.getInstructionSections().get(1).getName());

    }

    @Test
    void shouldGetRecipeWithDeeplyNestedInstructionSections() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = Recipe.builder()
                .id(1L)
                .name("Scrambled Eggs")
                .build();

        RecipeInstructionSection methodSection = RecipeInstructionSection.builder()
                .id(1L)
                .recipe(recipe)
                .name("Method")
                .sortOrder(0)
                .build();

        RecipeInstructionSection sauceSection = RecipeInstructionSection.builder()
                .id(2L)
                .recipe(recipe)
                .name("Sauce")
                .sortOrder(0)
                .parentSection(methodSection)
                .build();

        RecipeInstructionSection finishingSection = RecipeInstructionSection.builder()
                .id(3L)
                .recipe(recipe)
                .name("Finishing")
                .sortOrder(0)
                .parentSection(sauceSection)
                .build();

        RecipeStep deeplyNestedStep = RecipeStep.builder()
                .id(1L)
                .recipe(recipe)
                .stepNumber(1)
                .instruction("Finish the eggs with the sauce.")
                .section(finishingSection)
                .build();

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(recipe));

        when(recipeIngredientRepository.findByRecipeId(1L))
                .thenReturn(List.of());

        when(recipeIngredientSectionRepository.findByRecipeIdOrderBySortOrder(1L))
                .thenReturn(List.of());

        when(recipeStepRepository.findByRecipeIdOrderByStepNumber(1L))
                .thenReturn(List.of(deeplyNestedStep));

        when(recipeInstructionSectionRepository.findByRecipeIdOrderBySortOrder(1L))
                .thenReturn(List.of(methodSection, sauceSection, finishingSection));

        when(recipeCategoryAssignmentRepository.findByRecipeId(1L))
                .thenReturn(List.of());

        RecipeResponse response = recipeService.getRecipe(1L);

        assertEquals(0, response.getSteps().size());

        assertEquals(1, response.getInstructionSections().size());

        RecipeInstructionSectionResponse methodRepsonse =
                response.getInstructionSections().get(0);

        assertEquals("Method", methodRepsonse.getName());
        assertEquals(0, methodRepsonse.getSteps().size());

        assertEquals(1, methodRepsonse.getSections().size());

        RecipeInstructionSectionResponse sauceResponse =
                methodRepsonse.getSections().get(0);

        assertEquals("Sauce", sauceResponse.getName());
        assertEquals(0, sauceResponse.getSteps().size());

        assertEquals(1, sauceResponse.getSections().size());

        RecipeInstructionSectionResponse finishingResponse =
                sauceResponse.getSections().get(0);

        assertEquals("Finishing", finishingResponse.getName());
        assertEquals(1, finishingResponse.getSteps().size());
        assertEquals("Finish the eggs with the sauce.",
                finishingResponse.getSteps().get(0).getInstruction());

    }

    @Test
    void shouldThrowWhenRecipeCategoryDoesNotExist() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        CreateRecipeRequest request = createValidRequest();

        request.setIngredients(List.of(createIngredientRequest()));
        request.setSteps(List.of(createStepRequest()));
        request.setCategories(List.of(createCategoryRequest()));

        Ingredient ingredient = createIngredient();

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(ingredient));

        when(recipeCategoryRepository.findById(1L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> recipeService.createRecipe(request)
        );

        assertEquals("Recipe category not found: 1", exception.getReason());

        verify(ingredientRepository).findByIdAndUserId(1L, user.getId());
        verify(recipeCategoryRepository).findById(1L);

        verify(recipeRepository, never()).save(any());
        verify(recipeIngredientRepository, never()).saveAll(any());
        verify(recipeStepRepository, never()).saveAll(any());
        verify(recipeCategoryAssignmentRepository, never()).saveAll(any());

    }

    @Test
    void shouldCreateRecipeWithMultipleIngredients() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        CreateRecipeRequest request = createValidRequest();

        Ingredient eggs = createIngredient();

        Ingredient milk = Ingredient.builder()
                .id(2L)
                .name("Milk")
                .defaultUnit(Unit.ML)
                .build();

        request.setIngredients(List.of(
                createIngredientRequest(1L, "4", Unit.EACH),
                createIngredientRequest(2L, "50", Unit.ML)));

        request.setSteps(List.of(createStepRequest()));

        RecipeCategory category = createCategory();

        request.setCategories(List.of(createCategoryRequest()));

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(eggs));

        when(ingredientRepository.findByIdAndUserId(2L, user.getId()))
                .thenReturn(Optional.of(milk));

        when(recipeCategoryRepository.findById(1L))
                .thenReturn(Optional.of(category));

        Recipe recipe = createRecipe(request, true, false, false);

        assertAll("created recipe",
                () -> assertNotNull(recipe),
                () -> assertEquals(1L, recipe.getId()),
                () -> assertEquals("Scrambled Eggs", recipe.getName()),
                () -> assertEquals(2, recipe.getServings()),
                () -> assertEquals(Difficulty.EASY, recipe.getDifficulty())
        );

        ArgumentCaptor<Recipe> recipeCaptor = ArgumentCaptor.forClass(Recipe.class);

        verify(recipeRepository).save(recipeCaptor.capture());

        Recipe savedRecipe = recipeCaptor.getValue();

        assertAll("recipe",
                () -> assertEquals("Scrambled Eggs", savedRecipe.getName()),
                () -> assertEquals(2, savedRecipe.getServings()),
                () -> assertEquals(Difficulty.EASY, savedRecipe.getDifficulty())
        );

        verify(ingredientRepository).findByIdAndUserId(1L, user.getId());
        verify(recipeCategoryRepository).findById(1L);

        List<RecipeIngredient> savedIngredients = captureSavedIngredients();

        assertEquals(2, savedIngredients.size());

        RecipeIngredient first = savedIngredients.get(0);
        RecipeIngredient second = savedIngredients.get(1);

        assertAll("first ingredient",
                () -> assertEquals(eggs, first.getIngredient()),
                () -> assertEquals(new BigDecimal("4"), first.getQuantity()),
                () -> assertEquals(Unit.EACH, first.getUnit())
        );

        assertAll("second ingredient",
                () -> assertEquals(milk, second.getIngredient()),
                () -> assertEquals(new BigDecimal("50"), second.getQuantity()),
                () -> assertEquals(Unit.ML, second.getUnit())
        );

        verify(ingredientRepository).findByIdAndUserId(1L, user.getId());
        verify(ingredientRepository).findByIdAndUserId(2L, user.getId());

        List<RecipeStep> savedSteps = captureSavedSteps();

        assertEquals(1, savedSteps.size());

        RecipeStep savedStep = savedSteps.get(0);

        assertAll("recipe step",
                () -> assertEquals(1, savedStep.getStepNumber()),
                () -> assertEquals("Whisk eggs.", savedStep.getInstruction()),
                () -> assertEquals(recipe, savedStep.getRecipe())
        );

        List<RecipeCategoryAssignment> assignments = captureSavedCategories();

        assertEquals(1, assignments.size());

        RecipeCategoryAssignment assignment = assignments.get(0);

        assertAll("category assignment",
                () -> assertEquals(category, assignment.getRecipeCategory()),
                () -> assertEquals(recipe, assignment.getRecipe())
        );

        verifyNoMoreInteractions(
                recipeRepository,
                ingredientRepository,
                recipeIngredientRepository,
                recipeStepRepository,
                recipeCategoryRepository,
                recipeCategoryAssignmentRepository
        );

    }

    @Test
    void shouldCreateRecipeWithMultipleSteps() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        CreateRecipeRequest request = createValidRequest();

        Ingredient ingredient = createIngredient();

        request.setIngredients(List.of(createIngredientRequest()));

        request.setSteps(List.of(
                createStepRequest("Whisk eggs."),
                createStepRequest("Heat pan."),
                createStepRequest("Cook gently.")
        ));

        RecipeCategory category = createCategory();

        request.setCategories(List.of(createCategoryRequest()));

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(ingredient));

        when(recipeCategoryRepository.findById(1L))
                .thenReturn(Optional.of(category));

        Recipe recipe = createRecipe(request, true, false, false);

        assertAll("created recipe",
                () -> assertNotNull(recipe),
                () -> assertEquals(1L, recipe.getId()),
                () -> assertEquals("Scrambled Eggs", recipe.getName()),
                () -> assertEquals(2, recipe.getServings()),
                () -> assertEquals(Difficulty.EASY, recipe.getDifficulty())
        );

        ArgumentCaptor<Recipe> recipeCaptor = ArgumentCaptor.forClass(Recipe.class);

        verify(recipeRepository).save(recipeCaptor.capture());

        Recipe savedRecipe = recipeCaptor.getValue();

        assertAll("recipe",
                () -> assertEquals("Scrambled Eggs", savedRecipe.getName()),
                () -> assertEquals(2, savedRecipe.getServings()),
                () -> assertEquals(Difficulty.EASY, savedRecipe.getDifficulty())
        );

        verify(ingredientRepository).findByIdAndUserId(1L, user.getId());
        verify(recipeCategoryRepository).findById(1L);

        List<RecipeIngredient> savedIngredients = captureSavedIngredients();

        assertEquals(1, savedIngredients.size());

        RecipeIngredient savedIngredient = savedIngredients.get(0);

        assertAll("recipe ingredient",
                () -> assertEquals(new BigDecimal("4"), savedIngredient.getQuantity()),
                () -> assertEquals(Unit.EACH, savedIngredient.getUnit()),
                () -> assertFalse(savedIngredient.getOptional()),
                () -> assertEquals(ingredient, savedIngredient.getIngredient()),
                () -> assertEquals(recipe, savedIngredient.getRecipe())
        );

        List<RecipeStep> savedSteps = captureSavedSteps();

        assertEquals(3, savedSteps.size());

        RecipeStep savedStep1 = savedSteps.get(0);
        RecipeStep savedStep2 = savedSteps.get(1);
        RecipeStep savedStep3 = savedSteps.get(2);

        assertAll("recipe step 1",
                () -> assertEquals(1, savedStep1.getStepNumber()),
                () -> assertEquals("Whisk eggs.", savedStep1.getInstruction()),
                () -> assertEquals(recipe, savedStep1.getRecipe())
        );

        assertAll("recipe step 2",
                () -> assertEquals(2, savedStep2.getStepNumber()),
                () -> assertEquals("Heat pan.", savedStep2.getInstruction()),
                () -> assertEquals(recipe, savedStep2.getRecipe())
        );

        assertAll("recipe step 3",
                () -> assertEquals(3, savedStep3.getStepNumber()),
                () -> assertEquals("Cook gently.", savedStep3.getInstruction()),
                () -> assertEquals(recipe, savedStep3.getRecipe())
        );

        List<RecipeCategoryAssignment> assignments = captureSavedCategories();

        assertEquals(1, assignments.size());

        RecipeCategoryAssignment assignment = assignments.get(0);

        assertAll("category assignment",
                () -> assertEquals(category, assignment.getRecipeCategory()),
                () -> assertEquals(recipe, assignment.getRecipe())
        );

        verifyNoMoreInteractions(
                recipeRepository,
                ingredientRepository,
                recipeIngredientRepository,
                recipeStepRepository,
                recipeCategoryRepository,
                recipeCategoryAssignmentRepository
        );

    }

    @Test
    void shouldCreateRecipeWithMultipleCategories() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        CreateRecipeRequest request = createValidRequest();

        Ingredient ingredient = createIngredient();

        request.setIngredients(List.of(createIngredientRequest()));

        request.setSteps(List.of(createStepRequest()));

        RecipeCategory breakfast = createCategory();

        RecipeCategory vege = RecipeCategory.builder()
                .id(2L)
                .name("Vegetarian")
                .build();

        RecipeCategory quickMeals = RecipeCategory.builder()
                .id(3L)
                .name("Quick Meals")
                .build();

        request.setCategories(List.of(
                createCategoryRequest(1L),
                createCategoryRequest(2L),
                createCategoryRequest(3L)
        ));

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(ingredient));

        when(recipeCategoryRepository.findById(1L))
                .thenReturn(Optional.of(breakfast));

        when(recipeCategoryRepository.findById(2L))
                .thenReturn(Optional.of(vege));

        when(recipeCategoryRepository.findById(3L))
                .thenReturn(Optional.of(quickMeals));

        Recipe recipe = createRecipe(request, true, false, false);

        assertAll("created recipe",
                () -> assertNotNull(recipe),
                () -> assertEquals(1L, recipe.getId()),
                () -> assertEquals("Scrambled Eggs", recipe.getName()),
                () -> assertEquals(2, recipe.getServings()),
                () -> assertEquals(Difficulty.EASY, recipe.getDifficulty())
        );

        ArgumentCaptor<Recipe> recipeCaptor = ArgumentCaptor.forClass(Recipe.class);

        verify(recipeRepository).save(recipeCaptor.capture());

        Recipe savedRecipe = recipeCaptor.getValue();

        assertAll("recipe",
                () -> assertEquals("Scrambled Eggs", savedRecipe.getName()),
                () -> assertEquals(2, savedRecipe.getServings()),
                () -> assertEquals(Difficulty.EASY, savedRecipe.getDifficulty())
        );

        verify(ingredientRepository).findByIdAndUserId(1L, user.getId());
        verify(recipeCategoryRepository).findById(1L);
        verify(recipeCategoryRepository).findById(2L);
        verify(recipeCategoryRepository).findById(3L);

        List<RecipeIngredient> savedIngredients = captureSavedIngredients();

        assertEquals(1, savedIngredients.size());

        RecipeIngredient savedIngredient = savedIngredients.get(0);

        assertAll("recipe ingredient",
                () -> assertEquals(new BigDecimal("4"), savedIngredient.getQuantity()),
                () -> assertEquals(Unit.EACH, savedIngredient.getUnit()),
                () -> assertFalse(savedIngredient.getOptional()),
                () -> assertEquals(ingredient, savedIngredient.getIngredient()),
                () -> assertEquals(recipe, savedIngredient.getRecipe())
        );

        List<RecipeStep> savedSteps = captureSavedSteps();

        assertEquals(1, savedSteps.size());

        RecipeStep savedStep = savedSteps.get(0);

        assertAll("recipe step",
                () -> assertEquals(1, savedStep.getStepNumber()),
                () -> assertEquals("Whisk eggs.", savedStep.getInstruction()),
                () -> assertEquals(recipe, savedStep.getRecipe())
        );

        List<RecipeCategoryAssignment> assignments = captureSavedCategories();

        assertEquals(3, assignments.size());

        RecipeCategoryAssignment assignBreak = assignments.get(0);
        RecipeCategoryAssignment assignVege = assignments.get(1);
        RecipeCategoryAssignment assignQm = assignments.get(2);

        assertAll("category assignment 1",
                () -> assertEquals(breakfast, assignBreak.getRecipeCategory()),
                () -> assertEquals(recipe, assignBreak.getRecipe())
        );

        assertAll("category assignment 2",
                () -> assertEquals(vege, assignVege.getRecipeCategory()),
                () -> assertEquals(recipe, assignVege.getRecipe())
        );

        assertAll("category assignment 3",
                () -> assertEquals(quickMeals, assignQm.getRecipeCategory()),
                () -> assertEquals(recipe, assignQm.getRecipe())
        );

        verifyNoMoreInteractions(
                recipeRepository,
                ingredientRepository,
                recipeIngredientRepository,
                recipeStepRepository,
                recipeCategoryRepository,
                recipeCategoryAssignmentRepository
        );

    }

    @Test
    void shouldCreateRecipeWithoutCategories() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        CreateRecipeRequest request = createValidRequest();

        Ingredient ingredient = createIngredient();

        request.setIngredients(List.of(createIngredientRequest()));
        request.setSteps(List.of(createStepRequest()));

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(ingredient));

        Recipe recipe = createRecipe(request, false, false, false);

        assertAll("created recipe",
                () -> assertNotNull(recipe),
                () -> assertEquals(1L, recipe.getId()),
                () -> assertEquals("Scrambled Eggs", recipe.getName()),
                () -> assertEquals(2, recipe.getServings()),
                () -> assertEquals(Difficulty.EASY, recipe.getDifficulty())
        );

        ArgumentCaptor<Recipe> recipeCaptor = ArgumentCaptor.forClass(Recipe.class);

        verify(recipeRepository).save(recipeCaptor.capture());

        Recipe savedRecipe = recipeCaptor.getValue();

        assertAll("recipe",
                () -> assertEquals("Scrambled Eggs", savedRecipe.getName()),
                () -> assertEquals(2, savedRecipe.getServings()),
                () -> assertEquals(Difficulty.EASY, savedRecipe.getDifficulty())
        );

        verify(ingredientRepository).findByIdAndUserId(1L, user.getId());

        List<RecipeIngredient> savedIngredients = captureSavedIngredients();

        assertEquals(1, savedIngredients.size());

        RecipeIngredient savedIngredient = savedIngredients.get(0);

        assertAll("recipe ingredient",
                () -> assertEquals(new BigDecimal("4"), savedIngredient.getQuantity()),
                () -> assertEquals(Unit.EACH, savedIngredient.getUnit()),
                () -> assertFalse(savedIngredient.getOptional()),
                () -> assertEquals(ingredient, savedIngredient.getIngredient()),
                () -> assertEquals(recipe, savedIngredient.getRecipe())
        );

        List<RecipeStep> savedSteps = captureSavedSteps();

        assertEquals(1, savedSteps.size());

        RecipeStep savedStep = savedSteps.get(0);

        assertAll("recipe step",
                () -> assertEquals(1, savedStep.getStepNumber()),
                () -> assertEquals("Whisk eggs.", savedStep.getInstruction()),
                () -> assertEquals(recipe, savedStep.getRecipe())
        );

        verifyNoMoreInteractions(
                recipeRepository,
                ingredientRepository,
                recipeIngredientRepository,
                recipeStepRepository,
                recipeCategoryRepository,
                recipeCategoryAssignmentRepository
        );

    }

    @Test
    void shouldGetRecipe() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = createRecipe();

        Ingredient ingredient = createIngredient();

        RecipeIngredient recipeIngredient = RecipeIngredient.builder()
                .recipe(recipe)
                .ingredient(ingredient)
                .quantity(new BigDecimal("4"))
                .unit(Unit.EACH)
                .optional(false)
                .build();

        RecipeStep step = RecipeStep.builder()
                .recipe(recipe)
                .stepNumber(1)
                .instruction("Whisk eggs.")
                .build();

        RecipeCategory category = createCategory();

        RecipeCategoryAssignment categoryAssignment =
                RecipeCategoryAssignment.builder()
                        .recipe(recipe)
                        .recipeCategory(category)
                        .build();

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(recipe));

        when(recipeIngredientRepository.findByRecipeId(1L))
                .thenReturn(List.of(recipeIngredient));

        when(recipeStepRepository.findByRecipeIdOrderByStepNumber(1L))
                .thenReturn(List.of(step));

        when(recipeCategoryAssignmentRepository.findByRecipeId(1L))
                .thenReturn(List.of(categoryAssignment));

        RecipeResponse result = recipeService.getRecipe(1L);

        assertAll("recipe",
                () -> assertEquals(1L, result.getId()),
                () -> assertEquals("Scrambled Eggs", result.getName()),
                () -> assertEquals(2, result.getPrepMinutes()),
                () -> assertEquals(5, result.getCookMinutes()),
                () -> assertEquals(7, result.getTotalMinutes()),
                () -> assertEquals(2, result.getServings()),
                () -> assertEquals(Difficulty.EASY, result.getDifficulty())
        );

        assertEquals(1, result.getIngredients().size());

        RecipeIngredientResponse ingredientResult = result.getIngredients().get(0);

        assertAll("ingredient",
                () -> assertEquals(1L, ingredientResult.getIngredientId()),
                () -> assertEquals("Eggs", ingredientResult.getIngredientName()),
                () -> assertEquals(new BigDecimal("4"), ingredientResult.getQuantity()),
                () -> assertEquals(Unit.EACH, ingredientResult.getUnit()),
                () -> assertFalse(ingredientResult.getOptional())
        );

        assertEquals(1, result.getSteps().size());

        RecipeStepResponse stepResult = result.getSteps().get(0);

        assertAll("steps",
                () -> assertEquals(1, stepResult.getStepNumber()),
                () -> assertEquals("Whisk eggs.", stepResult.getInstruction())
        );

        assertEquals(1, result.getCategories().size());

        RecipeCategoryResponse categoryResult = result.getCategories().get(0);

        assertAll("category",
                () -> assertEquals(1L, categoryResult.getId()),
                () -> assertEquals("Breakfast", categoryResult.getName())
        );

        verify(recipeRepository).findByIdAndUserId(1L, user.getId());
        verify(recipeIngredientRepository).findByRecipeId(1L);
        verify(recipeStepRepository).findByRecipeIdOrderByStepNumber(1L);
        verify(recipeCategoryAssignmentRepository).findByRecipeId(1L);

        verifyNoMoreInteractions(
                recipeRepository,
                recipeIngredientRepository,
                recipeStepRepository,
                recipeCategoryAssignmentRepository
        );
    }

    @Test
    void shouldCreateRecipeWithPassiveMinutes() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        CreateRecipeRequest request = createValidRequest();

        request.setPrepMinutes(15);
        request.setCookMinutes(10);
        request.setPassiveMinutes(120);

        Ingredient ingredient = createIngredient();

        request.setIngredients(List.of(createIngredientRequest()));
        request.setSteps(List.of(createStepRequest()));

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(ingredient));

        Recipe recipe = createRecipe(request, false, false, false);

        assertAll(
                () -> assertEquals(15, recipe.getPrepMinutes()),
                () -> assertEquals(10, recipe.getCookMinutes()),
                () -> assertEquals(120, recipe.getPassiveMinutes()),
                () -> assertEquals(25, recipe.getActiveMinutes()),
                () -> assertEquals(145, recipe.getTotalMinutes())
        );
    }

    @Test
    void shouldRejectRecipeWhenIngredientDoesNotBelongsToCurrentUser() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        CreateRecipeRequest request = createValidRequest();
        request.setIngredients(List.of(createIngredientRequest()));
        request.setSteps(List.of(createStepRequest()));
        request.setCategories(List.of());

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> recipeService.createRecipe(request)
        );

        assertAll(
                () -> assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode()),
                () -> assertEquals("Ingredient not found: 1", exception.getReason()),
                () -> verify(recipeRepository, never()).save(any(Recipe.class))
        );

    }

    @Test
    void shouldRejectRecipeWhenNestedIngredientDoesNotBelongToCurrentUser() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        CreateRecipeRequest request = createValidRequest();
        request.setIngredients(List.of(createIngredientRequest()));
        request.setSteps(List.of(createStepRequest()));
        request.setCategories(List.of());

        CreateRecipeIngredientSectionRequest sauceSection =
                new CreateRecipeIngredientSectionRequest();
        sauceSection.setName("Sauce");

        CreateRecipeIngredientSectionRequest garnishSection =
                new CreateRecipeIngredientSectionRequest();
        garnishSection.setName("Garnish");
        garnishSection.setIngredients(List.of(createIngredientRequest()));

        sauceSection.setSections(List.of(garnishSection));
        request.setIngredientSections(List.of(sauceSection));

        // The top-level ingredient belongs to the current user.
        // The nested ingredient lookup will be rejected.
        Ingredient eggs = createIngredient();

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(eggs))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> recipeService.createRecipe(request)
        );

        assertAll(
                () -> assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode()),
                () -> assertEquals("Ingredient not found: 1", exception.getReason()),
                () -> verify(ingredientRepository, times(2))
                        .findByIdAndUserId(1L, user.getId())
        );

    }

    @Test
    void shouldNotReturnRecipeWhenItDoesNotBelongToCurrentUser() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> recipeService.getRecipe(1L)
        );

        assertAll(
                () -> assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode()),
                () -> assertEquals("Recipe not found: 1", exception.getReason()),
                () -> verify(recipeIngredientRepository, never())
                        .findByRecipeId(anyLong())
        );

    }

    @Test
    void shouldNotUpdateRecipeWhenItDoesNotBelongToCurrentUser() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.empty());

        UpdateRecipeRequest request = updateValidRequest();
        request.setIngredients(List.of(createIngredientRequest()));
        request.setSteps(List.of(createStepRequest()));
        request.setCategories(List.of());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> recipeService.updateRecipe(1L, request)
        );

        assertAll(
                () -> assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode()),
                () -> assertEquals("Recipe not found: 1", exception.getReason()),
                () -> verify(recipeRepository, never()).save(any(Recipe.class))
        );

    }

    @Test
    void shouldNotDeleteRecipeWhenItDoesNotBelongToCurrentUser() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> recipeService.deleteRecipe(1L)
        );

        assertAll(
                () -> assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode()),
                () -> assertEquals("Recipe not found: 1", exception.getReason()),
                () -> verify(recipeRepository, never()).delete(any(Recipe.class)),
                () -> verify(recipeIngredientRepository, never()).deleteByRecipeId(1L),
                () -> verify(recipeStepRepository, never()).deleteByRecipeId(1L),
                () -> verify(recipeCategoryAssignmentRepository, never()).deleteByRecipeId(1L)
        );

    }

    @Test
    void shouldThrowWhenRecipeHasNoIngredients() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        CreateRecipeRequest request = createValidRequest();

        ResponseStatusException exception =  assertThrows(ResponseStatusException.class,
                () -> recipeService.createRecipe(request));

        assertEquals("Recipe must contain at least one ingredient", exception.getReason());

        verifyNoInteractions(ingredientRepository);
        verify(recipeIngredientRepository, never()).saveAll(any());

    }

    @Test
    void shouldThrowWhenGettingNonExistentRecipe() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        when(recipeRepository.findByIdAndUserId(99L, user.getId()))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> recipeService.getRecipe(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Recipe not found: 99", exception.getReason());

        verify(recipeRepository).findByIdAndUserId(99L, user.getId());

        verifyNoInteractions(
                recipeIngredientRepository,
                recipeStepRepository,
                recipeCategoryAssignmentRepository
        );

    }

    @Test
    void shouldUpdateRecipe() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = createRecipe();
        recipe.setCreatedAt(java.time.LocalDateTime.now().minusDays(1));
        recipe.setLastModifiedAt(java.time.LocalDateTime.now().minusHours(1));

        Ingredient ingredient = createIngredient();

        Ingredient duckEggs = Ingredient.builder()
                .id(2L)
                .name("Duck eggs")
                .defaultUnit(Unit.EACH)
                .build();

        CreateRecipeStepRequest step = new CreateRecipeStepRequest();
        step.setInstruction("Crack the eggs into a bowl.");

        UpdateRecipeRequest request = new UpdateRecipeRequest();

        request.setName("Creamy Scrambled Eggs");
        request.setPrepMinutes(5);
        request.setCookMinutes(10);
        request.setServings(4);
        request.setDifficulty(Difficulty.MEDIUM);
        request.setSourceUrl("https://example.com/eggs");
        request.setImageUrl("https://example.com/eggs.jpg");
        request.setStorageInstructions("Store in the fridge.");
        request.setFreezerInstructions("Not recommended.");

        CreateRecipeIngredientRequest ingredientRequest =
                createIngredientRequest(1L, "4", Unit.EACH);

        ingredientRequest.setAlternativeQuantity(new BigDecimal("2"));
        ingredientRequest.setAlternativeUnit(Unit.OZ);

        CreateRecipeIngredientSubstitutionRequest substitutionRequest =
                new CreateRecipeIngredientSubstitutionRequest();

        substitutionRequest.setIngredientId(2L);
        substitutionRequest.setQuantity(BigDecimal.ONE);
        substitutionRequest.setUnit(Unit.EACH);

        ingredientRequest.setSubstitutions(List.of(substitutionRequest));

        request.setIngredients(List.of(ingredientRequest));

        request.setSteps(List.of(step));

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(ingredient));

        when(ingredientRepository.findByIdAndUserId(2L, user.getId()))
                .thenReturn(Optional.of(duckEggs));

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(recipe));

        when(recipeRepository.save(recipe))
                .thenReturn(recipe);

        Recipe result = recipeService.updateRecipe(1L, request);

        assertAll(
                () -> assertEquals(1L, result.getId()),
                () -> assertEquals("Creamy Scrambled Eggs", result.getName()),
                () -> assertEquals(5, result.getPrepMinutes()),
                () -> assertEquals(10, result.getCookMinutes()),
                () -> assertEquals(4, result.getServings()),
                () -> assertEquals(Difficulty.MEDIUM, result.getDifficulty()),
                () -> assertEquals("https://example.com/eggs", result.getSourceUrl()),
                () -> assertEquals("https://example.com/eggs.jpg", result.getImageUrl()),
                () -> assertEquals("Store in the fridge.", result.getStorageInstructions()),
                () -> assertEquals("Not recommended.", result.getFreezerInstructions())
        );

        assertNotNull(result.getLastModifiedAt());

        ArgumentCaptor<RecipeIngredient> ingredientCaptor = ArgumentCaptor.forClass(RecipeIngredient.class);

        verify(recipeIngredientRepository).save(ingredientCaptor.capture());

        RecipeIngredient updatedIngredient = ingredientCaptor.getValue();

        assertAll("updated ingredient measurements",
                () -> assertEquals(new BigDecimal("2"), updatedIngredient.getAlternativeQuantity()),
                () -> assertEquals(Unit.OZ, updatedIngredient.getAlternativeUnit())
        );

        assertEquals(1, updatedIngredient.getSubstitutions().size());

        RecipeIngredientSubstitution updatedSubstitution = updatedIngredient.getSubstitutions().get(0);

        assertAll("updated ingredient substitution",
                () -> assertEquals(duckEggs, updatedSubstitution.getIngredient()),
                () -> assertEquals(BigDecimal.ONE, updatedSubstitution.getQuantity()),
                () -> assertEquals(Unit.EACH, updatedSubstitution.getUnit()),
                () -> assertEquals(updatedIngredient, updatedSubstitution.getRecipeIngredient())
        );

        verify(recipeRepository).findByIdAndUserId(1L, user.getId());
        verify(recipeRepository).save(recipe);

    }

    @Test
    void shouldUpdateRecipeWithPassiveMinutes() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = createRecipe();

        Ingredient ingredient = createIngredient();

        CreateRecipeStepRequest step = new CreateRecipeStepRequest();
        step.setInstruction("Crack the eggs into a bowl.");

        UpdateRecipeRequest request = updateValidRequest();

        request.setPrepMinutes(15);
        request.setCookMinutes(10);
        request.setPassiveMinutes(120);
        request.setIngredients(List.of(createIngredientRequest(1L, "4", Unit.EACH)));
        request.setSteps(List.of(step));
        request.setCategories(List.of());

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(ingredient));

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(recipe));

        when(recipeRepository.save(recipe))
                .thenReturn(recipe);

        Recipe result = recipeService.updateRecipe(1L, request);

        assertAll(
                () -> assertEquals(15, result.getPrepMinutes()),
                () -> assertEquals(10, result.getCookMinutes()),
                () -> assertEquals(120, result.getPassiveMinutes()),
                () -> assertEquals(25, result.getActiveMinutes()),
                () -> assertEquals(145, result.getTotalMinutes())
        );

        verify(recipeRepository).findByIdAndUserId(1L, user.getId());
        verify(recipeRepository).save(recipe);

    }

    @Test
    void shouldThrowWhenRecipeDoesNotExist() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        UpdateRecipeRequest request = new UpdateRecipeRequest();

        request.setName("Updated Recipe");
        request.setPrepMinutes(5);
        request.setCookMinutes(10);
        request.setServings(4);
        request.setDifficulty(Difficulty.EASY);
        request.setIngredients(List.of(createIngredientRequest(1L, "4", Unit.EACH)));

        CreateRecipeStepRequest step = new CreateRecipeStepRequest();
        step.setInstruction("Crack the eggs into a bowl.");

        request.setSteps(List.of(step));

        when(recipeRepository.findByIdAndUserId(99L, user.getId()))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> recipeService.updateRecipe(99L, request)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Recipe not found: 99", exception.getReason());

        verify(recipeRepository).findByIdAndUserId(99L, user.getId());
        verify(recipeRepository, never()).save(any());

    }

    @Test
    void shouldDeleteRecipe() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = createRecipe();

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(recipe));

        recipeService.deleteRecipe(1L);

        verify(recipeRepository).findByIdAndUserId(1L, user.getId());
        verify(recipeRepository).delete(recipe);

    }

    @Test
    void shouldThrowWhenDeletingNonExistentRecipe() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        when(recipeRepository.findByIdAndUserId(99L, user.getId()))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> recipeService.deleteRecipe(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Recipe not found: 99", exception.getReason());

        verify(recipeRepository).findByIdAndUserId(99L, user.getId());
        verify(recipeRepository, never()).delete(any(Recipe.class));

    }

    @Test
    void shouldReplaceRecipeIngredientWhenUpdatingRecipe() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = createRecipe();

        UpdateRecipeRequest request = updateValidRequest();

        CreateRecipeIngredientRequest ingredientRequest = new CreateRecipeIngredientRequest();

        ingredientRequest.setIngredientId(2L);
        ingredientRequest.setQuantity(new BigDecimal("250"));
        ingredientRequest.setUnit(Unit.G);
        ingredientRequest.setPreparation("chopped");
        ingredientRequest.setOptional(false);

        request.setIngredients(List.of(ingredientRequest));

        CreateRecipeStepRequest step = new CreateRecipeStepRequest();
        step.setInstruction("Crack the eggs into a bowl.");

        request.setSteps(List.of(step));

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(recipe));

        Ingredient ingredient = Ingredient.builder()
                .id(2L)
                .name("Butter")
                .build();

        when(ingredientRepository.findByIdAndUserId(2L, user.getId()))
                .thenReturn(Optional.of(ingredient));

        recipeService.updateRecipe(1L, request);

        verify(recipeIngredientRepository).deleteByRecipeId(1L);

        verify(recipeIngredientRepository)
                .save(argThat(recipeIngredient ->
                        recipeIngredient.getRecipe() == recipe
                        && recipeIngredient.getIngredient() == ingredient
                        && recipeIngredient.getQuantity().equals(new BigDecimal("250"))
                        && recipeIngredient.getUnit() == Unit.G
                        && "chopped".equals(recipeIngredient.getPreparation())
                        && Boolean.FALSE.equals(recipeIngredient.getOptional())
                ));

    }

    @Test
    void shouldThrowWhenUpdatingRecipeWithNonExistingIngredient() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = createRecipe();

        UpdateRecipeRequest request = updateValidRequest();

        CreateRecipeIngredientRequest ingredientRequest = new CreateRecipeIngredientRequest();

        ingredientRequest.setIngredientId(99L);
        ingredientRequest.setQuantity(new BigDecimal("250"));
        ingredientRequest.setUnit(Unit.G);
        ingredientRequest.setOptional(false);

        request.setIngredients(List.of(ingredientRequest));

        CreateRecipeStepRequest step = new CreateRecipeStepRequest();
        step.setInstruction("Crack the eggs into a bowl.");

        request.setSteps(List.of(step));

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(recipe));

        when(ingredientRepository.findByIdAndUserId(99L, user.getId()))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> recipeService.updateRecipe(1L, request)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Ingredient not found: 99", exception.getReason());

        verify(recipeRepository).findByIdAndUserId(1L, user.getId());
        verify(ingredientRepository).findByIdAndUserId(99l, user.getId());
        verify(recipeIngredientRepository, never()).deleteByRecipeId(anyLong());
        verify(recipeIngredientRepository, never()).save(any());
        verifyNoMoreInteractions(recipeIngredientRepository);

    }

    @Test
    void shouldReplaceRecipeStepsWhenUpdatingRecipes() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = createRecipe();

        Ingredient ingredient = createIngredient();

        UpdateRecipeRequest request = updateValidRequest();
        request.setIngredients(List.of(createIngredientRequest(1L, "4", Unit.EACH)));

        CreateRecipeStepRequest firstStep = new CreateRecipeStepRequest();
        firstStep.setInstruction("Crack the eggs into a bowl.");

        CreateRecipeStepRequest secondStep = new CreateRecipeStepRequest();
        secondStep.setInstruction("Whisk the eggs.");

        request.setSteps(List.of(firstStep, secondStep));

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(ingredient));

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(recipe));

        recipeService.updateRecipe(1L, request);

        verify(recipeStepRepository).deleteByRecipeId(1L);
        verify(recipeStepRepository).save(argThat(step ->
                step.getRecipe() == recipe
                && step.getStepNumber() == 1
                && "Crack the eggs into a bowl.".equals(step.getInstruction())
        ));

        verify(recipeStepRepository).save(argThat(step ->
                step.getRecipe() == recipe
                && step.getStepNumber() == 2
                && "Whisk the eggs.".equals(step.getInstruction())
        ));

    }

    @Test
    void shouldReplaceRecipeCategoriesWhenUpdatingRecipe() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = createRecipe();

        Ingredient ingredient = createIngredient();

        CreateRecipeStepRequest step = new CreateRecipeStepRequest();
        step.setInstruction("Crack the eggs into a bowl.");

        UpdateRecipeRequest request = updateValidRequest();
        request.setIngredients(List.of(createIngredientRequest(1L, "4", Unit.EACH)));
        request.setSteps(List.of(step));

        CreateRecipeCategoryRequest categoryRequest = new CreateRecipeCategoryRequest();

        categoryRequest.setRecipeCategoryId(2L);

        request.setCategories(List.of(categoryRequest));

        RecipeCategory category = RecipeCategory.builder()
                .id(2L)
                .name("Breakfast")
                .build();

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(ingredient));

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(recipe));

        when(recipeCategoryRepository.findById(2L))
                .thenReturn(Optional.of(category));

        recipeService.updateRecipe(1L, request);

        verify(recipeCategoryAssignmentRepository)
                .deleteByRecipeId(1L);

        verify(recipeCategoryAssignmentRepository).save(argThat(assignement ->
                assignement.getRecipe() == recipe
                && assignement.getRecipeCategory() == category
        ));

    }

    @Test
    void shouldThrowWhenUpdatingRecipeWithNonExistingCategory() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = createRecipe();

        Ingredient ingredient = createIngredient();

        UpdateRecipeRequest request = updateValidRequest();
        request.setIngredients(List.of(createIngredientRequest(1L, "4", Unit.EACH)));

        CreateRecipeStepRequest step = new CreateRecipeStepRequest();
        step.setInstruction("Crack the eggs into a bowl.");

        request.setSteps(List.of(step));

        CreateRecipeCategoryRequest categoryRequest = new CreateRecipeCategoryRequest();

        categoryRequest.setRecipeCategoryId(99L);

        request.setCategories(List.of(categoryRequest));

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(ingredient));

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(recipe));

        when(recipeCategoryRepository.findById(99L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> recipeService.updateRecipe(1L, request)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(recipeCategoryRepository).findById(99L);

        verify(recipeCategoryAssignmentRepository, never())
                .deleteByRecipeId(1L);

        verify(recipeCategoryAssignmentRepository, never())
                .save(any(RecipeCategoryAssignment.class));

    }

    @Test
    void shouldDeleteRecipeAndItsRelatedData() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = createRecipe();

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(recipe));

        recipeService.deleteRecipe(1L);

        verify(recipeRepository).findByIdAndUserId(1L, user.getId());
        verify(recipeIngredientRepository).deleteByRecipeId(1L);
        verify(recipeStepRepository).deleteByRecipeId(1L);
        verify(recipeCategoryAssignmentRepository).deleteByRecipeId(1L);

        verify(recipeIngredientSectionRepository).deleteByRecipeId(1L);
        verify(recipeInstructionSectionRepository).deleteByRecipeId(1L);

        verify(recipeRepository).delete(recipe);

    }

    @Test
    void shouldNotDeleteRelatedDataWhenRecipeDoesNotExist() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        when(recipeRepository.findByIdAndUserId(99L, user.getId()))
                .thenReturn(Optional.empty());

        assertThrows(
                ResponseStatusException.class,
                () -> recipeService.deleteRecipe(99L)
        );

        verify(recipeIngredientRepository, never())
                .deleteByRecipeId(99L);

        verify(recipeStepRepository, never())
                .deleteByRecipeId(99L);

        verify(recipeCategoryAssignmentRepository, never())
                .deleteByRecipeId(99L);

        verify(recipeRepository, never())
                .delete(any(Recipe.class));
        
    }

    @Test
    void shouldFindRecipesByName() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe chicken = Recipe.builder()
                .id(1L)
                .name("Chicken Curry")
                .servings(4)
                .build();

        Recipe pasta = Recipe.builder()
                .id(2L)
                .name("Chicken Pasta")
                .servings(4)
                .build();

        when(recipeRepository.findByUserIdAndNameContainingIgnoreCase(user.getId(), "chicken"))
                .thenReturn(List.of(chicken, pasta));

        List<RecipeResponse> result = recipeService.findRecipes("chicken");

        assertEquals(2, result.size());
        assertEquals("Chicken Curry", result.get(0).getName());
        assertEquals("Chicken Pasta", result.get(1).getName());

        verify(recipeRepository).findByUserIdAndNameContainingIgnoreCase(user.getId(), "chicken");

    }

    @Test
    void shouldFindRecipeSummaries() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = Recipe.builder()
                .id(1L)
                .name("Chicken Curry")
                .prepMinutes(15)
                .cookMinutes(30)
                .passiveMinutes(60)
                .servings(4)
                .difficulty(Difficulty.MEDIUM)
                .imageUrl("chicken-curry.jpg")
                .build();

        when(recipeRepository.findByUserIdAndNameContainingIgnoreCase(user.getId(), "chicken"))
                .thenReturn(List.of(recipe));

        List<RecipeSummaryResponse> result = recipeService.findRecipeSummaries("chicken");

        assertEquals(1, result.size());

        RecipeSummaryResponse summary = result.get(0);

        assertAll(
                () -> assertEquals(1L, summary.getId()),
                () -> assertEquals("Chicken Curry", summary.getName()),
                () -> assertEquals(15, summary.getPrepMinutes()),
                () -> assertEquals(30, summary.getCookMinutes()),
                () -> assertEquals(45, summary.getActiveMinutes()),
                () -> assertEquals(60, summary.getPassiveMinutes()),
                () -> assertEquals(105, summary.getTotalMinutes()),
                () -> assertEquals(4, summary.getServings()),
                () -> assertEquals(Difficulty.MEDIUM, summary.getDifficulty()),
                () -> assertEquals("chicken-curry.jpg", summary.getImageUrl())
        );

        verify(recipeRepository).findByUserIdAndNameContainingIgnoreCase(user.getId(), "chicken");

    }

    @Test
    void shouldFindRecipeSummariesWithCategories() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe chicken = Recipe.builder()
                .id(1L)
                .name("Chicken Curry")
                .prepMinutes(15)
                .cookMinutes(30)
                .servings(4)
                .difficulty(Difficulty.MEDIUM)
                .imageUrl("chicken-curry.jpg")
                .build();

        Recipe pasta  = Recipe.builder()
                .id(2L)
                .name("Chicken Pasta")
                .prepMinutes(10)
                .cookMinutes(20)
                .servings(2)
                .difficulty(Difficulty.EASY)
                .imageUrl("chicken-pasta.jpg")
                .build();

        RecipeCategory curryCategory = RecipeCategory.builder()
                .id(1L)
                .name("Dinner")
                .build();

        RecipeCategory pastaCategory = RecipeCategory.builder()
                .id(2L)
                .name("Quick Meals")
                .build();

        RecipeCategoryAssignment chickenAssignment = RecipeCategoryAssignment.builder()
                .recipe(chicken)
                .recipeCategory(curryCategory)
                .build();

        RecipeCategoryAssignment pastaAssignment = RecipeCategoryAssignment.builder()
                .recipe(pasta)
                .recipeCategory(pastaCategory)
                .build();

        when(recipeRepository.findByUserIdAndNameContainingIgnoreCase(user.getId(), "chicken"))
                .thenReturn(List.of(chicken, pasta));

        when(recipeCategoryAssignmentRepository.findByRecipeId(1L))
                .thenReturn(List.of(chickenAssignment));

        when(recipeCategoryAssignmentRepository.findByRecipeId(2L))
                .thenReturn(List.of(pastaAssignment));

        List<RecipeSummaryResponse> result = recipeService.findRecipeSummaries("chicken");

        assertEquals(2, result.size());

        RecipeSummaryResponse chickenResult = result.get(0);

        assertAll("chicken summary",
                () -> assertEquals(1L, chickenResult.getId()),
                () -> assertEquals("Chicken Curry", chickenResult.getName()),
                () -> assertEquals(15, chickenResult.getPrepMinutes()),
                () -> assertEquals(30, chickenResult.getCookMinutes()),
                () -> assertEquals(45, chickenResult.getTotalMinutes()),
                () -> assertEquals(4, chickenResult.getServings()),
                () -> assertEquals(Difficulty.MEDIUM, chickenResult.getDifficulty()),
                () -> assertEquals("chicken-curry.jpg", chickenResult.getImageUrl())
        );

        assertEquals(1, chickenResult.getCategories().size());

        assertAll("chicken category",
                () -> assertEquals(1L, chickenResult.getCategories().get(0).getId()),
                () -> assertEquals("Dinner", chickenResult.getCategories().get(0).getName())
        );

        RecipeSummaryResponse pastaResult = result.get(1);

        assertAll("pasta summary",
                () -> assertEquals(2L, pastaResult.getId()),
                () -> assertEquals("Chicken Pasta", pastaResult.getName()),
                () -> assertEquals(10, pastaResult.getPrepMinutes()),
                () -> assertEquals(20, pastaResult.getCookMinutes()),
                () -> assertEquals(30, pastaResult.getTotalMinutes()),
                () -> assertEquals(2, pastaResult.getServings()),
                () -> assertEquals(Difficulty.EASY, pastaResult.getDifficulty()),
                () -> assertEquals("chicken-pasta.jpg", pastaResult.getImageUrl())
        );

        assertEquals(1, pastaResult.getCategories().size());

        assertAll("pasta-category",
                () -> assertEquals(2L, pastaResult.getCategories().get(0).getId()),
                () -> assertEquals("Quick Meals",
                        pastaResult.getCategories().get(0).getName())
        );

        verify(recipeRepository).findByUserIdAndNameContainingIgnoreCase(user.getId(), "chicken");
        verify(recipeCategoryAssignmentRepository).findByRecipeId(1L);
        verify(recipeCategoryAssignmentRepository).findByRecipeId(2L);

    }

    @Test
    void shouldCreateRecipeWithOnlySectionedIngredients() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        CreateRecipeRequest request = createValidRequest();

        Ingredient ingredient = createIngredient();

        request.setIngredients(List.of());
        request.setSteps(List.of(createStepRequest()));

        CreateRecipeIngredientSectionRequest section = new CreateRecipeIngredientSectionRequest();

        section.setName("Main");
        section.setIngredients(List.of(createIngredientRequest()));

        request.setIngredientSections(List.of(section));

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(ingredient));

        when(recipeRepository.save(any(Recipe.class)))
                .thenAnswer(invocation -> {
                    Recipe recipe = invocation.getArgument(0);
                    recipe.setId(1L);
                    return recipe;
                });

        Recipe recipe = recipeService.createRecipe(request);

        assertNotNull(recipe);

        verify(recipeIngredientSectionRepository)
                .save(argThat(savedSection ->
                        "Main".equals(savedSection.getName())
                        && savedSection.getRecipe() == recipe));

        verify(recipeIngredientRepository)
                .save(argThat(savedIngredient ->
                        savedIngredient.getRecipe() == recipe
                        && savedIngredient.getIngredient() == ingredient));

    }

    @Test
    void shouldCreateRecipeWithOnlySectionedSteps() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        CreateRecipeRequest request = createValidRequest();

        Ingredient ingredient = createIngredient();

        request.setIngredients(List.of(createIngredientRequest()));
        request.setSteps(List.of());

        CreateRecipeInstructionSectionRequest section = new CreateRecipeInstructionSectionRequest();

        section.setName("Method");
        section.setSteps(List.of(createStepRequest("Whisk the eggs.")));

        request.setInstructionSections(List.of(section));

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(ingredient));

        Recipe recipe = createRecipe(request, false, false, true);

        assertNotNull(recipe);

        verify(recipeInstructionSectionRepository)
                .save(argThat(savedSection ->
                        "Method".equals(savedSection.getName())
                        && savedSection.getRecipe() == recipe));

        verify(recipeStepRepository)
                .save(argThat(savedStep ->
                        savedStep.getRecipe() == recipe
                        && "Whisk the eggs.".equals(savedStep.getInstruction())
                        && savedStep.getSection() != null));

    }

    @Test
    void shouldThrowWhenRecipeHasNoSteps() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        CreateRecipeRequest request = createValidRequest();

        request.setIngredients(List.of(createIngredientRequest()));
        request.setSteps(List.of());
        request.setInstructionSections(List.of());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> recipeService.createRecipe(request)
        );

        assertEquals(
                "Recipe must contain at least one step",
                exception.getReason()
        );

        verifyNoInteractions(recipeStepRepository);

    }

    @Test
    void shouldUpdateRecipeWithOnlySectionedIngredients() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = createRecipe();
        Ingredient ingredient = createIngredient();

        Ingredient duckEggs = Ingredient.builder()
                .id(2L)
                .name("Duck eggs")
                .defaultUnit(Unit.EACH)
                .build();

        UpdateRecipeRequest request = updateValidRequest();

        request.setIngredients(List.of());
        request.setSteps(List.of(createStepRequest()));

        CreateRecipeIngredientSectionRequest section = new CreateRecipeIngredientSectionRequest();

        section.setName("Main");

        CreateRecipeIngredientRequest ingredientRequest =
                createIngredientRequest(1L, "4", Unit.EACH);

        ingredientRequest.setAlternativeQuantity(new BigDecimal("2"));
        ingredientRequest.setAlternativeUnit(Unit.OZ);

        section.setIngredients(List.of(ingredientRequest));

        CreateRecipeIngredientSubstitutionRequest substitutionRequest =
                new CreateRecipeIngredientSubstitutionRequest();

        substitutionRequest.setIngredientId(2L);
        substitutionRequest.setQuantity(BigDecimal.ONE);
        substitutionRequest.setUnit(Unit.EACH);

        ingredientRequest.setSubstitutions(List.of(substitutionRequest));

        section.setIngredients(List.of(ingredientRequest));

        request.setIngredientSections(List.of(section));

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(recipe));

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(ingredient));

        when(ingredientRepository.findByIdAndUserId(2L, user.getId()))
                .thenReturn(Optional.of(duckEggs));

        mockSaveIngredientSectionRepository();

        recipeService.updateRecipe(1L, request);

        verify(recipeIngredientSectionRepository)
                .save(argThat(savedSection ->
                        "Main".equals(savedSection.getName())
                        && savedSection.getRecipe() == recipe));

        ArgumentCaptor<RecipeIngredient> ingredientCaptor = ArgumentCaptor.forClass(RecipeIngredient.class);


        verify(recipeIngredientRepository).save(ingredientCaptor.capture());

        RecipeIngredient savedIngredient = ingredientCaptor.getValue();

        assertEquals(recipe, savedIngredient.getRecipe());
        assertEquals(ingredient, savedIngredient.getIngredient());
        assertNotNull(savedIngredient.getSection());

        assertEquals(1, savedIngredient.getSubstitutions().size());

        RecipeIngredientSubstitution savedSubstitution = savedIngredient.getSubstitutions().get(0);

        assertAll("nested ingredient substitution",
                () -> assertEquals(duckEggs, savedSubstitution.getIngredient()),
                () -> assertEquals(BigDecimal.ONE, savedSubstitution.getQuantity()),
                () -> assertEquals(Unit.EACH, savedSubstitution.getUnit()),
                () -> assertEquals(savedIngredient, savedSubstitution.getRecipeIngredient())
        );

    }

    @Test
    void shouldUpdateRecipeWithOnlySectionedSteps() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = createRecipe();

        UpdateRecipeRequest request = updateValidRequest();

        request.setIngredients(List.of(createIngredientRequest()));
        request.setSteps(List.of());

        CreateRecipeInstructionSectionRequest section = new CreateRecipeInstructionSectionRequest();

        section.setName("Main");

        section.setSteps(List.of(createStepRequest("Whisk eggs.")));

        request.setInstructionSections(List.of(section));

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(recipe));

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(createIngredient()));

        when(recipeInstructionSectionRepository.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        recipeService.updateRecipe(1L, request);

        verify(recipeInstructionSectionRepository)
                .save(argThat(savedSection ->
                        "Main".equals(savedSection.getName())
                        && savedSection.getRecipe() == recipe));

        ArgumentCaptor<RecipeStep> stepCaptor = ArgumentCaptor.forClass(RecipeStep.class);

        verify(recipeStepRepository).save(stepCaptor.capture());

        RecipeStep savedStep = stepCaptor.getValue();

        assertEquals(recipe, savedStep.getRecipe());
        assertEquals("Whisk eggs.", savedStep.getInstruction());
        assertNotNull(savedStep.getSection());

    }

    @Test
    void shouldUpdateRecipeWithNestedInstructionSections() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = createRecipe();

        UpdateRecipeRequest request = updateValidRequest();

        request.setIngredients(List.of(createIngredientRequest()));
        request.setSteps(List.of());

        CreateRecipeInstructionSectionRequest parentSection = new CreateRecipeInstructionSectionRequest();

        parentSection.setName("Main");

        CreateRecipeInstructionSectionRequest childSection = new CreateRecipeInstructionSectionRequest();

        childSection.setName("Preparation");
        childSection.setSteps(List.of(createStepRequest("Whisk eggs.")));

        parentSection.setSections(List.of(childSection));

        request.setInstructionSections(List.of(parentSection));

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(recipe));

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(createIngredient()));

        when(recipeInstructionSectionRepository.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        recipeService.updateRecipe(1L, request);

        ArgumentCaptor<RecipeInstructionSection> sectionCaptor =
                ArgumentCaptor.forClass(RecipeInstructionSection.class);

        verify(recipeInstructionSectionRepository, times(2))
                .save(sectionCaptor.capture());

        List<RecipeInstructionSection> savedSections = sectionCaptor.getAllValues();

        RecipeInstructionSection savedParent = savedSections.get(0);
        RecipeInstructionSection savedChild = savedSections.get(1);

        assertEquals("Main", savedParent.getName());
        assertEquals(recipe, savedParent.getRecipe());
        assertNull(savedParent.getParentSection());

        assertEquals("Preparation", savedChild.getName());
        assertEquals(recipe, savedChild.getRecipe());
        assertEquals(savedParent, savedChild.getParentSection());

        ArgumentCaptor<RecipeStep> stepCaptor =
                ArgumentCaptor.forClass(RecipeStep.class);

        verify(recipeStepRepository).save(stepCaptor.capture());

        RecipeStep savedStep = stepCaptor.getValue();

        assertEquals(recipe, savedStep.getRecipe());
        assertEquals("Whisk eggs.", savedStep.getInstruction());
        assertEquals(savedChild, savedStep.getSection());

    }

    @Test
    void shouldUpdateRecipeWithTwoLevelsOfNestedInstructionSections() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = createRecipe();

        UpdateRecipeRequest request = updateValidRequest();

        request.setIngredients(List.of(createIngredientRequest()));
        request.setSteps(List.of());

        CreateRecipeInstructionSectionRequest mainSection = new CreateRecipeInstructionSectionRequest();

        mainSection.setName("Main");

        CreateRecipeInstructionSectionRequest preparationSection = new CreateRecipeInstructionSectionRequest();

        preparationSection.setName("Preparation");

        CreateRecipeInstructionSectionRequest finishingSection = new CreateRecipeInstructionSectionRequest();

        finishingSection.setName("Finishing");
        finishingSection.setSteps(List.of(createStepRequest("Garnish and serve.")));

        preparationSection.setSections(List.of(finishingSection));
        mainSection.setSections(List.of(preparationSection));

        request.setInstructionSections(List.of(mainSection));

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(recipe));

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(createIngredient()));

        when(recipeInstructionSectionRepository.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        recipeService.updateRecipe(1L, request);

        ArgumentCaptor<RecipeInstructionSection> sectionCaptor =
                ArgumentCaptor.forClass(RecipeInstructionSection.class);

        verify(recipeInstructionSectionRepository, times(3))
                .save(sectionCaptor.capture());

        List<RecipeInstructionSection> savedSections = sectionCaptor.getAllValues();

        RecipeInstructionSection savedMain = savedSections.get(0);
        RecipeInstructionSection savedPreparation = savedSections.get(1);
        RecipeInstructionSection savedFinishing = savedSections.get(2);

        assertEquals("Main", savedMain.getName());
        assertNull(savedMain.getParentSection());

        assertEquals("Preparation", savedPreparation.getName());
        assertEquals(savedMain, savedPreparation.getParentSection());

        assertEquals("Finishing", savedFinishing.getName());
        assertEquals(savedPreparation, savedFinishing.getParentSection());

        ArgumentCaptor<RecipeStep> stepCaptor =
                ArgumentCaptor.forClass(RecipeStep.class);

        verify(recipeStepRepository).save(stepCaptor.capture());

        RecipeStep savedStep = stepCaptor.getValue();

        assertEquals("Garnish and serve.", savedStep.getInstruction());
        assertEquals(savedFinishing, savedStep.getSection());

    }

    @Test
    void shouldContinueStepNumberingAcrossNestedInstructionSections() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = createRecipe();

        UpdateRecipeRequest request = updateValidRequest();

        request.setIngredients(List.of(createIngredientRequest()));

        // One top-level step
        request.setSteps(List.of(createStepRequest("Preheat the oven.")));

        CreateRecipeInstructionSectionRequest mainSection = new CreateRecipeInstructionSectionRequest();
        mainSection.setName("Main");

        // One step directly inside Main
        mainSection.setSteps(List.of(createStepRequest("Mix the ingredients.")));

        CreateRecipeInstructionSectionRequest preparationSection = new CreateRecipeInstructionSectionRequest();
        preparationSection.setName("Preparation");

        // One step inside the child section
        preparationSection.setSteps(List.of(createStepRequest("Pour into the baking dish.")));

        mainSection.setSections(List.of(preparationSection));

        request.setInstructionSections(List.of(mainSection));

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(recipe));

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(createIngredient()));

        when(recipeInstructionSectionRepository.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        recipeService.updateRecipe(1L, request);

        ArgumentCaptor<RecipeStep> stepCaptor =
                ArgumentCaptor.forClass(RecipeStep.class);

        verify(recipeStepRepository, times(3))
                .save(stepCaptor.capture());

        List<RecipeStep> savedSteps = stepCaptor.getAllValues();

        RecipeStep topLevelStep = savedSteps.get(0);
        RecipeStep mainStep = savedSteps.get(1);
        RecipeStep preparationStep = savedSteps.get(2);

        assertEquals("Preheat the oven.", topLevelStep.getInstruction());
        assertEquals(1, topLevelStep.getStepNumber());
        assertNull(topLevelStep.getSection());

        assertEquals("Mix the ingredients.", mainStep.getInstruction());
        assertEquals(2, mainStep.getStepNumber());

        assertEquals("Pour into the baking dish.", preparationStep.getInstruction());
        assertEquals(3, preparationStep.getStepNumber());

    }

    @Test
    void shouldSaveMultipleStepsAndSiblingInstructionSectionsInOrder() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = createRecipe();

        UpdateRecipeRequest request = updateValidRequest();

        request.setIngredients(List.of(createIngredientRequest()));
        request.setSteps(List.of());

        CreateRecipeInstructionSectionRequest mainSection = new CreateRecipeInstructionSectionRequest();
        mainSection.setName("Main");
        mainSection.setSteps(List.of(
                createStepRequest("Step A"),
                createStepRequest("Step B")
        ));

        CreateRecipeInstructionSectionRequest preparationSection = new CreateRecipeInstructionSectionRequest();
        preparationSection.setName("Preparation");
        preparationSection.setSteps(List.of(
                createStepRequest("Step C"),
                createStepRequest("Step D")
        ));

        CreateRecipeInstructionSectionRequest cookingSection = new CreateRecipeInstructionSectionRequest();
        cookingSection.setName("Cooking");
        cookingSection.setSteps(List.of(createStepRequest("Step E")));

        mainSection.setSections(List.of(
                preparationSection,
                cookingSection
        ));

        request.setInstructionSections(List.of(mainSection));

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(recipe));

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(createIngredient()));

        when(recipeInstructionSectionRepository.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        recipeService.updateRecipe(1L, request);

        ArgumentCaptor<RecipeInstructionSection> sectionCaptor =
                ArgumentCaptor.forClass(RecipeInstructionSection.class);

        verify(recipeInstructionSectionRepository, times(3))
                .save(sectionCaptor.capture());

        List<RecipeInstructionSection> savedSections = sectionCaptor.getAllValues();

        RecipeInstructionSection savedMain = savedSections.get(0);
        RecipeInstructionSection savedPreparation = savedSections.get(1);
        RecipeInstructionSection savedCooking = savedSections.get(2);

        assertEquals("Main", savedMain.getName());
        assertNull(savedMain.getParentSection());
        assertEquals(0, savedMain.getSortOrder());

        assertEquals("Preparation", savedPreparation.getName());
        assertEquals(savedMain, savedPreparation.getParentSection());
        assertEquals(0, savedPreparation.getSortOrder());

        assertEquals("Cooking", savedCooking.getName());
        assertEquals(savedMain, savedCooking.getParentSection());
        assertEquals(1, savedCooking.getSortOrder());

        ArgumentCaptor<RecipeStep> stepCaptor =
                ArgumentCaptor.forClass(RecipeStep.class);

        verify(recipeStepRepository, times(5)).save(stepCaptor.capture());

        List<RecipeStep> savedSteps = stepCaptor.getAllValues();

        assertEquals("Step A", savedSteps.get(0).getInstruction());
        assertEquals(1, savedSteps.get(0).getStepNumber());
        assertEquals(savedMain, savedSteps.get(0).getSection());

        assertEquals("Step B", savedSteps.get(1).getInstruction());
        assertEquals(2, savedSteps.get(1).getStepNumber());
        assertEquals(savedMain, savedSteps.get(1).getSection());

        assertEquals("Step C", savedSteps.get(2).getInstruction());
        assertEquals(3, savedSteps.get(2).getStepNumber());
        assertEquals(savedPreparation, savedSteps.get(2).getSection());

        assertEquals("Step D", savedSteps.get(3).getInstruction());
        assertEquals(4, savedSteps.get(3).getStepNumber());
        assertEquals(savedPreparation, savedSteps.get(3).getSection());

        assertEquals("Step E", savedSteps.get(4).getInstruction());
        assertEquals(5, savedSteps.get(4).getStepNumber());
        assertEquals(savedCooking, savedSteps.get(4).getSection());

    }

    @Test
    void shouldAllowRecipeWithStepOnlyInDeeplyNestedInstructionSection() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = createRecipe();

        UpdateRecipeRequest request = updateValidRequest();

        request.setIngredients(List.of(createIngredientRequest()));
        request.setSteps(List.of());

        CreateRecipeInstructionSectionRequest mainSection = new CreateRecipeInstructionSectionRequest();
        mainSection.setName("Main");

        CreateRecipeInstructionSectionRequest preparationSection = new CreateRecipeInstructionSectionRequest();
        preparationSection.setName("Preparation");

        CreateRecipeInstructionSectionRequest finishingSection = new CreateRecipeInstructionSectionRequest();
        finishingSection.setName("Finishing");
        finishingSection.setSteps(List.of(createStepRequest("Garnish and serve.")));

        preparationSection.setSections(List.of(finishingSection));
        mainSection.setSections(List.of(preparationSection));

        request.setInstructionSections(List.of(mainSection));

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(recipe));

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(createIngredient()));

        when(recipeInstructionSectionRepository.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(recipeStepRepository.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        assertDoesNotThrow(() -> recipeService.updateRecipe(1L, request));

        verify(recipeStepRepository).save(any(RecipeStep.class));

    }

    @Test
    void shouldUpdateRecipeWithNestedIngredientSections() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = createRecipe();

        UpdateRecipeRequest request = updateValidRequest();

        request.setIngredients(List.of());
        request.setSteps(List.of(createStepRequest("Cook the meal.")));

        CreateRecipeIngredientSectionRequest parentSection = new CreateRecipeIngredientSectionRequest();
        parentSection.setName("Main");

        CreateRecipeIngredientSectionRequest childSection = new CreateRecipeIngredientSectionRequest();
        childSection.setName("Sauce");
        childSection.setIngredients(List.of(createIngredientRequest()));

        parentSection.setSections(List.of(childSection));

        request.setIngredientSections(List.of(parentSection));

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(recipe));

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(createIngredient()));

        when(recipeIngredientSectionRepository.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        recipeService.updateRecipe(1L, request);

        ArgumentCaptor<RecipeIngredientSection> sectionCaptor =
                ArgumentCaptor.forClass(RecipeIngredientSection.class);

        verify(recipeIngredientSectionRepository, times(2))
                .save(sectionCaptor.capture());

        List<RecipeIngredientSection> savedSections = sectionCaptor.getAllValues();

        RecipeIngredientSection savedParent = savedSections.get(0);
        RecipeIngredientSection savedChild = savedSections.get(1);

        assertEquals("Main", savedParent.getName());
        assertEquals(recipe, savedParent.getRecipe());
        assertNull(savedParent.getParentSection());

        assertEquals("Sauce", savedChild.getName());
        assertEquals(recipe, savedChild.getRecipe());
        assertEquals(savedParent, savedChild.getParentSection());

        ArgumentCaptor<RecipeIngredient> ingredientCaptor =
                ArgumentCaptor.forClass(RecipeIngredient.class);

        verify(recipeIngredientRepository).save(ingredientCaptor.capture());

        RecipeIngredient savedIngredient = ingredientCaptor.getValue();

        assertEquals(recipe, savedIngredient.getRecipe());
        assertEquals(savedChild, savedIngredient.getSection());

    }

    @Test
    void shouldUpdateRecipeWithTwoLevelsOfNestedIngredientSections() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = createRecipe();

        UpdateRecipeRequest request = updateValidRequest();

        request.setIngredients(List.of());
        request.setSteps(List.of(createStepRequest("Cook the meal.")));

        CreateRecipeIngredientSectionRequest mainSection = new CreateRecipeIngredientSectionRequest();
        mainSection.setName("Main");

        CreateRecipeIngredientSectionRequest preparationSection = new CreateRecipeIngredientSectionRequest();
        preparationSection.setName("Preparation");

        CreateRecipeIngredientSectionRequest finishingSection = new CreateRecipeIngredientSectionRequest();
        finishingSection.setName("Finishing");
        finishingSection.setIngredients(List.of(createIngredientRequest()));

        preparationSection.setSections(List.of(finishingSection));
        mainSection.setSections(List.of(preparationSection));

        request.setIngredientSections(List.of(mainSection));

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(recipe));

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(createIngredient()));

        when(recipeIngredientSectionRepository.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        recipeService.updateRecipe(1L, request);

        ArgumentCaptor<RecipeIngredientSection> sectionCaptor =
                ArgumentCaptor.forClass(RecipeIngredientSection.class);

        verify(recipeIngredientSectionRepository, times(3))
                .save(sectionCaptor.capture());

        List<RecipeIngredientSection> savedSections = sectionCaptor.getAllValues();

        RecipeIngredientSection savedMain = savedSections.get(0);
        RecipeIngredientSection savedPreparation = savedSections.get(1);
        RecipeIngredientSection savedFinishing = savedSections.get(2);

        assertEquals("Main", savedMain.getName());
        assertNull(savedMain.getParentSection());

        assertEquals("Preparation", savedPreparation.getName());
        assertEquals(savedMain, savedPreparation.getParentSection());

        assertEquals("Finishing", savedFinishing.getName());
        assertEquals(savedPreparation, savedFinishing.getParentSection());

        ArgumentCaptor<RecipeIngredient> stepCaptor =
                ArgumentCaptor.forClass(RecipeIngredient.class);

        verify(recipeIngredientRepository).save(stepCaptor.capture());

        RecipeIngredient savedIngredient = stepCaptor.getValue();

        assertEquals(1L, savedIngredient.getIngredient().getId());
        assertEquals(savedFinishing, savedIngredient.getSection());

    }

    @Test
    void shouldAllowRecipeWithIngredientOnlyInDeeplyNestedIngredientSection() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = createRecipe();

        UpdateRecipeRequest request = updateValidRequest();

        request.setIngredients(List.of());
        request.setSteps(List.of(createStepRequest("Cook the meal.")));

        CreateRecipeIngredientSectionRequest mainSection = new CreateRecipeIngredientSectionRequest();
        mainSection.setName("Main");

        CreateRecipeIngredientSectionRequest preparationSection = new CreateRecipeIngredientSectionRequest();
        preparationSection.setName("Preparation");

        CreateRecipeIngredientSectionRequest sauceSection = new CreateRecipeIngredientSectionRequest();
        sauceSection.setName("Sauce");
        sauceSection.setIngredients(List.of(createIngredientRequest()));

        preparationSection.setSections(List.of(sauceSection));
        mainSection.setSections(List.of(preparationSection));

        request.setIngredientSections(List.of(mainSection));

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(recipe));

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(createIngredient()));

        when(recipeIngredientSectionRepository.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(recipeIngredientRepository.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        assertDoesNotThrow(() -> recipeService.updateRecipe(1L, request));

        verify(recipeIngredientRepository).save(any(RecipeIngredient.class));

    }

    @Test
    void shouldAllowUniversalRecipeCategory() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        RecipeCategory category = RecipeCategory.builder()
                .id(1L)
                .name("Dinner")
                .user(null)
                .build();

        when(recipeCategoryRepository.findById(1L))
                .thenReturn(Optional.of(category));

        Ingredient ingredient = Ingredient.builder()
                .id(1L)
                .name("Egg")
                .build();

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(ingredient));

        CreateRecipeCategoryRequest categoryRequest = new CreateRecipeCategoryRequest();
        categoryRequest.setRecipeCategoryId(1L);

        CreateRecipeRequest request = createValidRequest();
        request.setCategories(List.of(categoryRequest));

        CreateRecipeIngredientRequest ingredientRequest = createIngredientRequest();
        request.setIngredients(List.of(ingredientRequest));

        CreateRecipeStepRequest stepRequest = createStepRequest();
        request.setSteps(List.of(stepRequest));

        when(recipeRepository.save(any(Recipe.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        recipeService.createRecipe(request);

        verify(recipeCategoryAssignmentRepository)
                .saveAll(anyList());

    }

    @Test
    void shouldRejectRecipeCategoryBelongingToAnotherUser() {

        User user = createUser();

        User otherUser = User.builder()
                .id(2L)
                .username("other-user")
                .build();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        RecipeCategory category = RecipeCategory.builder()
                .id(1L)
                .name("BBQ")
                .user(otherUser)
                .build();

        when(recipeCategoryRepository.findById(1L))
                .thenReturn(Optional.of(category));

        Ingredient ingredient = Ingredient.builder()
                .id(1L)
                .name("Egg")
                .build();

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(ingredient));

        CreateRecipeCategoryRequest categoryRequest = new CreateRecipeCategoryRequest();
        categoryRequest.setRecipeCategoryId(1L);

        CreateRecipeRequest request = createValidRequest();
        request.setCategories(List.of(categoryRequest));

        CreateRecipeIngredientRequest ingredientRequest = createIngredientRequest();
        request.setIngredients(List.of(ingredientRequest));

        CreateRecipeStepRequest stepRequest = createStepRequest();
        request.setSteps(List.of(stepRequest));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> recipeService.createRecipe(request)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());

        verify(recipeCategoryAssignmentRepository, never())
                .saveAll(anyList());

        verify(recipeRepository, never()).save(any(Recipe.class));

    }

    @Test
    void shouldRejecteRecipeCategoryBelongingToAnotherUserWhenUpdatingRecipe() {

        User user = createUser();

        User otherUser = User.builder()
                .id(2L)
                .username("other-user")
                .build();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = createRecipe();

        Ingredient ingredient = createIngredient();

        CreateRecipeStepRequest step = new CreateRecipeStepRequest();
        step.setInstruction("Crack the eggs into a bowl.");

        UpdateRecipeRequest request = updateValidRequest();
        request.setIngredients(List.of(createIngredientRequest(1L, "4", Unit.EACH)));
        request.setSteps(List.of(step));

        CreateRecipeCategoryRequest categoryRequest = new CreateRecipeCategoryRequest();
        categoryRequest.setRecipeCategoryId(2L);

        request.setCategories(List.of(categoryRequest));

        RecipeCategory category = RecipeCategory.builder()
                .id(2L)
                .name("BBQ")
                .user(otherUser)
                .build();

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(recipe));

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(ingredient));

        when(recipeCategoryRepository.findById(2L))
                .thenReturn(Optional.of(category));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> recipeService.updateRecipe(1L, request)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());

        verify(recipeCategoryAssignmentRepository, never())
                .save(any(RecipeCategoryAssignment.class));

        verify(recipeRepository, never()).save(any(Recipe.class));

    }

    @Test
    void shouldAllowRecipeCategoryBelongingToCurrentUserWhenUpdatingRecipe() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = createRecipe();

        Ingredient ingredient = createIngredient();

        CreateRecipeStepRequest step = new CreateRecipeStepRequest();
        step.setInstruction("Crack the eggs into a bowl.");

        UpdateRecipeRequest request = updateValidRequest();
        request.setIngredients(List.of(createIngredientRequest(1L, "4", Unit.EACH)));
        request.setSteps(List.of(step));

        CreateRecipeCategoryRequest categoryRequest = new CreateRecipeCategoryRequest();
        categoryRequest.setRecipeCategoryId(2L);

        request.setCategories(List.of(categoryRequest));

        RecipeCategory category = RecipeCategory.builder()
                .id(2L)
                .name("Breakfast")
                .user(user)
                .build();

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(recipe));

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(ingredient));

        when(recipeCategoryRepository.findById(2L))
                .thenReturn(Optional.of(category));

        when(recipeCategoryAssignmentRepository.save(any(RecipeCategoryAssignment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        recipeService.updateRecipe(1L, request);

        verify(recipeCategoryAssignmentRepository)
                .save(any(RecipeCategoryAssignment.class));

        verify(recipeRepository).save(any(Recipe.class));

    }

    @Test
    void shouldAllowUniversalRecipeCategoryWhenUpdatingRecipe() {

        User user = createUser();

        when(userRepository.findByUsername("development-user"))
                .thenReturn(Optional.of(user));

        Recipe recipe = createRecipe();

        Ingredient ingredient = createIngredient();

        CreateRecipeStepRequest step = new CreateRecipeStepRequest();
        step.setInstruction("Crack the eggs into a bowl.");

        UpdateRecipeRequest request = updateValidRequest();
        request.setIngredients(List.of(createIngredientRequest(1L, "4", Unit.EACH)));
        request.setSteps(List.of(step));

        CreateRecipeCategoryRequest categoryRequest = new CreateRecipeCategoryRequest();
        categoryRequest.setRecipeCategoryId(2L);

        request.setCategories(List.of(categoryRequest));

        RecipeCategory category = RecipeCategory.builder()
                .id(2L)
                .name("Breakfast")
                .user(null)
                .build();

        when(recipeRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(recipe));

        when(ingredientRepository.findByIdAndUserId(1L, user.getId()))
                .thenReturn(Optional.of(ingredient));

        when(recipeCategoryRepository.findById(2L))
                .thenReturn(Optional.of(category));

        when(recipeCategoryAssignmentRepository.save(any(RecipeCategoryAssignment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        recipeService.updateRecipe(1L, request);

        verify(recipeCategoryAssignmentRepository)
                .save(any(RecipeCategoryAssignment.class));

        verify(recipeRepository).save(any(Recipe.class));

    }

    private CreateRecipeRequest createValidRequest() {

        CreateRecipeRequest request = new CreateRecipeRequest();

        request.setName("Scrambled Eggs");
        request.setPrepMinutes(2);
        request.setCookMinutes(5);
        request.setServings(2);
        request.setDifficulty(Difficulty.EASY);

        return request;

    }

    private UpdateRecipeRequest updateValidRequest() {

        UpdateRecipeRequest request = new UpdateRecipeRequest();

        request.setName("Scrambled Eggs");
        request.setPrepMinutes(2);
        request.setCookMinutes(5);
        request.setServings(2);
        request.setDifficulty(Difficulty.EASY);

        return request;

    }

    private Ingredient createIngredient() {

        return Ingredient.builder()
                .id(1L)
                .name("Eggs")
                .defaultUnit(Unit.EACH)
                .build();

    }

    private RecipeCategory createCategory() {

        return RecipeCategory.builder()
                .id(1L)
                .name("Breakfast")
                .build();

    }

    private CreateRecipeIngredientRequest createIngredientRequest() {

        CreateRecipeIngredientRequest request = new CreateRecipeIngredientRequest();
        request.setIngredientId(1L);
        request.setQuantity(new BigDecimal("4"));
        request.setUnit(Unit.EACH);
        request.setOptional(false);

        return request;

    }

    private CreateRecipeStepRequest createStepRequest() {

        CreateRecipeStepRequest request = new CreateRecipeStepRequest();
        request.setInstruction("Whisk eggs.");

        return request;

    }

    private CreateRecipeCategoryRequest createCategoryRequest() {

        CreateRecipeCategoryRequest request = new CreateRecipeCategoryRequest();
        request.setRecipeCategoryId(1L);

        return request;
    }

    private void mockSaveRepositories() {

        when(recipeIngredientRepository.saveAll(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(recipeStepRepository.saveAll(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

    }

    private void mockSaveIngredientSectionRepository() {

        when(recipeIngredientSectionRepository.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

    }

    private void mockSaveInstructionSectionRepository() {

        when(recipeInstructionSectionRepository.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

    }

    private void mockCategoryRepositorySave() {

        when(recipeCategoryAssignmentRepository.saveAll(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

    }

    private CreateRecipeIngredientRequest createIngredientRequest(
            Long ingredientId, String quantity, Unit unit
    ) {

        CreateRecipeIngredientRequest request = new CreateRecipeIngredientRequest();
        request.setIngredientId(ingredientId);
        request.setQuantity(new BigDecimal(quantity));
        request.setUnit(unit);
        request.setOptional(false);

        return request;

    }

    private CreateRecipeStepRequest createStepRequest(
            String instruction
    ) {

        CreateRecipeStepRequest request = new CreateRecipeStepRequest();
        request.setInstruction(instruction);

        return request;

    }

    private CreateRecipeCategoryRequest createCategoryRequest(
            Long categoryId
    ) {

        CreateRecipeCategoryRequest request = new CreateRecipeCategoryRequest();
        request.setRecipeCategoryId(categoryId);

        return request;

    }

    private Recipe createRecipe(CreateRecipeRequest request,
                                boolean withCategories,
                                boolean withIngredientSections,
                                boolean withInstructionSections) {

        when(recipeRepository.save(any(Recipe.class)))
                .thenAnswer(invocation -> {
                    Recipe recipe = invocation.getArgument(0);
                    recipe.setId(1L);
                    return recipe;
                });

        mockSaveRepositories();

        if (withCategories) {

            mockCategoryRepositorySave();

        }

        if (withIngredientSections) {

            mockSaveIngredientSectionRepository();

        }

        if (withInstructionSections) {

            mockSaveInstructionSectionRepository();
        }

        return recipeService.createRecipe(request);

    }

    private Recipe createRecipe() {

        return Recipe.builder()
                .id(1L)
                .name("Scrambled Eggs")
                .prepMinutes(2)
                .cookMinutes(5)
                .servings(2)
                .difficulty(Difficulty.EASY)
                .build();

    }

    private List<RecipeIngredient> captureSavedIngredients() {

        ArgumentCaptor<Iterable<RecipeIngredient>> ingredientCaptor =
                ArgumentCaptor.forClass(Iterable.class);

        verify(recipeIngredientRepository).saveAll(ingredientCaptor.capture());

        List<RecipeIngredient> list = new ArrayList<>();
        ingredientCaptor.getValue().forEach(list::add);

        return list;

    }

    private List<RecipeStep> captureSavedSteps() {

        ArgumentCaptor<Iterable<RecipeStep>> stepCaptor =
                ArgumentCaptor.forClass(Iterable.class);

        verify(recipeStepRepository).saveAll(stepCaptor.capture());

        List<RecipeStep> list = new ArrayList<>();
        stepCaptor.getValue().forEach(list::add);

        return list;

    }

    private List<RecipeCategoryAssignment> captureSavedCategories() {

        ArgumentCaptor<Iterable<RecipeCategoryAssignment>> categoryCaptor =
                ArgumentCaptor.forClass(Iterable.class);

        verify(recipeCategoryAssignmentRepository).saveAll(categoryCaptor.capture());

        List<RecipeCategoryAssignment> list = new ArrayList<>();
        categoryCaptor.getValue().forEach(list::add);

        return list;

    }

    private User createUser() {

        return User.builder()
                .id(1L)
                .username("development-user")
                .build();

    }

}
