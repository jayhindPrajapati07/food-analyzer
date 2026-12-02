package com.nutriscope.domain;

public enum Goal {
    LOSE(-500, 2.0), MAINTAIN(0, 1.6), GAIN(300, 1.8);

    private final int calorieAdjustment;
    private final double proteinPerKg;

    Goal(int calorieAdjustment, double proteinPerKg) {
        this.calorieAdjustment = calorieAdjustment;
        this.proteinPerKg = proteinPerKg;
    }

    public int calorieAdjustment() {
        return calorieAdjustment;
    }

    public double proteinPerKg() {
        return proteinPerKg;
    }
}
