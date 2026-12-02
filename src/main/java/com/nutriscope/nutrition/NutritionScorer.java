package com.nutriscope.nutrition;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Deterministic food quality score so that meals analysed by the AI and by the local database are
 * judged on the same scale. Rewards protein density, fibre and whole foods; penalises added sugar,
 * excess sodium and ultra-processed foods.
 */
@Component
public class NutritionScorer {

    public FoodScore score(List<ItemNutrition> items) {
        Nutrients n = Nutrients.sum(items);
        List<String> insights = new ArrayList<>();
        if (n.calories() < 1) {
            return new FoodScore(0, "N/A", List.of("No calories detected."));
        }
        double kcalK = n.calories() / 1000.0;
        double score = 50;

        double proteinShare = n.proteinG() * 4 / n.calories();
        score += clamp(proteinShare / 0.25, 0, 1) * 15;
        if (proteinShare >= 0.25) insights.add("Great protein density (" + pct(proteinShare) + " of calories).");
        else if (proteinShare < 0.12) insights.add("Low in protein - add eggs, dal, paneer, chicken or yogurt.");

        double fiberPer1000 = n.fiberG() / kcalK;
        score += clamp(fiberPer1000 / 14.0, 0, 1) * 15;
        if (fiberPer1000 >= 14) insights.add("High in fibre.");
        else if (fiberPer1000 < 5) insights.add("Low in fibre - vegetables, legumes or whole grains would help.");

        double sugarShare = n.sugarG() * 4 / n.calories();
        if (sugarShare > 0.10) {
            score -= clamp((sugarShare - 0.10) / 0.25, 0, 1) * 15;
            insights.add("Sugar makes up " + pct(sugarShare) + " of calories.");
        }

        double sodiumPer1000 = n.sodiumMg() / kcalK;
        if (sodiumPer1000 > 1500) {
            score -= clamp((sodiumPer1000 - 1500) / 1500, 0, 1) * 10;
            insights.add("High in sodium (" + Math.round(n.sodiumMg()) + " mg).");
        }

        double processingPoints = 0;
        double ultraKcal = 0;
        for (ItemNutrition item : items) {
            double w = item.calories() / n.calories();
            processingPoints += w * switch (item.processing()) {
                case WHOLE -> 20;
                case MINIMAL -> 10;
                case PROCESSED -> -5;
                case ULTRA_PROCESSED -> -20;
            };
            if (item.processing() == Processing.ULTRA_PROCESSED) ultraKcal += item.calories();
        }
        score += processingPoints;
        if (ultraKcal / n.calories() > 0.4) insights.add("Mostly ultra-processed foods.");
        else if (processingPoints >= 12) insights.add("Built mainly from whole or minimally processed foods.");

        int finalScore = (int) Math.round(clamp(score, 0, 100));
        return new FoodScore(finalScore, FoodScore.gradeFor(finalScore), insights);
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static String pct(double share) {
        return Math.round(share * 100) + "%";
    }
}
