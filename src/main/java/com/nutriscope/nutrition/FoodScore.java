package com.nutriscope.nutrition;

import java.util.List;

/** 0-100 food quality score with a grade label and plain-language reasons. */
public record FoodScore(int score, String grade, List<String> insights) {

    public static String gradeFor(int score) {
        if (score >= 80) return "Excellent";
        if (score >= 65) return "Good";
        if (score >= 45) return "Fair";
        return "Poor";
    }
}
