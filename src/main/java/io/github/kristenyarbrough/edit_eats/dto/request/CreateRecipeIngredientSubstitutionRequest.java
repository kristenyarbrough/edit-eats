package io.github.kristenyarbrough.edit_eats.dto.request;

import io.github.kristenyarbrough.edit_eats.domain.Unit;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreateRecipeIngredientSubstitutionRequest {

    private String name;

    private BigDecimal quantity;

    private Unit unit;

    private String preparation;

    private String note;

}
