package com.nutriscope.nutrition;

import java.util.Collection;

/** Aggregated nutrient amounts. Calories in kcal, sodium in mg, everything else in grams. */
public record Nutrients(double calories, double proteinG, double carbsG, double fatG,
                        double fiberG, double sugarG, double sodiumMg) {

    public static final Nutrients ZERO = new Nutrients(0, 0, 0, 0, 0, 0, 0);

    public Nutrients plus(Nutrients o) {
        return new Nutrients(calories + o.calories, proteinG + o.proteinG, carbsG + o.carbsG,
                fatG + o.fatG, fiberG + o.fiberG, sugarG + o.sugarG, sodiumMg + o.sodiumMg);
    }

    public Nutrients scale(double factor) {
        return new Nutrients(calories * factor, proteinG * factor, carbsG * factor, fatG * factor,
                fiberG * factor, sugarG * factor, sodiumMg * factor);
    }

    public Nutrients rounded() {
        return new Nutrients(Math.round(calories), r1(proteinG), r1(carbsG), r1(fatG), r1(fiberG), r1(sugarG),
                Math.round(sodiumMg));
    }

    public static Nutrients sum(Collection<ItemNutrition> items) {
        return items.stream().map(ItemNutrition::nutrients).reduce(ZERO, Nutrients::plus);
    }

    static double r1(double v) {
        return Math.round(v * 10) / 10.0;
    }
}
