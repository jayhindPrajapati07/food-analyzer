package com.nutriscope.service;

import com.nutriscope.domain.MealType;
import com.nutriscope.nutrition.ItemNutrition;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;

/**
 * A meal to log, usually the (possibly user-edited) items from an analysis preview. Totals and score are
 * always recomputed on the server from the items.
 */
public record MealRequest(@NotNull MealType mealType, LocalDateTime loggedAt, @Size(max = 200) String mealName,
                          @Size(max = 2000) String description, @Size(max = 20) String source,
                          @Size(max = 20) String confidence, @NotEmpty List<@Valid ItemNutrition> items) {
}
