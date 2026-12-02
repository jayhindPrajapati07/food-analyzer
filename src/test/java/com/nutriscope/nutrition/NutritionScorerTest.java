package com.nutriscope.nutrition;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class NutritionScorerTest {

    private final NutritionScorer scorer = new NutritionScorer();

    private static ItemNutrition item(double kcal, double p, double c, double f, double fiber, double sugar,
                                      double sodium, Processing proc) {
        return new ItemNutrition("x", null, 100, kcal, p, c, f, fiber, sugar, sodium, proc);
    }

    @Test
    void wholeFoodHighProteinMealScoresHigh() {
        FoodScore s = scorer.score(List.of(
                item(250, 31, 0, 5, 0, 0, 120, Processing.WHOLE),        // chicken
                item(230, 18, 40, 1, 16, 4, 300, Processing.WHOLE)));    // dal
        assertThat(s.score()).isGreaterThanOrEqualTo(80);
        assertThat(s.grade()).isEqualTo("Excellent");
    }

    @Test
    void sugaryUltraProcessedSnackScoresLow() {
        FoodScore s = scorer.score(List.of(item(214, 3, 24, 12, 1, 21, 80, Processing.ULTRA_PROCESSED)));
        assertThat(s.score()).isLessThan(45);
        assertThat(s.grade()).isEqualTo("Poor");
        assertThat(s.insights()).anyMatch(i -> i.contains("Sugar"));
    }

    @Test
    void emptyMeal() {
        assertThat(scorer.score(List.of()).grade()).isEqualTo("N/A");
    }
}
