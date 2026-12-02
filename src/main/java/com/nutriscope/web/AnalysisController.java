package com.nutriscope.web;

import com.nutriscope.analysis.AnalysisService;
import com.nutriscope.analysis.ImageInput;
import com.nutriscope.analysis.LocalFoodAnalyzer;
import com.nutriscope.analysis.LocalFoodDatabase;
import com.nutriscope.analysis.MealAnalysis;
import com.nutriscope.nutrition.FoodScore;
import com.nutriscope.nutrition.ItemNutrition;
import com.nutriscope.nutrition.NutritionScorer;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
public class AnalysisController {

    private final AnalysisService analysis;
    private final LocalFoodDatabase db;
    private final NutritionScorer scorer;

    public AnalysisController(AnalysisService analysis, LocalFoodDatabase db, NutritionScorer scorer) {
        this.analysis = analysis;
        this.db = db;
        this.scorer = scorer;
    }

    /** Re-score a list of items, e.g. after the user edits portions in the preview. */
    @PostMapping("/score")
    public FoodScore score(@RequestBody List<ItemNutrition> items) {
        return scorer.score(items);
    }

    /** Analyse a meal from a description and/or photo. Nothing is saved; POST the result to /api/meals. */
    @PostMapping(value = "/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public MealAnalysis analyze(@RequestParam(required = false) String description,
                                @RequestPart(required = false) MultipartFile image) throws IOException {
        ImageInput img = (image == null || image.isEmpty()) ? null
                : new ImageInput(image.getBytes(), image.getContentType());
        return analysis.analyze(description, img);
    }

    /** JSON variant for text-only analysis. */
    @PostMapping(value = "/analyze", consumes = MediaType.APPLICATION_JSON_VALUE)
    public MealAnalysis analyzeJson(@RequestBody Map<String, String> body) {
        return analysis.analyze(body.get("description"), null);
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("aiEnabled", analysis.aiEnabled());
        s.put("aiModel", analysis.aiModel().orElse(null));
        s.put("localFoods", db.size());
        return s;
    }

    /** Search the built-in database; each hit is returned as one typical serving. */
    @GetMapping("/foods")
    public List<Map<String, Object>> foods(@RequestParam(defaultValue = "") String q) {
        return db.search(q, 20).stream().map(f -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", f.name());
            m.put("servingLabel", f.servingLabel());
            m.put("servingG", f.servingG());
            m.put("per100g", Map.of("calories", f.kcal(), "proteinG", f.protein(), "carbsG", f.carbs(),
                    "fatG", f.fat(), "fiberG", f.fiber(), "sugarG", f.sugar(), "sodiumMg", f.sodiumMg()));
            m.put("serving", LocalFoodAnalyzer.toItem(f, f.servingG(), "1 " + f.servingLabel()));
            return m;
        }).toList();
    }
}
