package com.nutriscope.service;

import com.nutriscope.domain.ActivityLevel;
import com.nutriscope.domain.Goal;
import com.nutriscope.domain.Sex;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ProfileUpdate(@Min(13) @Max(100) int age, @NotNull Sex sex,
                            @DecimalMin("120") @DecimalMax("230") double heightCm,
                            @DecimalMin("30") @DecimalMax("300") double weightKg,
                            @NotNull ActivityLevel activityLevel, @NotNull Goal goal) {
}
