package com.nutriscope.web;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Test
    void analyzeLogAndSummarise() throws Exception {
        mvc.perform(get("/api/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aiEnabled", is(false)));

        mvc.perform(multipart("/api/analyze").param("description", "3 eggs, 2 slices whole wheat bread and an apple"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source", is("DATABASE")))
                .andExpect(jsonPath("$.items", hasSize(3)))
                .andExpect(jsonPath("$.totals.calories", is(475.0)));

        String meal = """
                {"mealType":"BREAKFAST","loggedAt":"2026-11-20T08:30:00","mealName":"Eggs on toast",
                 "source":"DATABASE","items":[
                   {"name":"Egg","portion":"3 eggs","grams":150,"calories":233,"proteinG":19.5,"carbsG":1.7,
                    "fatG":16.5,"fiberG":0,"sugarG":1.7,"sodiumMg":186,"processing":"WHOLE"},
                   {"name":"Apple","portion":"1 apple","grams":180,"calories":94,"proteinG":0.5,"carbsG":25.2,
                    "fatG":0.4,"fiberG":4.3,"sugarG":18,"sodiumMg":2,"processing":"WHOLE"}]}
                """;
        mvc.perform(post("/api/meals").contentType(MediaType.APPLICATION_JSON).content(meal))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totals.calories", is(327.0)))
                .andExpect(jsonPath("$.score").isNumber());

        mvc.perform(get("/api/summary/daily").param("date", "2026-11-20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meals", hasSize(1)))
                .andExpect(jsonPath("$.consumed.calories", is(327.0)))
                .andExpect(jsonPath("$.targets.calories").isNumber());

        mvc.perform(get("/api/summary/weekly").param("end", "2026-11-22"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days", hasSize(7)))
                .andExpect(jsonPath("$.daysLogged", is(1)));
    }

    @Test
    void photoWithoutAiIsRejectedClearly() throws Exception {
        var img = new MockMultipartFile("image", "meal.jpg", "image/jpeg", new byte[] {1, 2, 3});
        mvc.perform(multipart("/api/analyze").file(img))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("GEMINI_API_KEY")));
    }

    @Test
    void validationAndNotFound() throws Exception {
        mvc.perform(post("/api/meals").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mealType\":\"LUNCH\",\"items\":[]}"))
                .andExpect(status().isBadRequest());
        mvc.perform(delete("/api/meals/9999")).andExpect(status().isNotFound());
        mvc.perform(post("/api/analyze").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }
}
