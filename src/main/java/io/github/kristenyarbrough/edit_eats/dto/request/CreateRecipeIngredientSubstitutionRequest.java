package io.github.kristenyarbrough.edit_eats.dto.request;

import io.github.kristenyarbrough.edit_eats.domain.Unit;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreateRecipeIngredientSubstitutionRequest {

    @NotBlank(message = "Substitution name is required")
    private String name;

    private BigDecimal quantity;

    private Unit unit;

    private String preparation;

    private String note;

}
