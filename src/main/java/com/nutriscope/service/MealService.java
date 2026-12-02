package com.nutriscope.service;

import com.nutriscope.domain.MealEntry;
import com.nutriscope.domain.MealEntryRepository;
import com.nutriscope.nutrition.FoodScore;
import com.nutriscope.nutrition.Nutrients;
import com.nutriscope.nutrition.NutritionScorer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class MealService {

    private final MealEntryRepository repo;
    private final NutritionScorer scorer;

    public MealService(MealEntryRepository repo, NutritionScorer scorer) {
        this.repo = repo;
        this.scorer = scorer;
    }

    public MealResponse create(MealRequest req) {
        LocalDateTime at = req.loggedAt() == null ? LocalDateTime.now() : req.loggedAt();
        MealEntry meal = new MealEntry(req.mealType(), at);
        apply(meal, req, at);
        return toResponse(repo.save(meal));
    }

    public MealResponse update(long id, MealRequest req) {
        MealEntry meal = find(id);
        apply(meal, req, req.loggedAt() == null ? meal.getLoggedAt() : req.loggedAt());
        return toResponse(meal);
    }

    public void delete(long id) {
        repo.delete(find(id));
    }

    @Transactional(readOnly = true)
    public MealResponse get(long id) {
        return toResponse(find(id));
    }

    @Transactional(readOnly = true)
    public List<MealResponse> forDate(LocalDate date) {
        return entriesBetween(date, date.plusDays(1)).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<MealEntry> entriesBetween(LocalDate fromInclusive, LocalDate toExclusive) {
        return repo.findByLoggedAtGreaterThanEqualAndLoggedAtLessThanOrderByLoggedAtAsc(
                fromInclusive.atStartOfDay(), toExclusive.atStartOfDay());
    }

    public MealResponse toResponse(MealEntry m) {
        var items = m.itemNutrition();
        FoodScore s = scorer.score(items);
        return new MealResponse(m.getId(), m.getMealType(), m.getLoggedAt(), m.getMealName(), m.getDescription(),
                m.getSource(), m.getConfidence(), items, Nutrients.sum(items).rounded(), s.score(), s.grade(),
                s.insights());
    }

    private void apply(MealEntry meal, MealRequest req, LocalDateTime at) {
        String source = req.source() == null ? "MANUAL" : req.source();
        meal.update(req.mealType(), at, req.mealName(), req.description(), source, req.confidence(), req.items());
    }

    private MealEntry find(long id) {
        return repo.findById(id).orElseThrow(() -> new NoSuchElementException("Meal " + id + " not found"));
    }
}
