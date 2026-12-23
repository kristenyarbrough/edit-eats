package io.github.kristenyarbrough.edit_eats.service;

import io.github.kristenyarbrough.edit_eats.domain.Unit;
import io.github.kristenyarbrough.edit_eats.dto.imported.ImportedIngredient;
import io.github.kristenyarbrough.edit_eats.dto.imported.ImportedIngredientSubstitution;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Component
public class IngredientParser {

    private static final Map<Character, String> UNICODE_FRACTIONS = Map.ofEntries(
            Map.entry('½', "1/2"),
            Map.entry('⅓', "1/3"),
            Map.entry('⅔', "2/3"),
            Map.entry('¼', "1/4"),
            Map.entry('¾', "3/4"),
            Map.entry('⅕', "1/5"),
            Map.entry('⅖', "2/5"),
            Map.entry('⅗', "3/5"),
            Map.entry('⅘', "4/5"),
            Map.entry('⅙', "1/6"),
            Map.entry('⅚', "5/6"),
            Map.entry('⅐', "1/7"),
            Map.entry('⅛', "1/8"),
            Map.entry('⅜', "3/8"),
            Map.entry('⅝', "5/8"),
            Map.entry('⅞', "7/8"),
            Map.entry('⅑', "1/9"),
            Map.entry('⅒', "1/10")
    );

    private static final Pattern MIXED_UNICODE_FRACTION_PATTERN = Pattern.compile(
            "^\\d+\\s*["
                    + UNICODE_FRACTIONS.keySet().stream()
                    .map(String::valueOf)
                    .collect(Collectors.joining())
                    + "]$"
    );

    private static final String UNICODE_FRACTION_PATTERN =
            "[" + UNICODE_FRACTIONS.keySet().stream()
                    .map(String::valueOf)
                    .collect(Collectors.joining())
                    + "]";

    private static final String UNIT_PATTERN =
            "(g|gram|grams|grm|kg|kilogram|kilograms|kilo|kilos"
                    + "|ml|millilitre|millilitres|milliliter|milliliters"
                    + "|l|litre|litres|liter|liters"
                    + "|tsp|ts|teaspoon|teaspoons"
                    + "|tbsp|tbs|tbl|tablespoon|tablespoons"
                    + "|cup|cups|c|oz|ounce|ounces"
                    + "|lb|lbs|pound|pounds|each|clove|cloves)";

