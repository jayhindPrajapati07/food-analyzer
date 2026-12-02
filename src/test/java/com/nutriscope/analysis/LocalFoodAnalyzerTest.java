package com.nutriscope.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nutriscope.nutrition.ItemNutrition;
import com.nutriscope.nutrition.Processing;
import org.junit.jupiter.api.Test;

class LocalFoodAnalyzerTest {

    private final LocalFoodAnalyzer analyzer = new LocalFoodAnalyzer(new LocalFoodDatabase());

    @Test
    void parsesCountsUnitsAndConnectors() {
        AnalysisDraft d = analyzer.analyze("2 rotis, a bowl of dal and 100g paneer with salad", null);

        assertThat(d.items()).extracting(ItemNutrition::name).containsExactly("Roti", "Dal", "Paneer", "Salad");
        assertThat(d.unrecognized()).isEmpty();
        ItemNutrition roti = d.items().get(0);
        assertThat(roti.grams()).isEqualTo(80);           // 2 x 40 g
        assertThat(roti.calories()).isEqualTo(238);       // 297 kcal/100 g
        assertThat(roti.portion()).isEqualTo("2 rotis");
        assertThat(d.items().get(2).grams()).isEqualTo(100);
        assertThat(d.items().get(2).proteinG()).isEqualTo(18.0);
    }

    @Test
    void prefersLongestAlias() {
        AnalysisDraft d = analyzer.analyze("1 cup brown rice", null);
        assertThat(d.items()).singleElement().satisfies(i -> {
            assertThat(i.name()).isEqualTo("Brown rice");
            assertThat(i.processing()).isEqualTo(Processing.WHOLE);
        });
    }

    @Test
    void wordsAndFractionsAsQuantities() {
        assertThat(analyzer.analyze("half avocado", null).items().get(0).grams()).isEqualTo(50);
        assertThat(analyzer.analyze("1/2 cup oats", null).items().get(0).grams()).isEqualTo(100);
        assertThat(analyzer.analyze("two glasses of milk", null).items().get(0).grams()).isEqualTo(500);
    }

    @Test
    void reportsUnknownFoods() {
        AnalysisDraft d = analyzer.analyze("3 eggs and some dragonfruit", null);
        assertThat(d.items()).hasSize(1);
        assertThat(d.unrecognized()).containsExactly("some dragonfruit");
        assertThat(d.confidence()).isEqualTo("LOW");
    }

    @Test
    void doesNotTreatLeadingAAsQuantityInsideWords() {
        assertThat(analyzer.analyze("apple", null).items()).singleElement()
                .satisfies(i -> assertThat(i.name()).isEqualTo("Apple"));
    }

    @Test
    void requiresText() {
        assertThatThrownBy(() -> analyzer.analyze(" ", null)).isInstanceOf(AnalysisException.class);
    }
}
