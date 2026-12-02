package com.nutriscope.nutrition;

import com.nutriscope.domain.Sex;
import com.nutriscope.domain.UserProfile;
import org.springframework.stereotype.Component;

/** Mifflin-St Jeor BMR x activity multiplier, adjusted for the goal, then split into macros. */
@Component
public class TargetCalculator {

    private static final int MIN_CALORIES = 1200;

    public Targets targetsFor(UserProfile p) {
        double bmr = 10 * p.getWeightKg() + 6.25 * p.getHeightCm() - 5 * p.getAge()
                + (p.getSex() == Sex.MALE ? 5 : -161);
        double tdee = bmr * p.getActivityLevel().multiplier();
        int calories = (int) Math.max(MIN_CALORIES, Math.round(tdee + p.getGoal().calorieAdjustment()));

        int protein = (int) Math.round(p.getWeightKg() * p.getGoal().proteinPerKg());
        int fat = (int) Math.round(calories * 0.28 / 9);
        int carbs = (int) Math.max(0, Math.round((calories - protein * 4 - fat * 9) / 4.0));
        int fiber = (int) Math.round(calories / 1000.0 * 14);
        int sugar = (int) Math.round(calories * 0.10 / 4);
        return new Targets(calories, protein, carbs, fat, fiber, sugar, 2300, (int) Math.round(bmr),
                (int) Math.round(tdee));
    }
}
