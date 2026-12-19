package io.github.kristenyarbrough.edit_eats.dto.request;

import com.fasterxml.jackson.annotation.JsonSetter;
import io.github.kristenyarbrough.edit_eats.constants.ValidationConstants;
import io.github.kristenyarbrough.edit_eats.domain.Unit;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
public class CreateRecipeIngredientRequest {

    @NotNull
    private Long ingredientId;

    @DecimalMin(value = ValidationConstants.MIN_RECIPE_QUANTITY)
    private BigDecimal quantity;

    private Unit unit;

    @DecimalMin(value = ValidationConstants.MIN_RECIPE_QUANTITY)
    private BigDecimal alternativeQuantity;

    private Unit alternativeUnit;

    private String preparation;

    private String note;

    private Boolean optional = false;

    @JsonSetter("optional")
    public void setOptional(Boolean optional) {
        this.optional = optional != null ? optional : false;
    }

    @Valid
    private List<CreateRecipeIngredientSubstitutionRequest> substitutions = new ArrayList<>();

}
