package com.nutriscope.nutrition;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/** One food item with nutrients for the portion eaten (not per 100 g). */
public record ItemNutrition(
        @NotBlank String name,
        String portion,
        @PositiveOrZero double grams,
        @PositiveOrZero double calories,
        @PositiveOrZero double proteinG,
        @PositiveOrZero double carbsG,
        @PositiveOrZero double fatG,
        @PositiveOrZero double fiberG,
        @PositiveOrZero double sugarG,
        @PositiveOrZero double sodiumMg,
        @NotNull Processing processing) {

    public Nutrients nutrients() {
        return new Nutrients(calories, proteinG, carbsG, fatG, fiberG, sugarG, sodiumMg);
    }
}
