package com.nutriscope.analysis;

import static org.assertj.core.api.Assertions.assertThat;

import com.nutriscope.analysis.GeminiFoodAnalyzer.AiItem;
import com.nutriscope.analysis.GeminiFoodAnalyzer.AiMeal;
import com.nutriscope.nutrition.Processing;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class GeminiFoodAnalyzerTest {

    @Test
    void mapsAiOutputAndSanitisesNumbers() {
        AiMeal meal = new AiMeal("Poha", List.of(
                new AiItem("Poha", "1 plate", 180, 324.44, 6.3, 57.6, 8.1, 2.7, 2.7, -5, "minimal"),
                new AiItem("Chai", "1 cup", 150, Double.NaN, 2, 9, 2, 0, 8, 30, "something odd"),
                new AiItem(" ", null, 0, 0, 0, 0, 0, 0, 0, 0, null)),
                "medium", "Assumed 1 tsp oil.");

        AnalysisDraft d = GeminiFoodAnalyzer.toDraft(meal);

        assertThat(d.items()).hasSize(2);
        assertThat(d.confidence()).isEqualTo("MEDIUM");
        assertThat(d.items().get(0).calories()).isEqualTo(324.4);
        assertThat(d.items().get(0).sodiumMg()).isZero();
        assertThat(d.items().get(0).processing()).isEqualTo(Processing.MINIMAL);
        assertThat(d.items().get(1).calories()).isZero();
        assertThat(d.items().get(1).processing()).isEqualTo(Processing.PROCESSED);
    }

    @Test
    void parsesJsonShapedLikeTheSchema() throws Exception {
        String json = """
                {"mealName":"Idli sambar","confidence":"HIGH","notes":"3 idlis visible.","extra":1,
                 "items":[{"name":"Idli","portion":"3 idlis","grams":120,"calories":156,"proteinG":4.8,
                   "carbsG":33.6,"fatG":0.5,"fiberG":1.2,"sugarG":0.2,"sodiumMg":312,"processing":"MINIMAL"}]}
                """;
        AiMeal meal = JsonMapper.builder()
                .disable(tools.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build()
                .readValue(json, AiMeal.class);

        AnalysisDraft d = GeminiFoodAnalyzer.toDraft(meal);
        assertThat(d.mealName()).isEqualTo("Idli sambar");
        assertThat(d.items()).singleElement().satisfies(i -> assertThat(i.calories()).isEqualTo(156));
    }

    @Test
    void schemaRequiresEveryRecordField() {
        @SuppressWarnings("unchecked")
        var props = (Map<String, Object>) GeminiFoodAnalyzer.RESPONSE_SCHEMA.get("properties");
        assertThat(props.keySet()).containsExactlyInAnyOrder("mealName", "items", "confidence", "notes");
    }

    @Test
    void handlesEmptyItems() {
        AnalysisDraft d = GeminiFoodAnalyzer.toDraft(new AiMeal(null, null, null, "No food in image."));
        assertThat(d.items()).isEmpty();
        assertThat(d.mealName()).isEqualTo("Meal");
    }
}
