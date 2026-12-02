package com.nutriscope.service;

import com.nutriscope.domain.MealType;
import com.nutriscope.nutrition.ItemNutrition;
import com.nutriscope.nutrition.Nutrients;
import java.time.LocalDateTime;
import java.util.List;

public record MealResponse(Long id, MealType mealType, LocalDateTime loggedAt, String mealName, String description,
                           String source, String confidence, List<ItemNutrition> items, Nutrients totals, int score,
                           String grade, List<String> insights) {
}
