package com.nutriscope.nutrition;

/** Daily targets. sugarG and sodiumMg are upper limits, the rest are goals. */
public record Targets(int calories, int proteinG, int carbsG, int fatG, int fiberG, int sugarG, int sodiumMg,
                      int bmr, int tdee) {
}
