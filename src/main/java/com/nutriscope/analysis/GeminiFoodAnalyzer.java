package com.nutriscope.analysis;

import com.google.genai.Client;
import com.google.genai.errors.ApiException;
import com.google.genai.errors.GenAiIOException;
import com.google.genai.types.Content;
import com.google.genai.types.FinishReason;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.Part;
import com.nutriscope.nutrition.ItemNutrition;
import com.nutriscope.nutrition.Processing;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/** Uses Gemini (vision + JSON-schema structured output) to identify foods and estimate portions and nutrients. */
public class GeminiFoodAnalyzer implements FoodAnalyzer {

    static final String SYSTEM_PROMPT = """
            You are a registered-dietitian-grade nutrition analyst inside a food logging app.
            The user gives a meal photo, a text description, or both. Identify every distinct food or drink,
            estimate the portion actually eaten, and estimate nutrients for that portion (not per 100 g).

            Guidelines:
            - Use visual cues (plate size, utensils, hands, packaging) to judge portions in photos. When the text
              gives a quantity, trust it over the photo.
            - Account for cooking oil, ghee, butter, sauces, dressings and sugar in drinks; list a separate item
              when the amount is significant.
            - You know cuisines worldwide, including Indian home cooking and restaurant dishes; name dishes the
              way the user would recognise them.
            - Base values on standard food composition data (USDA, IFCT). Keep numbers internally consistent:
              calories should roughly equal 4*protein + 4*carbs + 9*fat.
            - processing is one of WHOLE, MINIMAL, PROCESSED, ULTRA_PROCESSED (NOVA-style).
            - confidence is HIGH when foods and portions are clear, MEDIUM when portions are guessed, LOW when
              the foods themselves are uncertain.
            - If the image or text contains no food, return an empty items list and explain in notes.
            - notes: one or two short sentences about assumptions you made.
            """;

    // ----- structured output -----

    public record AiItem(String name, String portion, double grams, double calories, double proteinG, double carbsG,
                         double fatG, double fiberG, double sugarG, double sodiumMg, String processing) {
    }

    public record AiMeal(String mealName, List<AiItem> items, String confidence, String notes) {
    }

    private static Map<String, Object> num(String description) {
        return Map.of("type", "number", "description", description);
    }

    static final Map<String, Object> RESPONSE_SCHEMA = Map.of(
            "type", "object",
            "properties", Map.of(
                    "mealName", Map.of("type", "string",
                            "description", "Short name for the whole meal, e.g. 'Rajma chawal with salad'"),
                    "items", Map.of("type", "array", "items", Map.of(
                            "type", "object",
                            "properties", Map.ofEntries(
                                    Map.entry("name", Map.of("type", "string", "description", "Food or dish name")),
                                    Map.entry("portion", Map.of("type", "string",
                                            "description", "Human-readable portion, e.g. '1 bowl (200 g)'")),
                                    Map.entry("grams", num("Estimated weight of the portion in grams")),
                                    Map.entry("calories", num("kcal for the portion")),
                                    Map.entry("proteinG", num("grams of protein")),
                                    Map.entry("carbsG", num("grams of carbohydrate")),
                                    Map.entry("fatG", num("grams of fat")),
                                    Map.entry("fiberG", num("grams of fibre")),
                                    Map.entry("sugarG", num("grams of sugar")),
                                    Map.entry("sodiumMg", num("milligrams of sodium")),
                                    Map.entry("processing", Map.of("type", "string",
                                            "enum", List.of("WHOLE", "MINIMAL", "PROCESSED", "ULTRA_PROCESSED")))),
                            "required", List.of("name", "portion", "grams", "calories", "proteinG", "carbsG", "fatG",
                                    "fiberG", "sugarG", "sodiumMg", "processing"))),
                    "confidence", Map.of("type", "string", "enum", List.of("HIGH", "MEDIUM", "LOW")),
                    "notes", Map.of("type", "string")),
            "required", List.of("mealName", "items", "confidence", "notes"));

    private static final JsonMapper JSON = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    private final Client client;
    private final String model;
    private final GenerateContentConfig config;

    public GeminiFoodAnalyzer(Client client, String model) {
        this.client = client;
        this.model = model;
        this.config = GenerateContentConfig.builder()
                .systemInstruction(Content.fromParts(Part.fromText(SYSTEM_PROMPT)))
                .responseMimeType("application/json")
                .responseJsonSchema(RESPONSE_SCHEMA)
                .build();
    }

    @Override
    public String source() {
        return "AI";
    }

    public String model() {
        return model;
    }

    @Override
    public AnalysisDraft analyze(String description, ImageInput image) {
        List<Part> parts = new ArrayList<>();
        if (image != null) {
            parts.add(Part.fromBytes(image.bytes(), image.mediaType()));
        }
        parts.add(Part.fromText((description == null || description.isBlank())
                ? "Analyse the meal in this photo."
                : "Meal description from the user: " + description.trim()));

        GenerateContentResponse response;
        try {
            response = client.models.generateContent(model, Content.fromParts(parts.toArray(Part[]::new)), config);
        } catch (ApiException e) {
            // Separate catch blocks on purpose: a multi-catch would type `e` as the SDK's package-private
            // BaseException and fail at runtime with IllegalAccessError.
            throw new AnalysisException("AI analysis failed: " + e.getMessage(), e);
        } catch (GenAiIOException e) {
            throw new AnalysisException("Could not reach Gemini: " + e.getMessage(), e);
        }

        if (response.promptFeedback().flatMap(f -> f.blockReason()).isPresent()) {
            throw new AnalysisException("Gemini blocked this input.");
        }
        FinishReason reason = response.finishReason();
        if (reason != null) {
            switch (reason.knownEnum()) {
                case MAX_TOKENS -> throw new AnalysisException("The AI response was cut off; try a simpler description.");
                case SAFETY, IMAGE_SAFETY, PROHIBITED_CONTENT, BLOCKLIST, SPII ->
                        throw new AnalysisException("Gemini declined to analyse this input.");
                default -> { }
            }
        }
        String text = response.text();
        if (text == null || text.isBlank()) {
            throw new AnalysisException("The AI returned no analysis.");
        }
        try {
            return toDraft(JSON.readValue(text, AiMeal.class));
        } catch (JacksonException e) {
            throw new AnalysisException("The AI returned an unreadable analysis.", e);
        }
    }

    static AnalysisDraft toDraft(AiMeal meal) {
        List<ItemNutrition> items = meal.items() == null ? List.of() : meal.items().stream()
                .filter(i -> i.name() != null && !i.name().isBlank())
                .map(i -> new ItemNutrition(i.name(), i.portion(), nn(i.grams()), nn(i.calories()), nn(i.proteinG()),
                        nn(i.carbsG()), nn(i.fatG()), nn(i.fiberG()), nn(i.sugarG()), nn(i.sodiumMg()),
                        Processing.parse(i.processing())))
                .toList();
        String confidence = meal.confidence() == null ? "MEDIUM" : meal.confidence().toUpperCase(Locale.ROOT);
        return new AnalysisDraft(meal.mealName() == null ? "Meal" : meal.mealName(), items, confidence,
                meal.notes(), List.of());
    }

    private static double nn(double v) {
        return Double.isFinite(v) && v > 0 ? Math.round(v * 10) / 10.0 : 0;
    }
}
