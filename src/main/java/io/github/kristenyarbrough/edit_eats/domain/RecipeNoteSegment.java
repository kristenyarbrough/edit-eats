package io.github.kristenyarbrough.edit_eats.domain;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "recipe_note_segment")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecipeNoteSegment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "recipe_note_id")
    private RecipeNote recipeNote;

    @Column(columnDefinition = "TEXT")
    private String text;

    @Column(nullable = false)
    @Builder.Default
    private Boolean bold = false;

    @Column(nullable = false)
    @Builder.Default
    private Boolean italic = false;

    private String linkUrl;

    @Column(nullable = false)
    private Integer displayOrder;

}
