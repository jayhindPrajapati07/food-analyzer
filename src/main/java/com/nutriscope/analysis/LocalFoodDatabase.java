package com.nutriscope.analysis;

import com.nutriscope.nutrition.Processing;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/** Built-in per-100 g nutrition table loaded from classpath:data/foods.csv. */
@Component
public class LocalFoodDatabase {

    /** Nutrients per 100 g, plus the typical serving size. */
    public record FoodRecord(String name, List<String> aliases, double kcal, double protein, double carbs, double fat,
                             double fiber, double sugar, double sodiumMg, double servingG, String servingLabel,
                             Processing processing) {
    }

    private record Alias(String text, FoodRecord food) {
    }

    private final List<FoodRecord> foods = new ArrayList<>();
    /** All names and aliases, longest first so "brown rice" wins over "rice". */
    private final List<Alias> aliases = new ArrayList<>();

    public LocalFoodDatabase() {
        try (var reader = new BufferedReader(new InputStreamReader(
                new ClassPathResource("data/foods.csv").getInputStream(), StandardCharsets.UTF_8))) {
            reader.lines()
                    .filter(l -> !l.isBlank() && !l.startsWith("#"))
                    .map(LocalFoodDatabase::parse)
                    .forEach(foods::add);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot load food database", e);
        }
        for (FoodRecord f : foods) {
            aliases.add(new Alias(f.name(), f));
            f.aliases().forEach(a -> aliases.add(new Alias(a, f)));
        }
        aliases.sort(Comparator.comparingInt((Alias a) -> a.text().length()).reversed());
    }

    private static FoodRecord parse(String line) {
        String[] c = line.split("\\|");
        if (c.length != 12) {
            throw new IllegalStateException("Bad foods.csv row: " + line);
        }
        List<String> al = c[1].isBlank() ? List.of()
                : List.of(c[1].toLowerCase(Locale.ROOT).split(";"));
        return new FoodRecord(c[0].trim().toLowerCase(Locale.ROOT), al, d(c[2]), d(c[3]), d(c[4]), d(c[5]), d(c[6]),
                d(c[7]), d(c[8]), d(c[9]), c[10].trim(), Processing.parse(c[11]));
    }

    private static double d(String s) {
        return Double.parseDouble(s.trim());
    }

    /** Finds the food whose longest name or alias appears in the text as whole words. */
    public Optional<FoodRecord> match(String text) {
        String t = " " + text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9 ]", " ").replaceAll("\\s+", " ") + " ";
        return aliases.stream()
                .filter(a -> t.contains(" " + a.text() + " "))
                .map(Alias::food)
                .findFirst();
    }

    public List<FoodRecord> search(String query, int limit) {
        String q = query == null ? "" : query.toLowerCase(Locale.ROOT).trim();
        return foods.stream()
                .filter(f -> q.isEmpty() || f.name().contains(q) || f.aliases().stream().anyMatch(a -> a.contains(q)))
                .limit(limit)
                .toList();
    }

    public int size() {
        return foods.size();
    }
}
