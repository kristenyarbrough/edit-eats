package io.github.kristenyarbrough.edit_eats.service;

import io.github.kristenyarbrough.edit_eats.domain.Unit;
import io.github.kristenyarbrough.edit_eats.dto.imported.ImportedIngredient;
import io.github.kristenyarbrough.edit_eats.dto.imported.ImportedIngredientSubstitution;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IngredientParserTest {

    private final IngredientParser ingredientParser = new IngredientParser();

    @Test
    void shouldParseOptionalIngredient() {

        List<ImportedIngredient> result = ingredientParser.parseIngredientText("butter (optional)");

        assertEquals(1, result.size());
        assertEquals("butter", result.get(0).getName());
        assertEquals(true, result.get(0).getOptional());

    }

    @Test
    void shouldParseOptionalIngredientWithComma() {

        List<ImportedIngredient> result = ingredientParser.parseIngredientText("butter, optional");

        assertEquals("butter", result.get(0).getName());
        assertEquals(true, result.get(0).getOptional());

    }

    @Test
    void shouldParseOptionalIngredientWithoutPunctuation() {

        List<ImportedIngredient> result = ingredientParser.parseIngredientText("butter optional");

        assertEquals("butter", result.get(0).getName());
        assertEquals(true, result.get(0).getOptional());

    }

    @Test
    void shouldParseCommaPreparation() {

        List<ImportedIngredient> result = ingredientParser.parseIngredientText("onion, finely diced");

        assertEquals("onion", result.get(0).getName());
        assertEquals("finely diced", result.get(0).getPreparation());

    }

    @Test
    void shouldParseCommaNoteToTaste() {

        List<ImportedIngredient> result = ingredientParser.parseIngredientText("salt, to taste");

        assertEquals("salt", result.get(0).getName());
        assertEquals("to taste", result.get(0).getNote());

    }

    @Test
    void shouldParseCommaNoteForGreasing() {

        List<ImportedIngredient> result = ingredientParser.parseIngredientText("butter, for greasing");

        assertEquals("butter", result.get(0).getName());
        assertEquals("for greasing", result.get(0).getNote());

    }

    @Test
    void shouldParseCommaNoteDivided() {

        List<ImportedIngredient> result = ingredientParser.parseIngredientText("onion, divided");

        assertEquals("onion", result.get(0).getName());
        assertEquals("divided", result.get(0).getNote());

    }

    @Test
    void shouldParseParenthesisedPreparation() {

        List<ImportedIngredient> result = ingredientParser.parseIngredientText("butter (melted)");

        assertEquals("butter", result.get(0).getName());
        assertEquals("melted", result.get(0).getPreparation());

    }

    @Test
    void shouldParseParenthesisedPreparationWithQuantityAndUnit() {

        List<ImportedIngredient> result = ingredientParser.parseIngredientText("2 tbsp butter, (melted)");

        assertEquals("butter", result.get(0).getName());
        assertEquals("melted", result.get(0).getPreparation());
        assertEquals(new BigDecimal("2"), result.get(0).getQuantity());
        assertEquals(Unit.TBSP, result.get(0).getUnit());

    }

    @Test
    void shouldParseIngredientSubstitution() {

        List<ImportedIngredient> result = ingredientParser.parseIngredientText("andouille or smoked sausage");

        assertEquals(1, result.size());
        assertEquals("andouille", result.get(0).getName());
        assertEquals(1, result.get(0).getSubstitutions().size());
        assertEquals("smoked sausage", result.get(0).getSubstitutions().get(0).getName());

    }

    @Test
    void shouldParseIngredientSubstitutionWithPreparationAndNote() {

        List<ImportedIngredient> result =
                ingredientParser.parseIngredientText(
                        "andouille or smoked sausage (, sliced 0.5cm thick (Note 1))"
                );

        ImportedIngredient ingredient = result.get(0);
        ImportedIngredientSubstitution substitution = ingredient.getSubstitutions().get(0);

        assertEquals("andouille", ingredient.getName());
        assertEquals("sliced 0.5cm thick (Note 1)", ingredient.getPreparation());

        assertEquals("smoked sausage", substitution.getName());

    }

    @Test
    void shouldParseQuantifiedIngredientSubstitution() {

        List<ImportedIngredient> result =
                ingredientParser.parseIngredientText("1 cup chicken stock or 250 ml vegetable stock");

        ImportedIngredientSubstitution substitution = result.get(0).getSubstitutions().get(0);

        assertEquals("chicken stock", result.get(0).getName());
        assertEquals("vegetable stock", substitution.getName());
        assertEquals(new BigDecimal("250"), substitution.getQuantity());
        assertEquals(Unit.ML, substitution.getUnit());

    }

    @Test
    void shouldParseMultipleIngredientSubstitutions() {

        List<ImportedIngredient> result =
                ingredientParser.parseIngredientText("andouille or smoked sausage or chorizo");

        assertEquals(1, result.size());
        assertEquals("andouille", result.get(0).getName());
        assertEquals(2, result.get(0).getSubstitutions().size());
        assertEquals("smoked sausage", result.get(0).getSubstitutions().get(0).getName());
        assertEquals("chorizo", result.get(0).getSubstitutions().get(1).getName());

    }

    @Test
    void shouldParseIngredientLineWithAttachedUnit() {

        ImportedIngredient result =
                ingredientParser.parseIngredientLine("50g ground almonds");

        assertEquals(new BigDecimal("50"), result.getQuantity());
        assertEquals(Unit.G, result.getUnit());
        assertEquals("ground almonds", result.getName());

    }

    @Test
    void shouldParseIngredientLineWithSeparateUnit() {

        ImportedIngredient result =
                ingredientParser.parseIngredientLine("500 g chicken");

        assertEquals(new BigDecimal("500"), result.getQuantity());
        assertEquals(Unit.G, result.getUnit());
        assertEquals("chicken", result.getName());

    }

    @Test
    void shouldParseIngredientLineWithMixedFraction() {

        ImportedIngredient result =
                ingredientParser.parseIngredientLine("1 ½ cups flour");

        assertEquals(0, new BigDecimal("1.5").compareTo(result.getQuantity()));
        assertEquals(Unit.CUP, result.getUnit());
        assertEquals("flour", result.getName());

    }

    @Test
    void shouldParseIngredientLineWithQuantityOnly() {

        ImportedIngredient result =
                ingredientParser.parseIngredientLine("2 onions");

        assertEquals(new BigDecimal("2"), result.getQuantity());
        assertNull(result.getUnit());
        assertEquals("onions", result.getName());

    }

    @Test
    void shouldParseIngredientLineWithPreparation() {

        ImportedIngredient result =
                ingredientParser.parseIngredientLine("2 tbsp butter (melted)");

        assertEquals("butter", result.getName());
        assertEquals("melted", result.getPreparation());
        assertEquals(new BigDecimal("2"),result.getQuantity());
        assertEquals(Unit.TBSP, result.getUnit());

    }

    @Test
    void shouldParseIngredientLineWithSubstitution() {

        ImportedIngredient result =
                ingredientParser.parseIngredientLine("1 cup chicken stock or 250 ml vegetable stock");

        assertEquals("chicken stock", result.getName());
        assertEquals(1, result.getSubstitutions().size());
        assertEquals("vegetable stock", result.getSubstitutions().get(0).getName());
        assertEquals(new BigDecimal("250"), result.getSubstitutions().get(0).getQuantity());
        assertEquals(Unit.ML, result.getSubstitutions().get(0).getUnit());

    }

    @Test
    void shouldRecogniseWholeNumberAsQuantity() {

        assertTrue(ingredientParser.isQuantity("2"));

    }

    @Test
    void shouldRecogniseMixedFractionAsQuantity() {

        assertTrue(ingredientParser.isQuantity("1 ½"));

    }

    @Test
    void shouldRecogniseValidUnit() {

        assertTrue(ingredientParser.isUnit("tbsp"));
        assertTrue(ingredientParser.isUnit("cups"));
        assertFalse(ingredientParser.isUnit("handful"));

    }

    @Test
    void shouldRecogniseAttachedQuantityAndUnit() {

        assertTrue(ingredientParser.hasAttachedQuantityAndUnit("50g"));
        assertTrue(ingredientParser.hasAttachedQuantityAndUnit("400ml"));
        assertFalse(ingredientParser.hasAttachedQuantityAndUnit("50"));

    }

    @Test
    void shouldParseIngredientWithGramAlias() {

        ImportedIngredient ingredient = ingredientParser.parseIngredientText("200 grams flour").get(0);

        assertEquals(Unit.G, ingredient.getUnit());
        assertEquals("flour", ingredient.getName());

    }

    @Test
    void shouldParseIngredientWithMillilitreAlias() {

        ImportedIngredient ingredient = ingredientParser.parseIngredientText("250 millilitres milk").get(0);

        assertEquals(Unit.ML, ingredient.getUnit());
        assertEquals("milk", ingredient.getName());

    }

    @Test
    void shouldParseBothIngredientsWhenTheyShareToServe() {

        List<ImportedIngredient> ingredients =
                ingredientParser.parseIngredientText("parsley and lemon to serve");

        assertEquals(2, ingredients.size());
        assertEquals("parsley", ingredients.get(0).getName());
        assertEquals("lemon", ingredients.get(1).getName());

    }

    @Test
    void shouldRecogniseAllSupportedUnicodeFractionsAsQuantities() {

        for (String fraction : List.of(
                "½", "⅓", "⅔", "¼", "¾", "⅕", "⅖", "⅗",
                "⅘", "⅙", "⅚", "⅐", "⅛", "⅜", "⅝", "⅞",
                "⅑", "⅒"
        )) {

            assertTrue(
                    ingredientParser.isQuantity(fraction),
                    "Expected " + fraction + " to be recognised as a quantity"
            );

        }

    }

    @Test
    void shouldRecogniseAllSupportedUnicodeMixedFractionsAsQuantities() {

        for (String fraction : List.of(
                "1½", "2⅓", "3⅔", "4¼", "5¾",
                "1⅕", "2⅖", "3⅗", "4⅘",
                "1⅙", "2⅚", "3⅐", "4⅛",
                "5⅜", "6⅝", "7⅞", "8⅑", "9⅒"
        )) {

            assertTrue(
                    ingredientParser.isQuantity(fraction),
                    "Expected " + fraction + " to be recognised as a quantity"
            );

        }

    }

    @Test
    void shouldParseIngredientLineWithDecimalQuantity() {

        ImportedIngredient result = ingredientParser.parseIngredientLine("1.5 kg potatoes");

        assertEquals(new BigDecimal("1.5"), result.getQuantity());
        assertEquals(Unit.KG, result.getUnit());
        assertEquals("potatoes", result.getName());

    }

    @Test
    void shouldNotParseWithOrWithoutAsIngredientSubstitution() {

        List<ImportedIngredient> result =
                ingredientParser.parseIngredientText(
                        "prawns/shrimp (raw, large, with or without tails)"
                );

        assertEquals(1, result.size());
        assertTrue(result.get(0).getSubstitutions() == null
                || result.get(0).getSubstitutions().isEmpty()
        );

    }

    @Test
    void shouldParseAlternativeMeasurement() {

        ImportedIngredient result =
                ingredientParser.parseIngredientLine("180g (6oz) bacon");

        assertEquals(new BigDecimal("180"), result.getQuantity());
        assertEquals(Unit.G, result.getUnit());
        assertEquals(new BigDecimal("6"), result.getAlternativeQuantity());
        assertEquals(Unit.OZ, result.getAlternativeUnit());
        assertEquals("bacon", result.getName());

    }

    @Test
    void shouldParseAlternativeVolumeMeasurement() {

        List<ImportedIngredient> result =
                List.of(ingredientParser.parseIngredientLine("2.5 cups (625ml) chicken stock"));

        assertEquals(1, result.size());

        ImportedIngredient ingredient = result.get(0);

        assertEquals(new BigDecimal("2.5"), ingredient.getQuantity());
        assertEquals(Unit.CUP, ingredient.getUnit());
        assertEquals(new BigDecimal("625"), ingredient.getAlternativeQuantity());
        assertEquals(Unit.ML, ingredient.getAlternativeUnit());
        assertEquals("chicken stock", ingredient.getName());

    }

    @Test
    void shouldParseAlternativeMeasurementWithPreparation() {

        ImportedIngredient ingredient =
                ingredientParser.parseIngredientLine("180g (6oz) bacon, diced");

        assertEquals(new BigDecimal("180"), ingredient.getQuantity());
        assertEquals(Unit.G, ingredient.getUnit());
        assertEquals(new BigDecimal("6"), ingredient.getAlternativeQuantity());
        assertEquals(Unit.OZ, ingredient.getAlternativeUnit());
        assertEquals("bacon", ingredient.getName());
        assertEquals("diced", ingredient.getPreparation());

    }

    @Test
    void shouldParseFractionalAlternativeMeasurement() {

        ImportedIngredient ingredient =
                ingredientParser.parseIngredientLine("250g (1/2 lb) butter");

        assertEquals(new BigDecimal("250"), ingredient.getQuantity());
        assertEquals(Unit.G, ingredient.getUnit());
        assertEquals(0, new BigDecimal("0.5").compareTo(ingredient.getAlternativeQuantity()));
        assertEquals(Unit.LB, ingredient.getAlternativeUnit());
        assertEquals("butter", ingredient.getName());

    }

    @Test
    void shouldParseAlternativeMeasurementFromWebsiteIngredientLine() {

        ImportedIngredient result =
                ingredientParser.parseIngredientLine(
                        "180g (6oz) bacon, preferably SMOKED chopped"
                );

        assertEquals("bacon", result.getName());
        assertEquals(new BigDecimal("180"), result.getQuantity());
        assertEquals(Unit.G, result.getUnit());
        assertEquals(new BigDecimal("6"), result.getAlternativeQuantity());
        assertEquals(Unit.OZ, result.getAlternativeUnit());
        assertEquals("chopped", result.getPreparation());
        assertEquals("preferably SMOKED", result.getNote());

    }

    @Test
    void shouldParsePreparationWrapper() {

        List<ImportedIngredient> ingredients =
                ingredientParser.parseIngredientText(
                        "180g (6oz) bacon (, preferably SMOKED, chopped)"
                );

        assertEquals(1,ingredients.size());
        assertEquals("bacon", ingredients.get(0).getName());
        assertEquals("chopped", ingredients.get(0).getPreparation());
        assertEquals("preferably SMOKED", ingredients.get(0).getNote());

    }

    @Test
    void shouldNotParseOrWithinPreparationSubstitution() {

        List<ImportedIngredient> result =
                ingredientParser.parseIngredientText(
                        "prawns/shrimp (raw, large, with or without tails)"
                );

        assertEquals(1, result.size());

        ImportedIngredient ingredient = result.get(0);

        assertEquals("prawns/shrimp", ingredient.getName());
        assertTrue(
                ingredient.getSubstitutions() == null
                        || ingredient.getSubstitutions().isEmpty()
        );

    }

}