    private static final Pattern ATTACHED_QUANTITY_UNIT_PATTERN = Pattern.compile(
            "^((?:\\d+(?:\\.\\d+)?\\s*[¼½¾⅐⅑⅒⅓⅔⅕⅖⅗⅘⅙⅚⅛⅜⅝⅞]?|[¼½¾⅐⅑⅒⅓⅔⅕⅖⅗⅘⅙⅚⅛⅜⅝⅞]+))"
                    + UNIT_PATTERN
                    + "$",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern QUANTITY_UNIT_PATTERN = Pattern.compile(
            "^\\s*((?:\\d+\\s*)?" + UNICODE_FRACTION_PATTERN
                    + "|\\d+\\s+\\d+/\\d+|\\d+(?:\\.\\d+)?|\\d+/\\d+)\\s*"
                    + UNIT_PATTERN
                    + "\\s+(.+?)\\s*$",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern SUBSTITUTION_QUANTITY_UNIT_PATTERN = Pattern.compile(
            "^((?:\\d+\\s*)?" + UNICODE_FRACTION_PATTERN
            + "|\\d+\\s+\\d+/\\d+|\\d+(?:\\.\\d+)?|\\d+/\\d+)\\s+"
                    + UNIT_PATTERN
                    + "\\s+(.+)$",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern QUANTITY_WITHOUT_UNIT_PATTERN = Pattern.compile(
            "^\\s*((?:\\d+\\s+)?\\d+\\/\\d+|\\d+|\\d+\\.\\d+|"
                    + UNICODE_FRACTION_PATTERN
                    + ")\\s+(.+?)\\s*$"
    );

    private static final Pattern SUBSTITUTION_PATTERN = Pattern.compile(
            "^(.+?)\\s*\\(\\(or\\s+(.*?)\\)\\)\\s*$",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern ALTERNATIVE_MEASUREMENT_PATTERN = Pattern.compile(
            "^\\s*\\((\\d+(?:\\.\\d+)?|\\d+/\\d+)\\s*" + UNIT_PATTERN + "\\)\\s*(.*)$",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern PARENTHESISED_NOTE_PATTERN = Pattern.compile(
            "^(.*?)\\s+\\(+(.*?)\\)+\\s*$"
    );

    private static final Pattern SHARED_SERVING_NOTE_PATTERN = Pattern.compile(
            "^(.+?)\\s+and\\s+(.+?)\\s+to serve$",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern PREPARATION_NOTE_PATTERN = Pattern.compile(
            "^(.*?)\\s*\\((.*)\\)\\s*$"
    );

    private static final Pattern LEADING_PREPARATION_PATTERN = Pattern.compile(
            "^(chopped|beaten)\\s+(.+?)(?:\\s+(to glaze))?$",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern EXTRA_USAGE_NOTE_PATTERN = Pattern.compile(
            "^(.*?)\\s+(plus more .+)$",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern PREPARATION_PATTERN = Pattern.compile(
            "^(?:(?!(?:finely|roughly|thinly)\\s+)(.*?)(?:,\\s*|\\s+))?"
                    + "((?:finely|roughly|thinly)\\s+)?"
                    + "(diced|chopped|sliced|cut into cubes|minced|grated"
                    + "|crushed|beaten|softened|melted|peeled|deseeded|squeeze)\\s*$",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern DECIMAL_OR_WHOLE_PATTERN =
            Pattern.compile("^\\d+(\\.\\d+)?$");

    private static final Pattern SIMPLE_FRACTION_PATTERN =
            Pattern.compile("^\\d+/\\d+?$");

    private static final Pattern MIXED_ASCII_FRACTION_PATTERN =
            Pattern.compile("^\\d+\\s+\\d+/\\d+$");

    private static final Pattern PREPARATION_WRAPPER_PATTERN =
            Pattern.compile("^(.*?)\\s+\\(,\\s*(.*)\\)$");

    public List<ImportedIngredient> parseIngredientText(String value) {

        if (value == null || value.isBlank()) {

            return List.of(
                    ImportedIngredient.builder()
                            .name(value)
                            .build()
            );

        }

        // Ingredient substitution: andouille or smoked sausage or chorizo
        String[] ingredientOptions = value.trim().split("(?i)(?<!with)\\s+(?:\\(\\s*)?or\\s+", 0);

        if (ingredientOptions.length > 1) {

            List<ImportedIngredient> mainIngredients = parseIngredientText(ingredientOptions[0].trim());

            if (mainIngredients.isEmpty()) {

                return mainIngredients;

            }

            ImportedIngredient mainIngredient = mainIngredients.get(0);

            List<ImportedIngredientSubstitution> substitutions =
                    new ArrayList<>(mainIngredient.getSubstitutions() == null
                            ? List.of()
                            : mainIngredient.getSubstitutions());

            for (int i = 1; i < ingredientOptions.length; i++) {

                String alternativeText = ingredientOptions[i].trim();

                if (alternativeText.endsWith(")") && !alternativeText.contains("(Note")) {

                    alternativeText = alternativeText.substring(0, alternativeText.length() - 1).trim();

                }

                Matcher wrapperMatcher = PREPARATION_WRAPPER_PATTERN.matcher(alternativeText);

                if (wrapperMatcher.matches()) {

                    alternativeText = wrapperMatcher.group(1).trim()
                            + ", "
                            + wrapperMatcher.group(2).trim();

                }

                List<ImportedIngredient> alternatives = parseIngredientText(alternativeText);

                for (ImportedIngredient alternative : alternatives) {

                    substitutions.add(ImportedIngredientSubstitution.builder()
                            .name(alternative.getName())
                            .quantity(alternative.getQuantity())
                            .unit(alternative.getUnit())
                            .preparation(alternative.getPreparation())
                            .note(alternative.getNote())
                            .build());

                    if (alternative.getPreparation() != null) {

                        mainIngredient.setPreparation(alternative.getPreparation());

                    }

                    if (alternative.getNote() != null) {

                        mainIngredient.setNote(alternative.getNote());

                    }

                }

            }

            mainIngredient.setSubstitutions(substitutions);
            return mainIngredients;

        }

        // Quantity + unit + ingredient name
        Matcher matcher = QUANTITY_UNIT_PATTERN.matcher(value);

        if (matcher.matches()) {

            BigDecimal quantity = parseQuantity(matcher.group(1));
            Unit unit = parseUnit(matcher.group(2));
            String name = matcher.group(3).trim();

            Matcher wrapperMatcher =
                    PREPARATION_WRAPPER_PATTERN.matcher(name);

            if (wrapperMatcher.matches()) {

                name = wrapperMatcher.group(1).trim()
                        + ", "
                        + wrapperMatcher.group(2).trim();

            }

            BigDecimal alternativeQuantity = null;
            Unit alternativeUnit = null;

            Matcher alternativeMatcher = ALTERNATIVE_MEASUREMENT_PATTERN.matcher(name);

            if (alternativeMatcher.matches()) {

                alternativeQuantity = parseQuantity(alternativeMatcher.group(1));
                alternativeUnit = parseUnit(alternativeMatcher.group(2));
                name = alternativeMatcher.group(3).trim();

            }

            List<ImportedIngredientSubstitution> substitutions = new ArrayList<>();

            Matcher substitutionMatcher = SUBSTITUTION_PATTERN.matcher(name);

            if (substitutionMatcher.matches()) {

                name = substitutionMatcher.group(1).trim();

                String substitutionText = substitutionMatcher.group(2).trim();

                Matcher substitutionDetailsMatcher = SUBSTITUTION_QUANTITY_UNIT_PATTERN.matcher(substitutionText);

                if (substitutionDetailsMatcher.matches()) {

                    BigDecimal substitutionQuantity = parseQuantity(substitutionDetailsMatcher.group(1));

                    Unit substitutionUnit = parseUnit(substitutionDetailsMatcher.group(2));

                    String substitutionName = substitutionDetailsMatcher.group(3).trim();

                    ImportedIngredientSubstitution substitution =
                            ImportedIngredientSubstitution.builder()
                                    .name(substitutionName)
                                    .quantity(substitutionQuantity)
                                    .unit(substitutionUnit)
                                    .build();

                    substitutions.add(substitution);

                }

            }

            ImportedIngredient ingredient = ImportedIngredient.builder()
                    .quantity(quantity)
                    .unit(unit)
                    .alternativeQuantity(alternativeQuantity)
                    .alternativeUnit(alternativeUnit)
                    .substitutions(substitutions)
                    .build();

            // Extract a parenthesised preparation or note.
            Matcher noteMatcher = PARENTHESISED_NOTE_PATTERN.matcher(name);

            if (noteMatcher.matches()) {

                name = noteMatcher.group(1).trim();
                ingredient.setPreparation(noteMatcher.group(2).trim());

            }

            return List.of(separatePreparationAndNote(ingredient, name));

        }

        // Quantity + ingredient name, with no unit
        matcher = QUANTITY_WITHOUT_UNIT_PATTERN.matcher(value);

        if (matcher.matches()) {

            BigDecimal quantity = new BigDecimal(matcher.group(1));
            String name = matcher.group(2).trim();

            ImportedIngredient ingredient = ImportedIngredient.builder()
                    .quantity(quantity)
                    .build();

            return List.of(separatePreparationAndNote(ingredient, name));

        }

        ImportedIngredient ingredient = ImportedIngredient.builder()
                .build();

        String name = value.trim();

        if (removeOptionalSuffix(ingredient, name)) {

            return List.of(ingredient);

        }

        // Split combined ingredients when they share "to serve".
        Matcher servingMatcher = SHARED_SERVING_NOTE_PATTERN.matcher(name);

        if (servingMatcher.matches()) {

            return List.of(
                    ImportedIngredient.builder()
                            .name(servingMatcher.group(1).trim())
                            .note("to serve")
                            .build(),
                    ImportedIngredient.builder()
                            .name(servingMatcher.group(2).trim())
                            .note("to serve")
                            .build()
            );

        }

        return List.of(separatePreparationAndNote(ingredient, name));

    }

    public Unit parseUnit(String value) {

        if (value == null || value.isBlank()) {

            return null;

        }

        return switch (value.trim().toLowerCase()) {

            case "g", "gram", "grams", "grm" -> Unit.G;
            case "kg", "kilogram", "kilograms", "kilo", "kilos" -> Unit.KG;

            case "ml", "millilitre", "millilitres", "milliliter", "milliliters" -> Unit.ML;
            case "l", "litre", "litres", "liter", "liters" -> Unit.L;

            case "tsp", "ts", "teaspoon", "teaspoons" -> Unit.TSP;
            case "tbsp", "tbs", "tbl", "tablespoon", "tablespoons" -> Unit.TBSP;
            case "cup", "cups", "c" -> Unit.CUP;

            case "oz", "ounce", "ounces" -> Unit.OZ;
            case "lb", "lbs", "pound", "pounds" -> Unit.LB;

            case "each" -> Unit.EACH;
            case "clove", "cloves" -> Unit.CLOVE;

            default -> null;

        };

    }

    public BigDecimal parseQuantity(String value) {

        value = value.trim();

        // Handle Unicode fractions, include mixed numbers.
        BigDecimal unicodeFraction = parseUnicodeFraction(value);

        if (unicodeFraction != null) {

            return unicodeFraction;

        }

        // Handle mixed fractions, such as "1 1/2".
        if (MIXED_ASCII_FRACTION_PATTERN.matcher(value).matches()) {

            String[] parts = value.split("\\s+");

            return new BigDecimal(parts[0])
                    .add(parseFraction(parts[1]));

        }

        // Handle simple fractions, such as "1/2".
        if (SIMPLE_FRACTION_PATTERN.matcher(value).matches()) {

            return parseFraction(value);

        }

        // Handle whole numbers and decimals.
        return new BigDecimal(value);

    }

    public ImportedIngredient parseIngredientLine(String line) {

        if (line == null || line.isBlank()) {

            return null;

        }

        String[] parts = line.trim().split("\\s+", 4);

        BigDecimal quantity = null;
        Unit unit = null;
        String ingredientText;

        Matcher attachedUnitMatcher = ATTACHED_QUANTITY_UNIT_PATTERN.matcher(parts[0]);

        // Examples: 50g ground almonds, 400ml chicken stock, 150g Greek yoghurt
        if (parts.length >= 2
                && attachedUnitMatcher.matches()) {

            quantity = parseQuantity(attachedUnitMatcher.group(1));
            unit = parseUnit(attachedUnitMatcher.group(2));
            ingredientText = line.substring(parts[0].length()).trim();

        // Examples: 1 ¼ cups flour, 1 1/2 cups flour
        } else if (parts.length >= 4
                && isQuantity(parts[0] + " " + parts[1])
                && isUnit(parts[2])) {

            quantity = parseQuantity(parts[0] + " " + parts[1]);
            unit = parseUnit(parts[2]);

            ingredientText = line.substring(
                    parts[0].length() + 1 + parts[1].length() + 1 + parts[2].length()
            ).trim();

        // Examples: 500 g chicken, 2 tbsp butter
        } else if (parts.length >= 3
                && isQuantity(parts[0])
                && isUnit(parts[1])) {

            quantity = parseQuantity(parts[0]);
            unit = parseUnit(parts[1]);

            ingredientText = line.substring(parts[0].length()).trim();
            ingredientText = ingredientText.substring(parts[1].length()).trim();

        // Examples: 1 onion, 2 eggs
        } else if (parts.length >= 2
                && isQuantity(parts[0])) {

            quantity = parseQuantity(parts[0]);
            ingredientText = line.substring(parts[0].length()).trim();

        } else {

            ingredientText = line;
        }

        BigDecimal alternativeQuantity = null;
        Unit alternativeUnit = null;

        Matcher alternativeMatcher = ALTERNATIVE_MEASUREMENT_PATTERN.matcher(ingredientText);

        if (alternativeMatcher.matches()) {

            alternativeQuantity = parseQuantity(alternativeMatcher.group(1));
            alternativeUnit = parseUnit(alternativeMatcher.group(2));
            ingredientText = alternativeMatcher.group(3).trim();

        }

        List<ImportedIngredient> parsedIngredients = parseIngredientText(ingredientText);

        ImportedIngredient ingredient = parsedIngredients.get(0);
        ingredient.setQuantity(quantity);
        ingredient.setUnit(unit);
        ingredient.setAlternativeQuantity(alternativeQuantity);
        ingredient.setAlternativeUnit(alternativeUnit);

        return ingredient;

    }

    private ImportedIngredient separatePreparationAndNote(
            ImportedIngredient ingredient,
            String name
    ) {

        String cleanedName = name.trim();

        if (extractToTasteNote(ingredient, cleanedName)) {

            return ingredient;

        }

        if (extractCommaDetails(ingredient, cleanedName)) {

            return ingredient;

        }

        // Extract parenthesised preparation.
        if (extractParenthesisedPreparation(ingredient, cleanedName)) {

            return ingredient;

        }

        // Extract leading preparation.
        if (extractLeadingPreparation(ingredient, cleanedName)) {

            return ingredient;

        }

        // Extract an extra usage note, such as "plus more for dusting".
        cleanedName = extractExtraUsageNote(ingredient, cleanedName);

        // Extract a preparation phrase from the remaining ingredient name.
        extractFinalPreparation(ingredient, cleanedName);

        return ingredient;

    }

    private BigDecimal parseFraction(String value) {

        String[] parts = value.split("/");

        BigDecimal numerator = new BigDecimal(parts[0]);
        BigDecimal denominator = new BigDecimal(parts[1]);

        return numerator.divide(
                denominator,
                10,
                RoundingMode.HALF_UP
        );

    }

    private BigDecimal parseUnicodeFraction(String value) {

        for (Map.Entry<Character, String> entry : UNICODE_FRACTIONS.entrySet()) {

            if (value.indexOf(entry.getKey()) >= 0) {

                String fraction = entry.getValue();

                String wholePart = value
                        .replace(String.valueOf(entry.getKey()), "")
                        .trim();

                BigDecimal fractionValue = parseFraction(fraction);

                if (wholePart.isEmpty()) {

                    return fractionValue;

                }

                return new BigDecimal(wholePart).add(fractionValue);

            }

        }

        return null;

    }

    private boolean removeOptionalSuffix(ImportedIngredient ingredient, String name) {

        String trimmed = name.trim();

        String[] suffixes = {

                "(optional)",
                ", optional",
                " optional"
        };

        for (String suffix : suffixes) {

            if (endsWithIgnoreCase(trimmed, suffix)) {

                ingredient.setName(
                        trimmed.substring(0, trimmed.length() - suffix.length()).trim()
                );

                ingredient.setOptional(true);

                return true;

            }

        }

        return false;

    }

    private boolean endsWithIgnoreCase(String value, String suffix) {

        return value.length() >= suffix.length()
                && value.regionMatches(
                true,
                value.length() - suffix.length(),
                suffix,
                0,
                suffix.length()
        );

    }

    public boolean isQuantity(String value) {

        value = value.trim();

        return DECIMAL_OR_WHOLE_PATTERN.matcher(value).matches()
                || SIMPLE_FRACTION_PATTERN.matcher(value).matches()
                || MIXED_ASCII_FRACTION_PATTERN.matcher(value).matches()
                || (value.length() == 1 && UNICODE_FRACTIONS.containsKey(value.charAt(0)))
                || MIXED_UNICODE_FRACTION_PATTERN.matcher(value).matches();

    }

    public boolean isUnit(String value) {

        return parseUnit(value) != null;

    }

    public boolean hasAttachedQuantityAndUnit(String value) {

        return ATTACHED_QUANTITY_UNIT_PATTERN.matcher(value).matches();

    }

    private String extractPreparation(Matcher matcher) {

        String modifier = matcher.group(2) == null ? "" : matcher.group(2);

        return (modifier + matcher.group(3)).trim();

    }

    private boolean extractToTasteNote(
            ImportedIngredient ingredient,
            String cleanedName
    ) {

        if (!cleanedName.toLowerCase().endsWith("to taste")) {

            return false;

        }

        cleanedName = cleanedName.substring(
                0,
                cleanedName.length() - "to taste".length()
        ).trim();

        if (cleanedName.endsWith(",")) {

            cleanedName = cleanedName.substring(
                    0,
                    cleanedName.length() - 1
            ).trim();

        }

        ingredient.setName(cleanedName);
        ingredient.setNote("to taste");

        return true;

    }

    private boolean extractCommaDetails(
            ImportedIngredient ingredient,
            String cleanedName
    ) {

        int commaIndex = -1;
        int parenthesisDepth = 0;

        for (int i = 0; i < cleanedName.length(); i++) {

            char character = cleanedName.charAt(i);

            if (character == '(') {

                parenthesisDepth++;

            } else if (character == ')') {

                parenthesisDepth--;

            } else if (character == ',' && parenthesisDepth == 0) {

                commaIndex = i;
                break;

            }

        }

        if (commaIndex < 0) {

            return false;

        }

        String ingredientName = cleanedName.substring(0, commaIndex).trim();
        String detail = cleanedName.substring(commaIndex + 1).trim();

        while (detail.startsWith(",")) {

            detail = detail.substring(1).trim();

        }

        Matcher preparationMatcher = PREPARATION_PATTERN.matcher(detail);

        if (preparationMatcher.matches()) {

            String preparation = extractPreparation(preparationMatcher);

            String note = preparationMatcher.group(1) == null
                    ? ""
                    : preparationMatcher.group(1).replaceAll(",$", "").trim();

            ingredient.setName(ingredientName);
            ingredient.setPreparation(preparation);

            if (!note.isEmpty()) {

                ingredient.setNote(note);

            }

            return true;

        }

        boolean isNote = detail.equalsIgnoreCase("to taste")
                || detail.toLowerCase().startsWith("for ")
                || detail.equalsIgnoreCase("divided");

        ingredient.setName(ingredientName);

        if (isNote) {

            ingredient.setNote(detail);

        } else if (!detail.isEmpty()) {

            ingredient.setPreparation(detail);

        }

        return true;

    }

    private boolean extractParenthesisedPreparation(
            ImportedIngredient ingredient,
            String cleanedName
    ) {

        Matcher parenthesisMatcher = PREPARATION_NOTE_PATTERN.matcher(cleanedName);

        if (!parenthesisMatcher.matches()) {

            return false;

        }

        cleanedName = parenthesisMatcher.group(1).trim();
        String detail = parenthesisMatcher.group(2).trim();

        while (detail.startsWith(",")) {

            detail = detail.substring(1).trim();

        }

        if (cleanedName.toLowerCase().startsWith("squeeze ")) {

            ingredient.setName(
                    cleanedName.substring("squeeze ".length()).trim()
            );
            ingredient.setPreparation("squeeze");
            ingredient.setNote(detail);

        } else {

            ingredient.setName(cleanedName);
            ingredient.setPreparation(detail);

        }

        return true;

    }

    private boolean extractLeadingPreparation(
            ImportedIngredient ingredient,
            String cleanedName
    ) {

        Matcher matcher = LEADING_PREPARATION_PATTERN.matcher(cleanedName);

        if (!matcher.matches()) {

            return false;

        }

        ingredient.setName(matcher.group(2).trim());
        ingredient.setPreparation(matcher.group(1).trim());
        if (matcher.group(3) != null) {
            ingredient.setNote(matcher.group(3).trim());
        }
        return true;

    }

    private String extractExtraUsageNote(
            ImportedIngredient ingredient,
            String cleanedName
    ) {

        Matcher matcher = EXTRA_USAGE_NOTE_PATTERN.matcher(cleanedName);

        if (matcher.matches()) {

            ingredient.setNote(matcher.group(2).trim());
            return matcher.group(1).trim();

        }

        return cleanedName;

    }

    private void extractFinalPreparation(
            ImportedIngredient ingredient,
            String cleanedName
    ) {

        Matcher preparationMatcher = PREPARATION_PATTERN.matcher(cleanedName);

        if (preparationMatcher.matches()) {

            String ingredientName = preparationMatcher.group(1) == null
                    ? ""
                    : preparationMatcher.group(1).trim();

            String preparation = extractPreparation(preparationMatcher);

            ingredient.setName(ingredientName);
            ingredient.setPreparation(preparation);

        } else if (cleanedName.toLowerCase().startsWith("squeeze ")) {

            ingredient.setName(cleanedName.substring("squeeze ".length()).trim());
            ingredient.setPreparation("squeeze");

        } else {

            ingredient.setName(cleanedName);

        }

    }

}