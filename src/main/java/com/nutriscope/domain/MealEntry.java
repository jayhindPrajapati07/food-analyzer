package com.nutriscope.domain;

import com.nutriscope.nutrition.ItemNutrition;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
public class MealEntry {

    @Id
    @GeneratedValue
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MealType mealType;

    @Column(nullable = false)
    private LocalDateTime loggedAt;

    private String mealName;

    @Column(length = 2000)
    private String description;

    /** "AI" or "DATABASE": which analyser produced the estimate. */
    private String source;

    private String confidence;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "meal_item", joinColumns = @JoinColumn(name = "meal_id"))
    @OrderColumn(name = "position")
    private List<FoodItem> items = new ArrayList<>();

    protected MealEntry() {
    }

    public MealEntry(MealType mealType, LocalDateTime loggedAt) {
        this.mealType = mealType;
        this.loggedAt = loggedAt;
    }

    public void update(MealType mealType, LocalDateTime loggedAt, String mealName, String description, String source,
                       String confidence, List<ItemNutrition> newItems) {
        this.mealType = mealType;
        this.loggedAt = loggedAt;
        this.mealName = mealName;
        this.description = description;
        this.source = source;
        this.confidence = confidence;
        this.items.clear();
        newItems.forEach(i -> this.items.add(FoodItem.from(i)));
    }

    public List<ItemNutrition> itemNutrition() {
        return items.stream().map(FoodItem::toNutrition).toList();
    }

    public Long getId() { return id; }
    public MealType getMealType() { return mealType; }
    public LocalDateTime getLoggedAt() { return loggedAt; }
    public String getMealName() { return mealName; }
    public String getDescription() { return description; }
    public String getSource() { return source; }
    public String getConfidence() { return confidence; }
}
