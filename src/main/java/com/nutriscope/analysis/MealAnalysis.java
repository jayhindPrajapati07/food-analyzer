package com.nutriscope.analysis;

import com.nutriscope.nutrition.ItemNutrition;
import com.nutriscope.nutrition.Nutrients;
import java.util.List;

/** Analysis preview returned to the client before the meal is logged. */
public record MealAnalysis(String mealName, List<ItemNutrition> items, Nutrients totals, int score, String grade,
                           List<String> insights, String source, String confidence, String notes,
                           List<String> unrecognized) {
}
