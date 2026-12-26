package io.github.kristenyarbrough.edit_eats.dto.request;

import io.github.kristenyarbrough.edit_eats.domain.Unit;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreateRecipeIngredientSubstitutionRequest {

    @NotNull(message = "Substitution ingredient is required")
    private Long ingredientId;

    private BigDecimal quantity;

    private Unit unit;

    private String preparation;

    private String note;

}
