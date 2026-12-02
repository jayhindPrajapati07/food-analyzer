package com.nutriscope.service;

import com.nutriscope.domain.MealEntry;
import com.nutriscope.nutrition.Nutrients;
import com.nutriscope.nutrition.Targets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SummaryService {

    /** Share of calories from each macro, in percent. */
    public record MacroSplit(int proteinPct, int carbsPct, int fatPct) {
    }

    public record DailySummary(LocalDate date, Targets targets, Nutrients consumed, Nutrients remaining,
                               MacroSplit macroSplit, Integer foodScore, String foodGrade, List<MealResponse> meals,
                               List<String> insights) {
    }

    public record DayPoint(LocalDate date, Nutrients totals, Integer foodScore, int mealCount) {
    }

    public record WeeklySummary(LocalDate start, LocalDate end, Targets targets, List<DayPoint> days,
                                Nutrients dailyAverage, Integer averageScore, int daysLogged) {
    }

    private final MealService meals;
    private final ProfileService profiles;

    public SummaryService(MealService meals, ProfileService profiles) {
        this.meals = meals;
        this.profiles = profiles;
    }

    public DailySummary daily(LocalDate date) {
        Targets t = profiles.targets();
        List<MealResponse> list = meals.forDate(date);
        Nutrients consumed = list.stream().map(MealResponse::totals).reduce(Nutrients.ZERO, Nutrients::plus).rounded();
        Nutrients remaining = new Nutrients(t.calories() - consumed.calories(), t.proteinG() - consumed.proteinG(),
                t.carbsG() - consumed.carbsG(), t.fatG() - consumed.fatG(), t.fiberG() - consumed.fiberG(),
                t.sugarG() - consumed.sugarG(), t.sodiumMg() - consumed.sodiumMg()).rounded();
        Integer score = weightedScore(list);
        return new DailySummary(date, t, consumed, remaining, split(consumed), score,
                score == null ? null : com.nutriscope.nutrition.FoodScore.gradeFor(score), list,
                insights(date, t, consumed, list));
    }

    public WeeklySummary weekly(LocalDate end) {
        LocalDate start = end.minusDays(6);
        Map<LocalDate, List<MealResponse>> byDay = new TreeMap<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            byDay.put(d, new ArrayList<>());
        }
        for (MealEntry e : meals.entriesBetween(start, end.plusDays(1))) {
            byDay.get(e.getLoggedAt().toLocalDate()).add(meals.toResponse(e));
        }
        List<DayPoint> days = new ArrayList<>();
        Nutrients sum = Nutrients.ZERO;
        int logged = 0;
        int scoreSum = 0;
        int scored = 0;
        for (var entry : byDay.entrySet()) {
            Nutrients total = entry.getValue().stream().map(MealResponse::totals)
                    .reduce(Nutrients.ZERO, Nutrients::plus).rounded();
            Integer score = weightedScore(entry.getValue());
            days.add(new DayPoint(entry.getKey(), total, score, entry.getValue().size()));
            if (!entry.getValue().isEmpty()) {
                logged++;
                sum = sum.plus(total);
            }
            if (score != null) {
                scoreSum += score;
                scored++;
            }
        }
        Nutrients avg = logged == 0 ? Nutrients.ZERO : sum.scale(1.0 / logged).rounded();
        return new WeeklySummary(start, end, profiles.targets(), days, avg,
                scored == 0 ? null : Math.round((float) scoreSum / scored), logged);
    }

    /** Calorie-weighted average of meal scores, so a big meal counts more than a cup of tea. */
    private static Integer weightedScore(List<MealResponse> list) {
        double kcal = list.stream().mapToDouble(m -> m.totals().calories()).sum();
        if (kcal <= 0) return null;
        double weighted = list.stream().mapToDouble(m -> m.score() * m.totals().calories()).sum();
        return (int) Math.round(weighted / kcal);
    }

    private static MacroSplit split(Nutrients n) {
        double p = n.proteinG() * 4, c = n.carbsG() * 4, f = n.fatG() * 9;
        double total = p + c + f;
        if (total <= 0) return new MacroSplit(0, 0, 0);
        int pp = (int) Math.round(p * 100 / total);
        int fp = (int) Math.round(f * 100 / total);
        return new MacroSplit(pp, 100 - pp - fp, fp);
    }

    private static List<String> insights(LocalDate date, Targets t, Nutrients n, List<MealResponse> list) {
        List<String> out = new ArrayList<>();
        if (list.isEmpty()) {
            out.add("Nothing logged yet. Describe or photograph a meal to start.");
            return out;
        }
        boolean today = date.equals(LocalDate.now());
        boolean dayOver = !today || LocalTime.now().isAfter(LocalTime.of(20, 0));
        double calPct = n.calories() / t.calories();
        if (calPct > 1.1) {
            out.add("You are " + Math.round(n.calories() - t.calories()) + " kcal over your target.");
        } else if (dayOver && calPct < 0.75) {
            out.add("Well under your calorie target - make sure you are eating enough.");
        }
        double proteinPct = n.proteinG() / t.proteinG();
        if (proteinPct >= 1) {
            out.add("Protein goal reached.");
        } else if (dayOver || proteinPct < calPct - 0.2) {
            out.add("Protein is behind (" + Math.round(n.proteinG()) + " of " + t.proteinG() + " g).");
        }
        if (n.fiberG() >= t.fiberG()) out.add("Fibre goal reached.");
        else if (dayOver) out.add("Fibre is low (" + Math.round(n.fiberG()) + " of " + t.fiberG() + " g).");
        if (n.sugarG() > t.sugarG()) out.add("Sugar is above the suggested limit of " + t.sugarG() + " g.");
        if (n.sodiumMg() > t.sodiumMg()) out.add("Sodium is above " + t.sodiumMg() + " mg.");
        return out;
    }
}
