package com.nutriscope.analysis;

import com.nutriscope.nutrition.ItemNutrition;
import java.util.List;

/** Raw output of an analyser before scoring and totals are added. */
public record AnalysisDraft(String mealName, List<ItemNutrition> items, String confidence, String notes,
                            List<String> unrecognized) {
}
