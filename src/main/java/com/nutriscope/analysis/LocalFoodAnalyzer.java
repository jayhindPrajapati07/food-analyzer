package com.nutriscope.analysis;

import com.nutriscope.analysis.LocalFoodDatabase.FoodRecord;
import com.nutriscope.nutrition.ItemNutrition;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Offline analyser: splits a text description into parts ("2 rotis, dal and 150g paneer"), reads the
 * quantity and unit of each part, and looks the food up in {@link LocalFoodDatabase}.
 */
@Component
public class LocalFoodAnalyzer implements FoodAnalyzer {

    private static final Pattern SPLIT = Pattern.compile("\\s*(?:,|;|\\+|\\n|\\band\\b|\\bwith\\b|&)\\s*");
    private static final Pattern QTY = Pattern.compile(
            "^(\\d+(?:\\.\\d+)?(?:/\\d+)?|a|an|one|two|three|four|five|six|half|quarter)\\s*"
                    + "(g|gm|gms|gram|grams|kg|ml|l|cups?|bowls?|plates?|tbsp|tablespoons?|tsp|teaspoons?|"
                    + "slices?|pieces?|pcs|glass(?:es)?|servings?|handfuls?|scoops?)?\\b\\s*(?:of\\s+)?(.*)$");
    private static final Map<String, Double> WORDS = Map.of("a", 1.0, "an", 1.0, "one", 1.0, "two", 2.0,
            "three", 3.0, "four", 4.0, "five", 5.0, "six", 6.0, "half", 0.5, "quarter", 0.25);

    private final LocalFoodDatabase db;

    public LocalFoodAnalyzer(LocalFoodDatabase db) {
        this.db = db;
    }

    @Override
    public String source() {
        return "DATABASE";
    }

    @Override
    public AnalysisDraft analyze(String description, ImageInput image) {
        if (description == null || description.isBlank()) {
            throw new AnalysisException("Describe the meal in text - photo analysis needs the AI analyser.");
        }
        List<ItemNutrition> items = new ArrayList<>();
        List<String> unrecognized = new ArrayList<>();
        for (String part : SPLIT.split(description.trim())) {
            if (part.isBlank()) continue;
            parsePart(part.trim()).ifPresentOrElse(items::add, () -> unrecognized.add(part.trim()));
        }
        String notes = unrecognized.isEmpty()
                ? "Estimated from the built-in food database using typical portions."
                : "Not in the built-in database: " + String.join(", ", unrecognized)
                  + ". Add them manually or enable AI analysis.";
        String confidence = unrecognized.isEmpty() ? "MEDIUM" : "LOW";
        String mealName = items.isEmpty() ? "Meal" : items.stream().limit(3)
                .map(i -> capitalize(i.name())).reduce((a, b) -> a + ", " + b).orElse("Meal");
        return new AnalysisDraft(mealName, items, confidence, notes, unrecognized);
    }

    Optional<ItemNutrition> parsePart(String part) {
        String text = part.toLowerCase(Locale.ROOT);
        Matcher m = QTY.matcher(text);
        boolean hasQty = m.matches();
        double qty = hasQty ? parseQty(m.group(1)) : 1;
        String unit = hasQty ? m.group(2) : null;
        String foodText = hasQty ? m.group(3) : text;
        Optional<FoodRecord> match = db.match(foodText).or(() -> db.match(text));
        if (match.isEmpty()) {
            return Optional.empty();
        }
        FoodRecord food = match.get();
        double grams = gramsFor(food, qty, unit);
        String portion;
        if (unit == null || isServingUnit(unit)) {
            String label = food.servingLabel();
            portion = fmt(qty) + " " + label + (qty > 1 && !label.endsWith("s") ? "s" : "");
        } else {
            portion = fmt(qty) + " " + unit;
        }
        return Optional.of(toItem(food, grams, portion));
    }

    public static ItemNutrition toItem(FoodRecord f, double grams, String portion) {
        double k = grams / 100.0;
        return new ItemNutrition(capitalize(f.name()), portion, Math.round(grams),
                Math.round(f.kcal() * k), r1(f.protein() * k), r1(f.carbs() * k), r1(f.fat() * k),
                r1(f.fiber() * k), r1(f.sugar() * k), Math.round(f.sodiumMg() * k), f.processing());
    }

    private static double gramsFor(FoodRecord food, double qty, String unit) {
        if (unit == null) return qty * food.servingG();
        String u = unit.replaceAll("s$", "");
        return switch (u) {
            case "g", "gm", "gram" -> qty;
            case "kg" -> qty * 1000;
            case "ml" -> qty;
            case "l" -> qty * 1000;
            case "tbsp", "tablespoon" -> qty * 15;
            case "tsp", "teaspoon" -> qty * 5;
            case "cup" -> qty * ("cup".equals(food.servingLabel()) ? food.servingG() : 200);
            case "bowl" -> qty * ("bowl".equals(food.servingLabel()) ? food.servingG() : 250);
            case "plate" -> qty * ("plate".equals(food.servingLabel()) ? food.servingG() : 300);
            case "glas", "glass", "glasse" -> qty * 250;
            case "handful" -> qty * 28;
            default -> qty * food.servingG(); // slice, piece, serving, scoop
        };
    }

    private static boolean isServingUnit(String unit) {
        return unit.startsWith("piece") || unit.equals("pcs") || unit.startsWith("serving");
    }

    private static double parseQty(String s) {
        if (WORDS.containsKey(s)) return WORDS.get(s);
        if (s.contains("/")) {
            String[] p = s.split("/");
            return Double.parseDouble(p[0]) / Double.parseDouble(p[1]);
        }
        return Double.parseDouble(s);
    }

    private static String fmt(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(Math.round(v * 100) / 100.0);
    }

    private static double r1(double v) {
        return Math.round(v * 10) / 10.0;
    }

    static String capitalize(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
