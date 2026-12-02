package com.nutriscope.nutrition;

import static org.assertj.core.api.Assertions.assertThat;

import com.nutriscope.domain.ActivityLevel;
import com.nutriscope.domain.Goal;
import com.nutriscope.domain.Sex;
import com.nutriscope.domain.UserProfile;
import org.junit.jupiter.api.Test;

class TargetCalculatorTest {

    @Test
    void mifflinStJeorWithActivityAndGoal() {
        UserProfile p = new UserProfile();
        p.update(30, Sex.MALE, 180, 80, ActivityLevel.MODERATE, Goal.LOSE);

        Targets t = new TargetCalculator().targetsFor(p);

        // BMR = 800 + 1125 - 150 + 5 = 1780; TDEE = 1780 * 1.55 = 2759; -500 => 2259
        assertThat(t.bmr()).isEqualTo(1780);
        assertThat(t.tdee()).isEqualTo(2759);
        assertThat(t.calories()).isEqualTo(2259);
        assertThat(t.proteinG()).isEqualTo(160);
        int macroKcal = t.proteinG() * 4 + t.carbsG() * 4 + t.fatG() * 9;
        assertThat(macroKcal).isBetween(t.calories() - 10, t.calories() + 10);
    }

    @Test
    void neverBelowFloor() {
        UserProfile p = new UserProfile();
        p.update(70, Sex.FEMALE, 145, 40, ActivityLevel.SEDENTARY, Goal.LOSE);
        assertThat(new TargetCalculator().targetsFor(p).calories()).isEqualTo(1200);
    }
}
