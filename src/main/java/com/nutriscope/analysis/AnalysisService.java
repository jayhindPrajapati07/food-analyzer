package com.nutriscope.analysis;

import com.nutriscope.nutrition.FoodScore;
import com.nutriscope.nutrition.Nutrients;
import com.nutriscope.nutrition.NutritionScorer;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Picks the AI analyser when configured, falling back to the local database for text descriptions. */
@Service
public class AnalysisService {

    private static final Logger log = LoggerFactory.getLogger(AnalysisService.class);
    private static final Set<String> IMAGE_TYPES = Set.of("image/jpeg", "image/png", "image/gif", "image/webp");
    /** Gemini inline requests are capped at 20 MB after base64 encoding; 10 MB of image stays well under it. */
    static final long MAX_IMAGE_BYTES = 10L * 1024 * 1024;

    private final Optional<GeminiFoodAnalyzer> ai;
    private final LocalFoodAnalyzer local;
    private final NutritionScorer scorer;

    public AnalysisService(Optional<GeminiFoodAnalyzer> ai, LocalFoodAnalyzer local, NutritionScorer scorer) {
        this.ai = ai;
        this.local = local;
        this.scorer = scorer;
    }

    public boolean aiEnabled() {
        return ai.isPresent();
    }

    public Optional<String> aiModel() {
        return ai.map(GeminiFoodAnalyzer::model);
    }

    public MealAnalysis analyze(String description, ImageInput image) {
        boolean hasText = description != null && !description.isBlank();
        if (!hasText && image == null) {
            throw new IllegalArgumentException("Provide a description, a photo, or both.");
        }
        if (image != null) {
            validate(image);
        }
        FoodAnalyzer analyzer;
        AnalysisDraft draft;
        if (ai.isPresent()) {
            try {
                analyzer = ai.get();
                draft = analyzer.analyze(description, image);
            } catch (AnalysisException e) {
                if (!hasText) {
                    throw e;
                }
                log.warn("AI analysis failed, falling back to local database: {}", e.getMessage());
                analyzer = local;
                draft = local.analyze(description, null);
            }
        } else {
            if (!hasText) {
                throw new AnalysisException(
                        "Photo analysis needs AI. Set GEMINI_API_KEY, or describe the meal in text.");
            }
            analyzer = local;
            draft = local.analyze(description, null);
        }
        FoodScore score = scorer.score(draft.items());
        return new MealAnalysis(draft.mealName(), draft.items(), Nutrients.sum(draft.items()).rounded(),
                score.score(), score.grade(), score.insights(), analyzer.source(), draft.confidence(), draft.notes(),
                draft.unrecognized());
    }

    private static void validate(ImageInput image) {
        if (!IMAGE_TYPES.contains(image.mediaType())) {
            throw new IllegalArgumentException("Unsupported image type " + image.mediaType()
                    + ". Use JPEG, PNG, GIF or WebP.");
        }
        if (image.bytes().length > MAX_IMAGE_BYTES) {
            throw new IllegalArgumentException("Image is larger than 10 MB; please use a smaller photo.");
        }
    }
}
