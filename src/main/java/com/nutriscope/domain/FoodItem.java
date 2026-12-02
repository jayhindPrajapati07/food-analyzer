package com.nutriscope.domain;

import com.nutriscope.nutrition.ItemNutrition;
import com.nutriscope.nutrition.Processing;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

@Embeddable
public class FoodItem {

    private String name;
    private String portion;
    private double grams;
    private double calories;
    private double proteinG;
    private double carbsG;
    private double fatG;
    private double fiberG;
    private double sugarG;
    private double sodiumMg;

    @Enumerated(EnumType.STRING)
    private Processing processing;

    protected FoodItem() {
    }

    public static FoodItem from(ItemNutrition i) {
        FoodItem f = new FoodItem();
        f.name = i.name();
        f.portion = i.portion();
        f.grams = i.grams();
        f.calories = i.calories();
        f.proteinG = i.proteinG();
        f.carbsG = i.carbsG();
        f.fatG = i.fatG();
        f.fiberG = i.fiberG();
        f.sugarG = i.sugarG();
        f.sodiumMg = i.sodiumMg();
        f.processing = i.processing();
        return f;
    }

    public ItemNutrition toNutrition() {
        return new ItemNutrition(name, portion, grams, calories, proteinG, carbsG, fatG, fiberG, sugarG, sodiumMg,
                processing);
    }
}
