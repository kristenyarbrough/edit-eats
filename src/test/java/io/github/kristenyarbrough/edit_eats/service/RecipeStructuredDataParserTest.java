package io.github.kristenyarbrough.edit_eats.service;

import io.github.kristenyarbrough.edit_eats.domain.Unit;
import io.github.kristenyarbrough.edit_eats.dto.imported.*;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class RecipeStructuredDataParserTest {

    private final RecipeStructuredDataParser parser =
            new RecipeStructuredDataParser(
                    JsonMapper.builder().build(),
                    new IngredientParser()
            );

    @Test
    void shouldParseRecipeFromSchemaOrgJsonLd() {

        String json = """
                {
                    "@context": "https://schema.org",
                    "@type": "Recipe",
                    "name": "Chicken Curry",
                    "image": "https://example.com/chicken-curry.jpg",
                    "prepTime": "PT15M",
                    "cookTime": "PT30M",
                    "recipeYield": "4 servings",
                    "recipeIngredient": [
                        "500 g chicken breast",
                        "1 onion",
                        "400 ml coconut milk"
                    ],
                    "recipeInstructions": [
                        {
                            "@type": "HowToStep",
                            "text": "Cut the chicken into pieces."
                        },
                        {
                            "@type": "HowToStep",
                            "text": "Cook the onion until softened."
                        },
                        {
                            "@type": "HowToStep",
                            "text": "Add the chicken and coconut milk."
                        }
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertEquals("Chicken Curry", result.getName());
        assertEquals(15, result.getPrepMinutes());
        assertEquals(30, result.getCookMinutes());
        assertEquals(45, result.getTotalMinutes());
        assertEquals(4, result.getServings());
        assertEquals("https://example.com/chicken-curry.jpg", result.getImageUrl());

        assertEquals(3, result.getIngredients().size());
        assertEquals("chicken breast", result.getIngredients().get(0).getName());
        assertEquals(new BigDecimal("500"), result.getIngredients().get(0).getQuantity());
        assertEquals(Unit.G, result.getIngredients().get(0).getUnit());
        assertEquals("onion", result.getIngredients().get(1).getName());
        assertEquals(new BigDecimal("1"), result.getIngredients().get(1).getQuantity());
        assertNull(result.getIngredients().get(1).getUnit());
        assertEquals("coconut milk", result.getIngredients().get(2).getName());
        assertEquals(new BigDecimal("400"), result.getIngredients().get(2).getQuantity());
        assertEquals(Unit.ML, result.getIngredients().get(2).getUnit());

        assertEquals(3, result.getSteps().size());
        assertEquals("Cut the chicken into pieces.", result.getSteps().get(0).getInstruction());
        assertEquals("Cook the onion until softened.", result.getSteps().get(1).getInstruction());
        assertEquals("Add the chicken and coconut milk.", result.getSteps().get(2).getInstruction());

    }

    @Test
    void shouldParseHourAndMinuteDurations() {

        String json = """
            {
                "@type": "Recipe",
                "name": "Slow Cooked Beef",
                "prepTime": "PT1H15M",
                "cookTime": "PT2H30M"
            }
            """;

        ImportedRecipe result = parser.parse(json);

        assertEquals(75, result.getPrepMinutes());
        assertEquals(150, result.getCookMinutes());

    }

    @Test
    void shouldParseTextRecipeInstructions() {

        String json = """
            {
                "@type": "Recipe",
                "name": "Simple Cake",
                "recipeInstructions": "Mix the ingredients. Bake for 30 minutes."
            }
            """;

        ImportedRecipe result = parser.parse(json);

        assertEquals(1, result.getSteps().size());
        assertEquals(
                "Mix the ingredients. Bake for 30 minutes.",
                result.getSteps().get(0).getInstruction()
        );

    }

    @Test
    void shouldParseImageArray() {

        String json = """
            {
                "@type": "Recipe",
                "name": "Chicken Curry",
                "image": [
                    "https://example.com/chicken-curry.jpg"
                ]
            }
            """;

        ImportedRecipe result = parser.parse(json);

        assertEquals(
                "https://example.com/chicken-curry.jpg",
                result.getImageUrl()
        );

    }

    @Test
    void shouldParseImageObject() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Chicken Curry",
                    "image": {
                        "@type": "ImageObject",
                        "url": "https://example.com/chicken-curry.jpg"
                    }
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertEquals(
                "https://example.com/chicken-curry.jpg",
                result.getImageUrl()
        );

    }

    @Test
    void shouldFindRecipeInsideGraph() {

        String json = """
                {
                    "@context": "https://schema.org",
                    "@graph": [
                        {
                            "@type": "WebSite",
                            "name": "Example Recipes"
                        },
                        {
                            "@type": "BreadcrumbList",
                            "itemListElement": []
                        },
                        {
                            "@type": "Recipe",
                            "name": "Chicken Curry",
                            "prepTime": "PT15M",
                            "cookTime": "PT30M",
                            "recipeYield": "4 servings",
                            "recipeIngredient": [
                                "500 g chicken breast",
                                "1 onion"
                            ]
                        }
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertEquals("Chicken Curry", result.getName());
        assertEquals(15, result.getPrepMinutes());
        assertEquals(30, result.getCookMinutes());
        assertEquals(45, result.getTotalMinutes());
        assertEquals(4, result.getServings());
        assertEquals(2, result.getIngredients().size());

    }

    @Test
    void shouldFindRecipeWhenTypeIsArray() {

        String json = """
                {
                    "@context": "https://schema.org",
                    "@type": ["Recipe", "NewsArticle"],
                    "name": "Chicken Curry",
                    "prepTime": "PT15M",
                    "cookTime": "PT30M",
                    "recipeIngredient": [
                        "500 g chicken breast"
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertEquals("Chicken Curry", result.getName());
        assertEquals(15, result.getPrepMinutes());
        assertEquals(30, result.getCookMinutes());

    }

    @Test
    void shouldRejectStructuredDataWithoutRecipe() {

        String json = """
                {
                    "@context": "https://schema.org",
                    "@type": "WebSite",
                    "name": "Example Recipes"
                }
                """;

        IllegalArgumentException exception =
                org.junit.jupiter.api.Assertions.assertThrows(
                        IllegalArgumentException.class,
                        () -> parser.parse(json)
                );

        assertEquals("Unable to parse recipe structured data",
                exception.getMessage());

    }

    @Test
    void shouldUseSuppliedTotalTime() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Slow Cooked Beef",
                    "prepTime": "PT15M",
                    "cookTime": "PT2H",
                    "totalTime": "PT3H30M"
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertEquals(15, result.getPrepMinutes());
        assertEquals(120, result.getCookMinutes());
        assertEquals(210, result.getTotalMinutes());

    }

    @Test
    void shouldParseHowToSectionInstructions() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Chicken Curry",
                    "recipeInstructions":[
                        {
                            "@type": "HowToSection",
                            "name": "Prepare the chicken",
                            "itemListElement": [
                                {
                                    "@type": "HowToStep",
                                    "text": "Cut the chicken into pieces."
                                },
                                {
                                    "@type": "HowToStep",
                                    "text": "Season the chicken."
                                }
                            ]
                        },
                        {
                            "@type": "HowToStep",
                            "text": "Cook the chicken until golden."
                        }
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertEquals(3, result.getSteps().size());
        assertEquals("Cut the chicken into pieces.",
                result.getSteps().get(0).getInstruction());
        assertEquals("Season the chicken.",
                result.getSteps().get(1).getInstruction());
        assertEquals("Cook the chicken until golden.",
                result.getSteps().get(2).getInstruction());
        assertEquals(1, result.getSteps().get(0).getStepNumber());
        assertEquals(2, result.getSteps().get(1).getStepNumber());
        assertEquals(3, result.getSteps().get(2).getStepNumber());

    }

    @Test
    void shouldParseNestedHowToSection() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Chicken Curry",
                    "recipeInstructions": [
                        {
                            "@type": "HowToSection",
                            "name": "Prepare",
                            "itemListElement": [
                                {
                                    "@type": "HowToSection",
                                    "name": "Chicken",
                                    "itemListElement": [
                                        {
                                            "@type": "HowToStep",
                                            "text": "Cut the chicken into pieces."
                                        },
                                        {
                                            "@type": "HowToStep",
                                            "text": "Season the chicken."
                                        }
                                    ]
                                },
                                {
                                    "@type": "HowToSection",
                                    "name": "Sauce",
                                    "itemListElement": [
                                        {
                                            "@type": "HowToStep",
                                            "text": "Heat the pan."
                                        },
                                        {
                                            "@type": "HowToStep",
                                            "text": "Add the sauce."
                                        }
                                    ]
                                }
                            ]
                        }
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertEquals(4, result.getSteps().size());
        assertEquals("Cut the chicken into pieces.", result.getSteps().get(0).getInstruction());
        assertEquals("Season the chicken.", result.getSteps().get(1).getInstruction());
        assertEquals("Heat the pan.", result.getSteps().get(2).getInstruction());
        assertEquals("Add the sauce.", result.getSteps().get(3).getInstruction());

    }

    @Test
    void shouldPreserveHowToSectionName() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Chicken Pasta",
                    "recipeInstructions": [
                        {
                            "@type": "HowToSection",
                            "name": "Prepare the Chicken",
                            "itemListElement": [
                                {
                                    "@type": "HowToStep",
                                    "text": "Cut the chicken into pieces."
                                },
                                {
                                    "@type": "HowToStep",
                                    "text": "Cook the chicken until golden."
                                }
                            ]
                        }
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertNotNull(result);
        assertNotNull(result.getInstructionSections());
        assertEquals(1, result.getInstructionSections().size());

        ImportedInstructionSection section = result.getInstructionSections().get(0);

        assertEquals("Prepare the Chicken", section.getName());

        assertNotNull(section.getSteps());
        assertEquals(2, section.getSteps().size());
        assertEquals("Cut the chicken into pieces.", section.getSteps().get(0).getInstruction());
        assertEquals("Cook the chicken until golden.", section.getSteps().get(1).getInstruction());

    }

    @Test
    void shouldParseInstructionSections() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Chicken Curry",
                    "recipeInstructions": [
                        {
                            "@type": "HowToSection",
                            "name": "Prepare the chicken",
                            "itemListElement": [
                                {
                                    "@type": "HowToStep",
                                    "text": "Cut the chicken into pieces."
                                },
                                {
                                    "@type": "HowToStep",
                                    "text": "Season the chicken."
                                }
                            ]
                        },
                        {
                            "@type": "HowToSection",
                            "name": "Make the sauce",
                            "itemListElement": [
                                {
                                    "@type": "HowToStep",
                                    "text": "Heat the pan."
                                },
                                {
                                    "@type": "HowToStep",
                                    "text": "Add the sauce."
                                }
                            ]
                        }
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertEquals(2, result.getInstructionSections().size());

        ImportedInstructionSection prepareSection = result.getInstructionSections().get(0);

        assertEquals("Prepare the chicken", prepareSection.getName());
        assertEquals(2, prepareSection.getSteps().size());
        assertEquals("Cut the chicken into pieces.", prepareSection.getSteps().get(0).getInstruction());
        assertEquals("Season the chicken.", prepareSection.getSteps().get(1).getInstruction());

        ImportedInstructionSection sauceSection = result.getInstructionSections().get(1);

        assertEquals("Make the sauce", sauceSection.getName());
        assertEquals(2, sauceSection.getSteps().size());
        assertEquals("Heat the pan.", sauceSection.getSteps().get(0).getInstruction());
        assertEquals("Add the sauce.", sauceSection.getSteps().get(1).getInstruction());

    }

    @Test
    void shouldPreserveNestedHowToSections() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Chicken Curry",
                    "recipeInstructions": [
                        {
                            "@type": "HowToSection",
                            "name": "Prepare",
                            "itemListElement": [
                                {
                                    "@type": "HowToSection",
                                    "name": "Chicken",
                                    "itemListElement": [
                                        {
                                            "@type": "HowToStep",
                                            "text": "Cut the chicken into pieces."
                                        },
                                        {
                                            "@type": "HowToStep",
                                            "text": "Season the chicken."
                                        }
                                    ]
                                },
                                {
                                    "@type": "HowToSection",
                                    "name": "Sauce",
                                    "itemListElement": [
                                        {
                                            "@type": "HowToStep",
                                            "text": "Heat the pan."
                                        },
                                        {
                                            "@type": "HowToStep",
                                            "text": "Add the sauce."
                                        }
                                    ]
                                }
                            ]
                        }
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertNotNull(result);
        assertNotNull(result.getInstructionSections());
        assertEquals(1, result.getInstructionSections().size());

        ImportedInstructionSection prepare = result.getInstructionSections().get(0);

        assertEquals("Prepare", prepare.getName());
        assertNotNull(prepare.getSections());
        assertEquals(2, prepare.getSections().size());

        ImportedInstructionSection chicken = prepare.getSections().get(0);

        assertEquals("Chicken", chicken.getName());
        assertEquals(2, chicken.getSteps().size());
        assertEquals("Cut the chicken into pieces.", chicken.getSteps().get(0).getInstruction());
        assertEquals("Season the chicken.", chicken.getSteps().get(1).getInstruction());

        ImportedInstructionSection sauce = prepare.getSections().get(1);
        assertEquals(2, sauce.getSteps().size());
        assertEquals("Heat the pan.", sauce.getSteps().get(0).getInstruction());
        assertEquals("Add the sauce.", sauce.getSteps().get(1).getInstruction());

    }

    @Test
    void shouldPreserveStepsAndNestedSectionsInSameSection() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Chicken Curry",
                    "recipeInstructions": [
                        {
                            "@type": "HowToSection",
                            "name": "Prepare the curry",
                            "itemListElement": [
                                {
                                    "@type": "HowToStep",
                                    "text": "Heat the oil."
                                },
                                {
                                    "@type": "HowToSection",
                                    "name": "Prepare the chicken",
                                    "itemListElement": [
                                        {
                                            "@type": "HowToStep",
                                            "text": "Cut the chicken into pieces." 
                                        },
                                        {
                                            "@type": "HowToStep",
                                            "text": "Season the chicken."
                                        }
                                    ]
                                },
                                {
                                    "@type": "HowToStep",
                                    "text": "Add the chicken to the pan."
                                }
                            ]
                        }
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertEquals(1, result.getInstructionSections().size());

        ImportedInstructionSection section = result.getInstructionSections().get(0);

        assertEquals("Prepare the curry", section.getName());
        assertEquals(2, section.getSteps().size());
        assertEquals("Heat the oil.", section.getSteps().get(0).getInstruction());
        assertEquals("Add the chicken to the pan.",
                section.getSteps().get(1).getInstruction());
        assertEquals(1, section.getSections().size());

        ImportedInstructionSection chickenSection = section.getSections().get(0);

        assertEquals("Prepare the chicken", chickenSection.getName());
        assertEquals(2, chickenSection.getSteps().size());
        assertEquals("Cut the chicken into pieces.",
                chickenSection.getSteps().get(0).getInstruction());
        assertEquals("Season the chicken.",
                chickenSection.getSteps().get(1).getInstruction());

    }

    @Test
    void shouldParseFlatInstructionSteps() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Chicken Curry",
                    "recipeInstructions": [
                        {
                            "@type": "HowToStep",
                            "text": "Cut the chicken into pieces."
                        },
                        {
                            "@type": "HowToStep",
                            "text": "Season the chicken."
                        },
                        {
                            "@type": "HowToStep",
                            "text": "Heat the pan."
                        }
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertNotNull(result);
        assertNotNull(result.getSteps());
        assertEquals(3, result.getSteps().size());
        assertEquals("Cut the chicken into pieces.",
                result.getSteps().get(0).getInstruction());
        assertEquals("Season the chicken.",
                result.getSteps().get(1).getInstruction());
        assertEquals("Heat the pan.",
                result.getSteps().get(2).getInstruction());

    }

    @Test
    void shouldParseTextIngredients() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Chicken Curry",
                    "recipeIngredient": [
                        "500g chicken breast",
                        "1 onion",
                        "2 cloves garlic",
                        "1 tablespoon curry powder"
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertNotNull(result);
        assertNotNull(result.getIngredients());
        assertEquals(4, result.getIngredients().size());
        assertEquals("chicken breast", result.getIngredients().get(0).getName());
        assertEquals(new BigDecimal("500"), result.getIngredients().get(0).getQuantity());
        assertEquals(Unit.G, result.getIngredients().get(0).getUnit());
        assertEquals("onion", result.getIngredients().get(1).getName());
        assertEquals(new BigDecimal("1"), result.getIngredients().get(1).getQuantity());
        assertNull(result.getIngredients().get(1).getUnit());
        assertEquals("garlic", result.getIngredients().get(2).getName());
        assertEquals(new BigDecimal("2"), result.getIngredients().get(2).getQuantity());
        assertEquals(Unit.CLOVE, result.getIngredients().get(2).getUnit());
        assertEquals("curry powder", result.getIngredients().get(3).getName());
        assertEquals(new BigDecimal("1"), result.getIngredients().get(3).getQuantity());
        assertEquals(Unit.TBSP, result.getIngredients().get(3).getUnit());

    }

    @Test
    void shouldParseStructuredIngredients() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Chicken Curry",
                    "recipeIngredient": [
                        {
                            "@type": "PropertyValue",
                            "value": "500",
                            "name": "chicken"
                        },
                        {
                            "@type": "PropertyValue",
                            "value": "2",
                            "name": "onion"
                        }
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertNotNull(result);
        assertNotNull(result.getIngredients());
        assertEquals(2, result.getIngredients().size());
        assertEquals("chicken", result.getIngredients().get(0).getName());
        assertEquals("onion", result.getIngredients().get(1).getName());

    }

    @Test
    void shouldParseMixedTextAndStructuredIngredients() {

        String json  = """
                {
                    "@type": "Recipe",
                    "name": "Chicken Curry",
                    "recipeIngredient": [
                        "500g chicken breast",
                        {
                            "@type": "PropertyValue",
                            "name": "coconut milk",
                            "value": "400ml"
                        },
                        "2 cloves garlic"
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertNotNull(result);
        assertNotNull(result.getIngredients());
        assertEquals(3, result.getIngredients().size());
        assertEquals("chicken breast", result.getIngredients().get(0).getName());
        assertEquals(new BigDecimal("500"), result.getIngredients().get(0).getQuantity());
        assertEquals(Unit.G, result.getIngredients().get(0).getUnit());
        assertEquals("coconut milk", result.getIngredients().get(1).getName());
        assertEquals("garlic", result.getIngredients().get(2).getName());
        assertEquals(new BigDecimal("2"), result.getIngredients().get(2).getQuantity());
        assertEquals(Unit.CLOVE, result.getIngredients().get(2).getUnit());

    }

    @Test
    void shouldParseStructuredIngredientFields() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Chicken Curry",
                    "recipeIngredient": [
                        {
                            "@type": "PropertyValue",
                            "name": "chicken",
                            "value": "500",
                            "unitCode": "GRM"
                        }
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertEquals(1, result.getIngredients().size());

        ImportedIngredient ingredient = result.getIngredients().get(0);
        assertEquals("chicken", ingredient.getName());
        assertEquals(new BigDecimal("500"), ingredient.getQuantity());
        assertEquals(Unit.G, ingredient.getUnit());

    }

    @Test
    void shouldParseIngredientSections() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Chicken Curry",
                    "recipeIngredient": [
                        {
                            "@type": "ItemList",
                            "name": "For the chicken",
                            "itemListElement": [
                                {
                                    "@type": "PropertyValue",
                                    "name": "chicken",
                                    "value": "500",
                                    "unitCode": "GRM"
                                },
                                {
                                    "@type": "PropertyValue",
                                    "name": "salt",
                                    "value": "1",
                                    "unitCode": "TSP"
                                }
                            ]
                        },
                        {
                            "@type": "ItemList",
                            "name": "For the sauce",
                            "itemListElement": [
                                {
                                    "@type": "PropertyValue",
                                    "name": "coconut milk",
                                    "value": "400",
                                    "unitCode": "MLT"
                                }
                            ]
                        }
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertNotNull(result);
        assertEquals(2, result.getIngredientSections().size());

        ImportedIngredientSection chicken = result.getIngredientSections().get(0);

        assertEquals("For the chicken", chicken.getName());
        assertEquals(2, chicken.getIngredients().size());
        assertEquals("chicken", chicken.getIngredients().get(0).getName());
        assertEquals(new BigDecimal("500"), chicken.getIngredients().get(0).getQuantity());
        assertEquals(Unit.G, chicken.getIngredients().get(0).getUnit());

        ImportedIngredientSection sauce = result.getIngredientSections().get(1);

        assertEquals("For the sauce", sauce.getName());
        assertEquals(1, sauce.getIngredients().size());
        assertEquals("coconut milk", sauce.getIngredients().get(0).getName());

    }

    @Test
    void shouldParseStructuredIngredientFromText() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Chicken Curry",
                    "recipeIngredient": [
                        "500g chicken breast"
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertEquals(1, result.getIngredients().size());

        ImportedIngredient ingredient = result.getIngredients().get(0);

        assertEquals("chicken breast", ingredient.getName());
        assertEquals(new BigDecimal("500"), ingredient.getQuantity());
        assertEquals(Unit.G, ingredient.getUnit());

    }

    @Test
    void shouldParseCommonTextIngredientFormats() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Test Recipe",
                    "recipeIngredient": [
                        "500g chicken breast",
                        "2 tbsp olive oil",
                        "1.5 cups flour",
                        "3 cloves garlic"
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertEquals(4, result.getIngredients().size());

        ImportedIngredient chicken = result.getIngredients().get(0);
        assertEquals("chicken breast", chicken.getName());
        assertEquals(new BigDecimal("500"), chicken.getQuantity());
        assertEquals(Unit.G, chicken.getUnit());

        ImportedIngredient oil = result.getIngredients().get(1);
        assertEquals("olive oil", oil.getName());
        assertEquals(new BigDecimal("2"), oil.getQuantity());
        assertEquals(Unit.TBSP, oil.getUnit());

        ImportedIngredient flour = result.getIngredients().get(2);
        assertEquals("flour", flour.getName());
        assertEquals(new BigDecimal("1.5"), flour.getQuantity());
        assertEquals(Unit.CUP, flour.getUnit());

        ImportedIngredient garlic = result.getIngredients().get(3);
        assertEquals("garlic", garlic.getName());
        assertEquals(new BigDecimal("3"), garlic.getQuantity());
        assertEquals(Unit.CLOVE, garlic.getUnit());

    }

    @Test
    void shouldParseMixedTextIngredientFormats() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Pancakes",
                    "recipeIngredient": [
                        "1.5 cups flour",
                        "2 eggs",
                        "250 ml milk",
                        "1 tablespoon sugar"
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertEquals(4, result.getIngredients().size());

        assertEquals("flour", result.getIngredients().get(0).getName());
        assertEquals(new BigDecimal("1.5"), result.getIngredients().get(0).getQuantity());
        assertEquals(Unit.CUP, result.getIngredients().get(0).getUnit());

        assertEquals("eggs", result.getIngredients().get(1).getName());
        assertEquals(new BigDecimal("2"), result.getIngredients().get(1).getQuantity());
        assertNull(result.getIngredients().get(1).getUnit());

        assertEquals("milk", result.getIngredients().get(2).getName());
        assertEquals(new BigDecimal("250"), result.getIngredients().get(2).getQuantity());
        assertEquals(Unit.ML, result.getIngredients().get(2).getUnit());

        assertEquals("sugar", result.getIngredients().get(3).getName());
        assertEquals(new BigDecimal("1"), result.getIngredients().get(3).getQuantity());
        assertEquals(Unit.TBSP, result.getIngredients().get(3).getUnit());

    }

    @Test
    void shouldParseRecipeStructuredData() {

        String json = """
                {
                    "@context": "https://schema.org",
                    "@type": "Recipe",
                    "name": "Chicken Curry",
                    "image": "https://example.com/chicken-curry.jpg",
                    "prepTime": "PT15M",
                    "cookTime": "PT30M",
                    "recipeYield": "4 servings",
                    "recipeIngredient": [
                        "500 g chicken breast",
                        "1 onion",
                        "2 tsp curry powder"
                    ],
                    "recipeInstructions": [
                        {
                            "@type": "HowToStep",
                            "text": "Cut the chicken into pieces."
                        },
                        {
                            "@type": "HowToStep",
                            "text": "Cook the onion until softened."
                        }
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertEquals("Chicken Curry", result.getName());
        assertEquals("https://example.com/chicken-curry.jpg", result.getImageUrl());
        assertEquals(15, result.getPrepMinutes());
        assertEquals(30, result.getCookMinutes());
        assertEquals(4, result.getServings());

        assertEquals(3, result.getIngredients().size());
        assertEquals("chicken breast", result.getIngredients().get(0).getName());
        assertEquals(new BigDecimal("500"), result.getIngredients().get(0).getQuantity());
        assertEquals(Unit.G, result.getIngredients().get(0).getUnit());

        assertEquals(2, result.getSteps().size());
        assertEquals("Cut the chicken into pieces.",
                result.getSteps().get(0).getInstruction());

    }

    @Test
    void shouldParseMixedIngredientFormats() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Chicken Curry",
                    "recipeIngredient": [
                        "2 tbsp olive oil",
                        {
                            "@type": "PropertyValue",
                            "name": "chicken",
                            "value": "500",
                            "unitCode": "GRM"
                        },
                        {
                            "@type": "ItemList",
                            "name": "For the sauce",
                            "itemListElement": [
                                {
                                    "@type": "PropertyValue",
                                    "name": "coconut milk",
                                    "value": "400",
                                    "unitCode": "MLT"
                                }
                            ]
                        }
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertNotNull(result);

        // Unsectioned ingredients
        assertEquals(2, result.getIngredients().size());

        assertEquals("olive oil", result.getIngredients().get(0).getName());
        assertEquals(new BigDecimal("2"), result.getIngredients().get(0).getQuantity());
        assertEquals(Unit.TBSP, result.getIngredients().get(0).getUnit());

        assertEquals("chicken", result.getIngredients().get(1).getName());
        assertEquals(new BigDecimal("500"), result.getIngredients().get(1).getQuantity());
        assertEquals(Unit.G, result.getIngredients().get(1).getUnit());

        // Sectioned ingredients
        assertEquals(1, result.getIngredientSections().size());

        ImportedIngredientSection sauce = result.getIngredientSections().get(0);

        assertEquals("For the sauce", sauce.getName());
        assertEquals(1, sauce.getIngredients().size());
        assertEquals("coconut milk", sauce.getIngredients().get(0).getName());

    }

    @Test
    void shouldParseTextIngredientsWithinSection() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Chicken Curry",
                    "recipeIngredient": [
                        {
                            "@type": "ItemLIst",
                            "name": "For the sauce",
                            "itemListElement": [
                                "400 ml coconut milk",
                                "2 tbsp curry paste",
                                "1 onion"
                            ]
                        }
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertNotNull(result);
        assertEquals(1, result.getIngredientSections().size());

        ImportedIngredientSection sauce = result.getIngredientSections().get(0);

        assertEquals("For the sauce", sauce.getName());
        assertEquals(3, sauce.getIngredients().size());

        ImportedIngredient coconutMilk = sauce.getIngredients().get(0);
        assertEquals("coconut milk", coconutMilk.getName());
        assertEquals(new BigDecimal("400"), coconutMilk.getQuantity());
        assertEquals(Unit.ML, coconutMilk.getUnit());

        ImportedIngredient curryPaste = sauce.getIngredients().get(1);
        assertEquals("curry paste", curryPaste.getName());
        assertEquals(new BigDecimal("2"), curryPaste.getQuantity());
        assertEquals(Unit.TBSP, curryPaste.getUnit());

        ImportedIngredient onion = sauce.getIngredients().get(2);
        assertEquals("onion", onion.getName());
        assertEquals(new BigDecimal("1"), onion.getQuantity());
        assertNull(onion.getUnit());

    }

    @Test
    void shouldPreserveNestedIngredientSections() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Test Recipe",
                    "recipeIngredient": [
                        {
                            "@type": "ItemList",
                            "name": "Main",
                            "itemListElement": [
                                "1 cup flour",
                                {
                                    "@type": "ItemList",
                                    "name": "Sauce",
                                    "itemListElement": [
                                        "2 tbsp butter",
                                        "1 tsp garlic"
                                    ]
                                }
                            ]
                        }
                    ],
                    "recipeInstructions": [
                        {
                            "@type": "HowToStep",
                            "text": "Make the recipe."
                        }
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertEquals(1, result.getIngredientSections().size());

        ImportedIngredientSection mainSection = result.getIngredientSections().get(0);

        assertEquals("Main", mainSection.getName());
        assertEquals(1, mainSection.getIngredients().size());
        assertEquals("flour", mainSection.getIngredients().get(0).getName());

        assertEquals(1, mainSection.getSections().size());

        ImportedIngredientSection nestedSection = mainSection.getSections().get(0);

        assertEquals("Sauce", nestedSection.getName());
        assertEquals(2, nestedSection.getIngredients().size());

        assertEquals("butter", nestedSection.getIngredients().get(0).getName());
        assertEquals("garlic", nestedSection.getIngredients().get(1).getName());

    }

    @Test
    void shouldParseNestedIngredientAndInstructionSections() {

        String json = """
                {
                    "@context": "https://schema.org",
                    "@type": "Recipe",
                    "name": "Lasagne",
                    "recipeIngredient": [
                        {
                            "@type": "ItemList",
                            "name": "Sauce",
                            "itemListElement": [
                                "2 tbsp olive oil",
                                {
                                    "@type": "ItemList",
                                    "name": "Meat",
                                    "itemListElement": [
                                        "500 g beef mince"
                                    ]
                                }
                            ]
                        }
                    ],
                    "recipeInstructions": [
                        {
                            "@type": "HowToSection",
                            "name": "Make the sauce",
                            "itemListElement": [
                                {
                                    "@type": "HowToStep",
                                    "text": "Heat the oil."
                                },
                                {
                                    "@type": "HowToSection",
                                    "name": "Brown the meat",
                                    "itemListElement": [
                                        {
                                            "@type": "HowToStep",
                                            "text": "Brown the mince."
                                        }
                                    ]
                                }
                            ]
                        }
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertEquals("Lasagne", result.getName());
        assertEquals(1, result.getInstructionSections().size());

        ImportedIngredientSection sauce = result.getIngredientSections().get(0);

        assertEquals("Sauce", sauce.getName());
        assertEquals(1, sauce.getIngredients().size());
        assertEquals("olive oil", sauce.getIngredients().get(0).getName());
        assertEquals(1, sauce.getSections().size());

        ImportedIngredientSection meat = sauce.getSections().get(0);

        assertEquals("Meat", meat.getName());
        assertEquals(1, meat.getIngredients().size());
        assertEquals("beef mince", meat.getIngredients().get(0).getName());
        assertEquals(1, result.getInstructionSections().size());

        ImportedInstructionSection makeSauce = result.getInstructionSections().get(0);

        assertEquals("Make the sauce", makeSauce.getName());
        assertEquals(1, makeSauce.getSteps().size());
        assertEquals("Heat the oil.", makeSauce.getSteps().get(0).getInstruction());
        assertEquals(1, makeSauce.getSections().size());

        ImportedInstructionSection brownMeat = makeSauce.getSections().get(0);

        assertEquals("Brown the meat", brownMeat.getName());
        assertEquals(1, brownMeat.getSteps().size());
        assertEquals("Brown the mince.", brownMeat.getSteps().get(0).getInstruction());

    }

    @Test
    void shouldSeparateIngredientPreparation() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Test Recipe",
                    "recipeIngredient": [
                        "85 g butter cut into cubes"
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        ImportedIngredient ingredient = result.getIngredients().get(0);

        assertEquals("butter", ingredient.getName());
        assertEquals(new BigDecimal("85"), ingredient.getQuantity());
        assertEquals(Unit.G, ingredient.getUnit());
        assertEquals("cut into cubes", ingredient.getPreparation());

    }

    @Test
    void shouldSeparateExtraIngredientUsageNote() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Test Recipe",
                    "recipeIngredient": [
                        "350 g self-raising flour plus more for dusting"
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        ImportedIngredient ingredient = result.getIngredients().get(0);

        assertEquals("self-raising flour", ingredient.getName());
        assertEquals(new BigDecimal("350"), ingredient.getQuantity());
        assertEquals(Unit.G, ingredient.getUnit());
        assertEquals("plus more for dusting", ingredient.getNote());

    }

    @Test
    void shouldParseServingsArray() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Chicken Curry",
                    "recipeYield": [" 5 "]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertEquals(5, result.getServings());

    }

    @Test
    void shouldParseFractionalQuantity() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Chicken Curry",
                    "recipeIngredient": [
                        "1/2 tsp cayenne powder ((adjust spice to taste))"
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        ImportedIngredient ingredient = result.getIngredients().get(0);

        assertEquals("cayenne powder", ingredient.getName());
        assertEquals(0, new BigDecimal("0.5").compareTo(ingredient.getQuantity()));
        assertEquals(Unit.TSP, ingredient.getUnit());
        assertEquals("adjust spice to taste", ingredient.getPreparation());

    }

    @Test
    void shouldSeparateLemonJuicePreparationAndNote() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Test Recipe",
                    "recipeIngredient": [
                        "squeeze lemon juice (see tips below)"
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        ImportedIngredient ingredient = result.getIngredients().get(0);

        assertEquals("lemon juice", ingredient.getName());
        assertEquals(null, ingredient.getQuantity());
        assertEquals(null, ingredient.getUnit());
        assertEquals("squeeze", ingredient.getPreparation());
        assertEquals("see tips below", ingredient.getNote());

    }

    @Test
    void shouldSeparateEggPreparationAndGlazingInstruction() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Test Recipe",
                    "recipeIngredient": [
                        "beaten egg to glaze"
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        ImportedIngredient ingredient = result.getIngredients().get(0);

        assertEquals("egg", ingredient.getName());
        assertNull(ingredient.getQuantity());
        assertNull(ingredient.getUnit());
        assertEquals("beaten", ingredient.getPreparation());
        assertEquals("to glaze", ingredient.getNote());

    }

    @Test
    void shouldSeparateServingInstruction() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Test Recipe",
                    "recipeIngredient": [
                        "jam and clotted cream to serve"
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertEquals(2, result.getIngredients().size());

        ImportedIngredient jam = result.getIngredients().get(0);
        assertEquals("jam", jam.getName());
        assertEquals("to serve", jam.getNote());

        ImportedIngredient cream = result.getIngredients().get(1);
        assertEquals("clotted cream", cream.getName());
        assertEquals("to serve", cream.getNote());

    }

    @Test
    void shouldParseMixedFractionalQuantity() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Pancakes",
                    "recipeIngredient": [
                        "1 1/2 cups flour"
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        ImportedIngredient ingredient = result.getIngredients().get(0);

        assertEquals("flour", ingredient.getName());
        assertEquals(0, new BigDecimal("1.5").compareTo(ingredient.getQuantity()));
        assertEquals(Unit.CUP, ingredient.getUnit());

    }

    @Test
    void shouldParseUnicodeFractionalQuantity() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Pancakes",
                    "recipeIngredient": [
                        "½ cup flour"
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        ImportedIngredient ingredient = result.getIngredients().get(0);

        assertEquals("flour", ingredient.getName());
        assertEquals(0, new BigDecimal("0.5").compareTo(ingredient.getQuantity()));
        assertEquals(Unit.CUP, ingredient.getUnit());

    }

    @Test
    void shouldParseUnicodeMixedFractionalQuantity() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Pancakes",
                    "recipeIngredient": [
                        "1 ½ cup flour"
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        ImportedIngredient ingredient = result.getIngredients().get(0);

        assertEquals("flour", ingredient.getName());
        assertEquals(0, new BigDecimal("1.5").compareTo(ingredient.getQuantity()));
        assertEquals(Unit.CUP, ingredient.getUnit());

    }

    @Test
    void shouldParseUnicodeMixedFractionalQuantityWithoutSpace() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Pancakes",
                    "recipeIngredient": [
                        "1½ cup flour"
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        ImportedIngredient ingredient = result.getIngredients().get(0);

        assertEquals("flour", ingredient.getName());
        assertEquals(0, new BigDecimal("1.5").compareTo(ingredient.getQuantity()));
        assertEquals(Unit.CUP, ingredient.getUnit());

    }

    @Test
    void shouldParseAnotherUnicodeFractionalQuantity() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Pancakes",
                    "recipeIngredient": [
                        "¾ cup milk"
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        ImportedIngredient ingredient = result.getIngredients().get(0);

        assertEquals("milk", ingredient.getName());
        assertEquals(0, new BigDecimal("0.75").compareTo(ingredient.getQuantity()));
        assertEquals(Unit.CUP, ingredient.getUnit());

    }

    @Test
    void shouldParseAlternativeMeasurementsInIngredientSection() {

        String json = """
                {
                    "@type": "Recipe",
                    "name": "Test Recipe",
                    "recipeIngredient": [
                        {
                            "@type": "ItemList",
                            "name": "For the sauce",
                            "itemListElement": [
                                "180g (6oz) bacon"
                            ]
                        }
                    ]
                }
                """;

        ImportedRecipe result = parser.parse(json);

        assertEquals(1, result.getIngredientSections().size());

        ImportedIngredientSection section = result.getIngredientSections().get(0);

        assertEquals("For the sauce", section.getName());
        assertEquals(1, section.getIngredients().size());

        ImportedIngredient ingredient = section.getIngredients().get(0);

        assertEquals("bacon", ingredient.getName());
        assertEquals(new BigDecimal("180"), ingredient.getQuantity());
        assertEquals(Unit.G, ingredient.getUnit());
        assertEquals(new BigDecimal("6"), ingredient.getAlternativeQuantity());
        assertEquals(Unit.OZ, ingredient.getAlternativeUnit());

    }

}