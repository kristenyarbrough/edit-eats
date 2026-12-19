package io.github.kristenyarbrough.edit_eats.domain;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "recipe_ingredient")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecipeIngredient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "recipe_id")
    private Recipe recipe;

    @ManyToOne(optional = false)
    @JoinColumn(name = "ingredient_id")
    private Ingredient ingredient;

    @Column(precision = 10, scale = 4)
    private BigDecimal quantity;

    @Enumerated(EnumType.STRING)
    private Unit unit;

    @Column(precision = 10, scale = 4)
    private BigDecimal alternativeQuantity;

    @Enumerated(EnumType.STRING)
    private Unit alternativeUnit;

    private String preparation;

    private String note;

    @Column(nullable = false)
    @Builder.Default
    private Boolean optional = false;

    @ManyToOne
    @JoinColumn(name = "section_id")
    private RecipeIngredientSection section;

    @OneToMany(
            mappedBy = "recipeIngredient",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @Builder.Default
    private List<RecipeIngredientSubstitution> substitutions = new ArrayList<>();

}
