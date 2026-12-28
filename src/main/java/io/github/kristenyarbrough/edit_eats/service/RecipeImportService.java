package io.github.kristenyarbrough.edit_eats.service;

import io.github.kristenyarbrough.edit_eats.dto.imported.*;
import io.github.kristenyarbrough.edit_eats.dto.response.*;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import org.jsoup.select.Elements;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class RecipeImportService {

    private final RecipeStructuredDataParser structuredDataParser;
    private final RecipePageFetcher pageFetcher;
    private final IngredientParser ingredientParser;

    public ImportedRecipe importRecipeFromUrl(String url) {

        try {

            Document document = pageFetcher.fetch(url);

            Element notes = document.selectFirst(".wprm-recipe-notes");

            Elements structuredDataScripts =
                    document.select("script[type=application/ld+json]");

            for (Element script : structuredDataScripts) {

                String json = script.data();

                if (json == null || json.isBlank()) {

                    continue;

                }

                ImportedRecipe recipe;

                try {

                    recipe = structuredDataParser.parse(json);

                } catch (IllegalArgumentException e) {

                    // Not a recipe JSON-LD block.
                    // Try the next structured-data block.
                    continue;

                }

                if (recipe.getName() != null) {

                    ImportedRecipe convertedRecipe = convertStructuredRecipe(recipe, url, document);

                    validateImportedRecipe(convertedRecipe);

                    return convertedRecipe;

                }

            }

            throw new IllegalArgumentException(
                    "No recipe structured data found at URL: " + url);

        } catch (IllegalArgumentException e) {

                throw e;

        } catch (Exception e) {

            throw new IllegalArgumentException(
                    "Unable to import recipe from URL: " + url,
                    e
            );

        }

    }

    public ImportedRecipe importRecipeFromText(String text) {

        String[] lines = text.lines()
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .toArray(String[]::new);

        String name = lines[0];

        Integer servings = null;
        Integer prepMinutes = null;
        Integer cookMinutes = null;
        Integer passiveMinutes = null;
        Integer totalMinutes = null;

        List<ImportedIngredient> ingredients = new ArrayList<>();
        List<ImportedIngredientSection> ingredientSections = new ArrayList<>();

        List<ImportedStep> steps = new ArrayList<>();
        List<ImportedInstructionSection> instructionSections = new ArrayList<>();

        ImportedIngredientSection currentIngredientSection = null;
        ImportedInstructionSection currentInstructionSection = null;

        boolean readingIngredients = false;
        boolean readingMethod = false;

        for (int i = 1; i < lines.length; i++) {

            String line = lines[i];
            String heading = line.trim();

            if (heading.endsWith(":")) {

                heading = heading.substring(0, heading.length() - 1).trim();

            }

            if (heading.toLowerCase().startsWith("serves:")) {

                String value = heading.substring("serves:".length()).trim();
                servings = Integer.valueOf(value);
                continue;

            }

            if (isPrepTimeHeading(heading)) {

                prepMinutes = parseTimeValue(heading);
                continue;

            }

            if (isCookTimeHeading(heading)) {

                cookMinutes = parseTimeValue(heading);
                continue;

            }

            if (isPassiveTimeHeading(heading)) {

                passiveMinutes = parseTimeValue(heading);
                continue;

            }

            if (isTotalTimeHeading(heading)) {

                totalMinutes = parseTimeValue(heading);
                continue;

            }

            if (heading.toLowerCase().startsWith("serves")) {

                String value = heading.substring("serves".length()).trim();
                servings = Integer.valueOf(value);
                continue;

            }

            if (heading.equalsIgnoreCase("ingredients")) {

                readingIngredients = true;
                readingMethod = false;
                currentIngredientSection = null;
                continue;

            }

            if (heading.equalsIgnoreCase("method")
                    || heading.equalsIgnoreCase("instructions")) {

                readingIngredients = false;
                readingMethod = true;
                currentInstructionSection = null;
                continue;

            }

            if (readingIngredients) {

                if (looksLikeIngredient(line)
                        || !isLikelyIngredientSection(line, lines, i)) {

                    ImportedIngredient ingredient = parseIngredient(line);

                    if (currentIngredientSection != null) {

                        currentIngredientSection.getIngredients().add(ingredient);

                    } else {

                        ingredients.add(ingredient);

                    }

                } else {

                    ImportedIngredientSection section = ImportedIngredientSection.builder()
                            .name(line)
                            .ingredients(new ArrayList<>())
                            .sections(new ArrayList<>())
                            .build();

                    ingredientSections.add(section);
                    currentIngredientSection = section;

                }

                continue;

            }

            if (readingMethod) {

                if (looksLikeInstructionSection(line)) {

                    ImportedInstructionSection section = ImportedInstructionSection.builder()
                            .name(line)
                            .steps(new ArrayList<>())
                            .sections(new ArrayList<>())
                            .build();

                    instructionSections.add(section);
                    currentInstructionSection = section;

                } else {

                    ImportedStep step = ImportedStep.builder()
                            .stepNumber(currentInstructionSection == null
                                    ? steps.size() + 1
                                    : currentInstructionSection.getSteps().size() + 1)
                            .instruction(line)
                            .build();

                    if (currentInstructionSection != null) {

                        currentInstructionSection.getSteps().add(step);

                    } else {

                        steps.add(step);

                    }

                }

            }

        }

        if (passiveMinutes == null) {
            passiveMinutes = 0;
        }

        Integer activeMinutes = null;

        if (prepMinutes != null || cookMinutes != null) {

            activeMinutes = (prepMinutes == null ? 0 : prepMinutes)
                    + (cookMinutes == null ? 0 : cookMinutes);

        }

        if (totalMinutes == null) {

            totalMinutes = (activeMinutes == null ? 0 : activeMinutes)
                    + passiveMinutes;

        }

        ImportedRecipe recipe = ImportedRecipe.builder()
                .name(name)
                .servings(servings)
                .prepMinutes(prepMinutes)
                .cookMinutes(cookMinutes)
                .activeMinutes(activeMinutes)
                .passiveMinutes(passiveMinutes)
                .totalMinutes(totalMinutes)
                .ingredients(ingredients)
                .ingredientSections(ingredientSections)
                .steps(steps)
                .instructionSections(instructionSections)
                .build();

        validateImportedRecipe(recipe);

        return recipe;

    }

    public RecipeDraftResponse importRecipeDraftFromUrl(String url) {

        ImportedRecipe recipe = importRecipeFromUrl(url);

        return toDraftResponse(recipe);

    }

    public RecipeDraftResponse importRecipeDraftFromText(String text) {

        ImportedRecipe recipe = importRecipeFromText(text);

        return toDraftResponse(recipe);

    }

    private ImportedIngredient parseIngredient(String line) {

        return ingredientParser.parseIngredientLine(line);

    }

    private boolean looksLikeIngredient(String line) {

        if (looksLikeQuantifiedIngredient(line)) {

            return true;

        }

        // Examples:
        // thumb-sized piece ginger
        // small bunch coriander
        if (line.toLowerCase().startsWith("thumb-sized piece ")
                || line.toLowerCase().startsWith("small bunch ")) {

            return true;

        }

        // Examples:
        // salt to taste
        return line.toLowerCase().contains("to taste");

    }

    private boolean isLikelyIngredientSection(String line, String[] lines, int index) {

        if (looksLikeIngredient(line)) {

            return false;

        }

        if (index + 1 >= lines.length) {

            return false;

        }

        String nextLine = lines[index + 1];

        return looksLikeQuantifiedIngredient(nextLine);

    }

    private boolean looksLikeQuantifiedIngredient(String line) {

        String[] parts = line.split("\\s+", 4);

        // Examples:
        // 1 ¼ cups flour
        // 1 1/2 cups flour
        if (parts.length >= 4
                && ingredientParser.isQuantity(parts[0] + " " + parts[1])
                && ingredientParser.isUnit(parts[2])) {

            return true;

        }

        // Examples:
        // 500 g chicken
        // 2 tbsp butter
        if (parts.length >= 3
                && ingredientParser.isQuantity(parts[0])
                && ingredientParser.isUnit(parts[1])) {

            return true;

        }

        // Examples:
        // 1 onion
        // 4 eggs
        if (parts.length >= 2
                && ingredientParser.isQuantity(parts[0])) {

            return true;

        }

        // Examples:
        // 50g ground almonds
        // 400ml chicken stock
        if (parts.length >= 2
                && ingredientParser.hasAttachedQuantityAndUnit(parts[0])) {

            return true;

        }

        return false;

    }

    private boolean looksLikeInstructionSection(String line) {

        // For the current text-import format, section headings do not
        // end with punctuation, while instruction steps do.
        return !line.endsWith(".")
                && !line.endsWith("!")
                && !line.endsWith("?");

    }

    private boolean isPrepTimeHeading(String line) {

        return line.matches("(?i)^prep(?:aration)?(?:\\s+time)?\\s*:?.*\\d+\\s*(?:hours?|hrs?\\.?|minutes?|mins?\\.?)\\s*$"
        );

    }

    private boolean isCookTimeHeading(String line) {

        return line.matches(
                "(?i)^cook(?:ing)?(?:\\s+time)?\\s*:?.*\\d+\\s*(?:hours?|hrs?\\.?|minutes?|mins?\\.?)\\s*$");

    }

    private boolean isPassiveTimeHeading(String line) {

        return line.matches(
                "(?i)^(?:passive|rest(?:ing)?|marinat(?:e|ing)|chill(?:ing)?|cool(?:ing)?|" +
                "proof(?:ing)?|ris(?:e|ing)|soak(?:ing)?)\\s*(time)?\\s*:?.*\\d+\\s*(?:hours?|hrs?\\.?|minutes?|mins?\\.?)\\s*$"
        );

    }

    private boolean isTotalTimeHeading(String line) {

        return line.matches(
                "(?i)^total(?:\\s+time)?\\s*:?.*\\d+\\s*(?:hours?|hrs?\\.?|minutes?|mins?\\.?)\\s*$");

    }

    private Integer parseTime(String value) {

        Matcher matcher = Pattern.compile(
                "(?:(\\d+)\\s*(?:hours?|hrs?\\.?)\\s*)?(?:(\\d+)\\s*(?:minutes?|mins?\\.?)\\s*)?",
                Pattern.CASE_INSENSITIVE
        ).matcher(value.trim());

        if (!matcher.matches()) {

            return null;

        }

        int hours = matcher.group(1) != null
                ? Integer.parseInt(matcher.group(1))
                : 0;

        int minutes = matcher.group(2) != null
                ? Integer.parseInt(matcher.group(2))
                : 0;

        // Don't accept a string containing no time value
        if (hours == 0 && minutes == 0) {

            return null;

        }

        return hours * 60 + minutes;

    }

    private Integer parseTimeValue(String line) {

        int colonIndex = line.indexOf(':');

        if (colonIndex >= 0) {

            return parseTime(line.substring(colonIndex + 1).trim());

        }

        Matcher matcher = Pattern.compile(
                "(?i)^(?:prep(?:aration)?|cook|passive|rest(?:ing)?|marinat(?:e|ing)|" +
                        "chill(?:ing)?|cool(?:ing)?|proof(?:ing)?|ris(?:e|ing)|soak(?:ing)?|" +
                        "total)(?:\\s+time)?\\s+(.+)$"
        ).matcher(line);

        if (matcher.matches()) {

            return parseTime(matcher.group(1).trim());

        }

        return null;

    }

    private RecipeDraftResponse toDraftResponse(ImportedRecipe recipe) {

        List<ImportedIngredientResponse> ingredientResponses =
                recipe.getIngredients().stream()
                        .map(this::toIngredientResponse)
                        .toList();

        List<RecipeStepResponse> stepResponses =
                recipe.getSteps().stream()
                        .map(step -> RecipeStepResponse.builder()
                                .stepNumber(step.getStepNumber())
                                .instruction(step.getInstruction())
                                .build())
                        .toList();

        List<ImportedIngredientSectionResponse> ingredientSectionResponses =
                recipe.getIngredientSections().stream()
                        .map(this::toIngredientSectionResponse)
                        .toList();

        List<RecipeInstructionSectionResponse> instructionSectionResponses =
                recipe.getInstructionSections().stream()
                        .map(this::toInstructionSectionResponse)
                        .toList();

        return RecipeDraftResponse.builder()
                .name(recipe.getName())
                .prepMinutes(recipe.getPrepMinutes())
                .cookMinutes(recipe.getCookMinutes())
                .activeMinutes(recipe.getActiveMinutes())
                .passiveMinutes(recipe.getPassiveMinutes())
                .totalMinutes(recipe.getTotalMinutes())
                .servings(recipe.getServings())
                .difficulty(recipe.getDifficulty())
                .sourceUrl(recipe.getSourceUrl())
                .imageUrl(recipe.getImageUrl())
                .ingredients(ingredientResponses)
                .ingredientSections(ingredientSectionResponses)
                .steps(stepResponses)
                .instructionSections(instructionSectionResponses)
                .notes(recipe.getNotes())
                .categories(List.of())
                .build();

    }

    private ImportedRecipe convertStructuredRecipe(
            ImportedRecipe recipe,
            String sourceUrl,
            Document document
    ) {

        Integer prepMinutes = recipe.getPrepMinutes();
        Integer cookMinutes = recipe.getCookMinutes();
        Integer activeMinutes = recipe.getActiveMinutes();
        Integer passiveMinutes = recipe.getPassiveMinutes();
        Integer totalMinutes = recipe.getTotalMinutes();

        if (activeMinutes == null
                && (prepMinutes != null
                || cookMinutes != null)) {

            activeMinutes = (prepMinutes == null ? 0 : prepMinutes)
                    + (cookMinutes == null ? 0 : cookMinutes);
        }

        if (passiveMinutes == null) {

            passiveMinutes = 0;

        }

        if (totalMinutes == null) {

            totalMinutes = (activeMinutes == null ? 0 : activeMinutes)
                    + passiveMinutes;

        }

        List<ImportedIngredientSection> ingredientSections =
                recipe.getIngredientSections().isEmpty()
                        ? parseHtmlIngredientSections(document)
                        : recipe.getIngredientSections();

        List<ImportedIngredient> topLevelIngredients =
                new ArrayList<>(recipe.getIngredients());

        ingredientSections.forEach(section ->
                topLevelIngredients.removeIf(ingredient ->
                        section.getIngredients().stream().anyMatch(sectionIngredient ->
                                ingredient.getName().equalsIgnoreCase(sectionIngredient.getName())
                                        && Objects.equals(ingredient.getQuantity(), sectionIngredient.getQuantity())
                                        && Objects.equals(ingredient.getUnit(), sectionIngredient.getUnit())
                        )
                )
        );

        List<ImportedRecipeNote> notes = parseHtmlRecipeNotes(document);

        return ImportedRecipe.builder()
                .name(recipe.getName())
                .prepMinutes(prepMinutes)
                .cookMinutes(cookMinutes)
                .activeMinutes(activeMinutes)
                .passiveMinutes(passiveMinutes)
                .totalMinutes(totalMinutes)
                .servings(recipe.getServings())
                .difficulty(recipe.getDifficulty())
                .imageUrl(recipe.getImageUrl())
                .sourceUrl(sourceUrl)
                .notes(notes)
                .ingredients(topLevelIngredients)
                .ingredientSections(ingredientSections)
                .steps(recipe.getSteps())
                .instructionSections(recipe.getInstructionSections())
                .build();

    }

    private void validateImportedRecipe(ImportedRecipe recipe) {

        boolean hasIngredients =
                (recipe.getIngredients() != null
                    && !recipe.getIngredients().isEmpty())
                || hasIngredients(recipe.getIngredientSections());

        boolean hasSteps =
                (recipe.getSteps() != null
                    && !recipe.getSteps().isEmpty())
                || (recipe.getInstructionSections() != null
                    && !recipe.getInstructionSections().isEmpty());

        if (!hasIngredients) {

            throw new IllegalArgumentException(
                    "Recipe must contain at least one ingredient"
            );

        }

        if (!hasSteps) {

            throw new IllegalArgumentException(
                    "Recipe must contain at least one step"
            );

        }

    }

    private boolean hasIngredients(List<ImportedIngredientSection> sections) {

        if (sections == null) {

            return false;

        }

        for (ImportedIngredientSection section : sections) {

            if (section.getIngredients() != null
                    && !section.getIngredients().isEmpty()) {

                return true;

            }

            if (hasIngredients(section.getSections())) {

                return true;

            }

        }

        return false;

    }

    private ImportedIngredientResponse toIngredientResponse(
            ImportedIngredient ingredient) {

        return ImportedIngredientResponse.builder()
                .ingredientId(null)
                .ingredientName(ingredient.getName())
                .quantity(ingredient.getQuantity())
                .unit(ingredient.getUnit())
                .alternativeQuantity(ingredient.getAlternativeQuantity())
                .alternativeUnit(ingredient.getAlternativeUnit())
                .preparation(ingredient.getPreparation())
                .note(ingredient.getNote())
                .optional(ingredient.getOptional())
                .substitutions(ingredient.getSubstitutions() == null
                        ? List.of()
                        : ingredient.getSubstitutions().stream()
                                .map(substitution -> ImportedIngredientSubstitutionResponse.builder()
                                        .ingredientName(substitution.getName())
                                        .quantity(substitution.getQuantity())
                                        .unit(substitution.getUnit())
                                        .preparation(substitution.getPreparation())
                                        .note(substitution.getNote())
                                        .build())
                                .toList())
                .build();

    }

    private ImportedIngredientSectionResponse toIngredientSectionResponse(
            ImportedIngredientSection section) {

        return ImportedIngredientSectionResponse.builder()
                .name(section.getName())
                .ingredients(section.getIngredients().stream()
                        .map(this::toIngredientResponse)
                        .toList()
                )
                .sections(section.getSections().stream()
                        .map(this::toIngredientSectionResponse)
                        .toList()
                )
                .build();

    }

    private RecipeInstructionSectionResponse toInstructionSectionResponse(
            ImportedInstructionSection section) {

        return RecipeInstructionSectionResponse.builder()
                .name(section.getName())
                .steps(section.getSteps().stream()
                        .map(step -> RecipeStepResponse.builder()
                                .stepNumber(step.getStepNumber())
                                .instruction(step.getInstruction())
                                .build())
                        .toList()
                )
                .sections(section.getSections().stream()
                        .map(this::toInstructionSectionResponse)
                        .toList()
                )
                .build();

    }

    private List<ImportedIngredient> parseHtmlIngredientGroup(Element group) {

        List<ImportedIngredient> ingredients = new ArrayList<>();

        for (Element element : group.select(".wprm-recipe-ingredient")) {

            String ingredientText = element.text()
                    .replaceFirst("^▢\\s*", "")
                    .trim();

            if (!ingredientText.isEmpty()) {

                ingredients.add(parseIngredient(ingredientText));

            }

        }

        return ingredients;

    }

    private List<ImportedIngredientSection> parseHtmlIngredientSections(Document document) {

        List<ImportedIngredientSection> sections = new ArrayList<>();

        Elements groups = document.select(".wprm-recipe-ingredient-group");

        for (Element group : groups) {

            Element heading = group.selectFirst(".wprm-recipe-ingredient-group-name");

            // Ignore groups without a heading
            if (heading == null) {

                continue;

            }

            ImportedIngredientSection section = ImportedIngredientSection.builder()
                    .name(heading.text().trim())
                    .ingredients(parseHtmlIngredientGroup(group))
                    .sections(new ArrayList<>())
                    .build();

            sections.add(section);

        }

        return sections;

    }

    private List<ImportedRecipeNote> parseHtmlRecipeNotes(Document document) {

        List<ImportedRecipeNote> notes = new ArrayList<>();

        Element notesElement = document.selectFirst(".wprm-recipe-notes");

        if (notesElement == null) {

            return notes;

        }

        ImportedRecipeNote currentNote = null;

        for (Element paragraph : notesElement.select("span[style*=display: block]")) {

            List<ImportedRecipeNoteSegment> segments = new ArrayList<>();

            for (Node child : paragraph.childNodes()) {

                parseNoteNode(child, segments, false, false, null);

            }

            cleanNoteSegments(segments);

            if (segments.isEmpty()) {

                continue;

            }

            Matcher matcher = Pattern.compile("^\\s*(\\d+)\\.\\s*")
                    .matcher(segments.get(0).getText());

            if (matcher.find()) {

                currentNote = ImportedRecipeNote.builder()
                        .number(Integer.valueOf(matcher.group(1)))
                        .content(new ArrayList<>())
                        .build();

                notes.add(currentNote);

                segments.get(0).setText(
                        segments.get(0).getText().substring(matcher.end())
                );

            }

            if (currentNote != null) {

                if (!currentNote.getContent().isEmpty()) {

                    currentNote.getContent().add(
                            ImportedRecipeNoteSegment.builder()
                                    .text("\n\n")
                                    .build()
                    );

                }

                currentNote.getContent().addAll(segments);

            }

        }

        return notes;

    }

    private void parseNoteNode(
            Node node,
            List<ImportedRecipeNoteSegment> segments,
            boolean bold,
            boolean italic,
            String linkUrl
    ) {

        if (node instanceof TextNode textNode) {

            String text = textNode.getWholeText()
                    .replace('\u00a0', ' ');

            if (!text.isEmpty()) {

                segments.add(ImportedRecipeNoteSegment.builder()
                        .text(text)
                        .bold(bold ? true : null)
                        .italic(italic ? true : null)
                        .linkUrl(linkUrl)
                        .build());

            }

            return;

        }

        if (!(node instanceof Element element)) {

            return;

        }

        if (element.normalName().equals("br")) {

            segments.add(ImportedRecipeNoteSegment.builder()
                    .text("\n")
                    .build());

            return;

        }

        boolean childBold = bold || element.normalName().equals("strong")
                || element.normalName().equals("b");

        boolean childItalic = italic || element.normalName().equals("em")
                || element.normalName().equals("i");

        String childLink = element.normalName().equals("a")
                ? element.absUrl("href")
                : linkUrl;

        for (Node child : element.childNodes()) {

            parseNoteNode(child, segments, childBold, childItalic, childLink);

        }

    }

    private void cleanNoteSegments(List<ImportedRecipeNoteSegment> segments) {

        for (ImportedRecipeNoteSegment segment : segments) {

            String text = segment.getText()
                    .replace('\u00a0', ' ')
                    .replaceAll("[ \t]+", " ")
                    .replaceAll(" *\n *", "\n")
                    .trim();

            segment.setText(text);

        }

        segments.removeIf(segment -> segment.getText().isEmpty());

    }

}
