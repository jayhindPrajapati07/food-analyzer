# NutriScope — food analysis app (Spring Boot)

A meal logging and nutrition analysis app with a web dashboard. You describe or photograph a meal; it
identifies each food, estimates the portion and nutrients, scores the meal's food quality, and
tracks your day and week against targets worked out from your body and goal.

## Features

- **Meal analysis from a photo, text, or both.** With a Gemini API key, Google Gemini (vision plus
  JSON-schema structured output) identifies each food and estimates the portion. Without a key, text is
  parsed offline against a built-in database of 60 foods (Indian and international), e.g.
  `2 rotis, a bowl of dal and 100g paneer`.
- **Review before logging.** Change the grams for any item and its nutrients rescale. Remove
  wrong items, then log the meal.
- **Food quality score (0–100).** The same deterministic rules score every meal, whichever
  analyser produced it. Protein density, fibre and whole foods raise the score. Added sugar,
  excess sodium and ultra-processed foods (NOVA-style processing level) lower it.
- **Daily dashboard.** Shows an energy ring, protein, carbs, fat and fibre against targets, sugar
  and sodium limits, the macro split, a calorie-weighted day score, insights and a meal timeline
  with edit and delete.
- **7-day trend.** Calories per day against the target, plus averages.
- **Personal targets.** BMR from Mifflin-St Jeor × activity level, adjusted for a lose, maintain or
  gain goal. Protein is set per kg of body weight.

## Run

Requires Java 21+. The Maven wrapper is included.

```bash
# optional: enables photo analysis and free-text AI analysis
# get a key at https://aistudio.google.com/apikey  (GOOGLE_API_KEY also works)
export GEMINI_API_KEY=...

./mvnw spring-boot:run
# open http://localhost:8080
```

Data is stored in an H2 file database at `./data/nutriscope.mv.db`.

Configuration is in `src/main/resources/application.properties`:

| Property | Default | Meaning |
|---|---|---|
| `nutriscope.ai.api-key` | `${GEMINI_API_KEY}`, else `${GOOGLE_API_KEY}` | AI analysis is off when empty |
| `nutriscope.ai.model` | `gemini-3.8-flash` | Gemini model used for analysis (e.g. `gemini-3.5-flash-lite` for lower cost) |

If an AI call fails and the request had text, the app falls back to the local database.

## REST API

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/analyze` | multipart `description` and/or `image` (JPEG/PNG/WebP/GIF, ≤10 MB), or JSON `{"description": ...}`. Returns an analysis preview; nothing is saved |
| POST | `/api/score` | JSON array of items → score, grade, insights |
| POST | `/api/meals` | Log a meal: `{mealType, loggedAt?, mealName?, description?, source?, confidence?, items[]}`. Totals and score are recomputed on the server |
| GET | `/api/meals?date=YYYY-MM-DD` | Meals for a day |
| GET/PUT/DELETE | `/api/meals/{id}` | Read, replace or delete a meal |
| GET | `/api/summary/daily?date=` | Targets, consumed, remaining, macro split, day score, insights, meals |
| GET | `/api/summary/weekly?end=` | 7 days ending `end`, with averages |
| GET/PUT | `/api/profile` | Age, sex, height, weight, activity, goal, and the computed targets |
| GET | `/api/foods?q=` | Search the built-in food database |
| GET | `/api/status` | Whether AI is enabled |

Example:

```bash
curl -F 'description=3 eggs, 2 slices whole wheat bread and an apple' localhost:8080/api/analyze
curl -F 'image=@lunch.jpg' localhost:8080/api/analyze
```

## Layout

```
analysis/   FoodAnalyzer interface, GeminiFoodAnalyzer, LocalFoodAnalyzer + LocalFoodDatabase, AnalysisService
nutrition/  Nutrients, ItemNutrition, NutritionScorer, TargetCalculator
domain/     JPA entities (MealEntry with embedded FoodItems, UserProfile) and repositories
service/    MealService, SummaryService, ProfileService
web/        REST controllers and error handling (RFC 7807 problem details)
resources/  data/foods.csv (per-100 g nutrition table), static/ (dashboard UI)
```

To add foods, append rows to `src/main/resources/data/foods.csv`.

Estimates are approximate and are not medical advice.
