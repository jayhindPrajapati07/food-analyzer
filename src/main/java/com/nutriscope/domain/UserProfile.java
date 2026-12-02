package com.nutriscope.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;

/** Single-user app: one profile row with id 1. */
@Entity
public class UserProfile {

    public static final long SINGLETON_ID = 1L;

    @Id
    private Long id = SINGLETON_ID;
    private int age = 30;
    @Enumerated(EnumType.STRING)
    private Sex sex = Sex.MALE;
    private double heightCm = 172;
    private double weightKg = 70;
    @Enumerated(EnumType.STRING)
    private ActivityLevel activityLevel = ActivityLevel.LIGHT;
    @Enumerated(EnumType.STRING)
    private Goal goal = Goal.MAINTAIN;

    public void update(int age, Sex sex, double heightCm, double weightKg, ActivityLevel activityLevel, Goal goal) {
        this.age = age;
        this.sex = sex;
        this.heightCm = heightCm;
        this.weightKg = weightKg;
        this.activityLevel = activityLevel;
        this.goal = goal;
    }

    public Long getId() { return id; }
    public int getAge() { return age; }
    public Sex getSex() { return sex; }
    public double getHeightCm() { return heightCm; }
    public double getWeightKg() { return weightKg; }
    public ActivityLevel getActivityLevel() { return activityLevel; }
    public Goal getGoal() { return goal; }
}
