package com.nutriscope.web;

import com.nutriscope.service.ProfileService;
import com.nutriscope.service.ProfileService.ProfileView;
import com.nutriscope.service.ProfileUpdate;
import com.nutriscope.service.SummaryService;
import com.nutriscope.service.SummaryService.DailySummary;
import com.nutriscope.service.SummaryService.WeeklySummary;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class SummaryController {

    private final SummaryService summaries;
    private final ProfileService profiles;

    public SummaryController(SummaryService summaries, ProfileService profiles) {
        this.summaries = summaries;
        this.profiles = profiles;
    }

    @GetMapping("/summary/daily")
    public DailySummary daily(@RequestParam(required = false)
                              @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return summaries.daily(date == null ? LocalDate.now() : date);
    }

    @GetMapping("/summary/weekly")
    public WeeklySummary weekly(@RequestParam(required = false)
                                @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return summaries.weekly(end == null ? LocalDate.now() : end);
    }

    @GetMapping("/profile")
    public ProfileView profile() {
        return profiles.view();
    }

    @PutMapping("/profile")
    public ProfileView updateProfile(@Valid @RequestBody ProfileUpdate update) {
        return profiles.update(update);
    }
}
