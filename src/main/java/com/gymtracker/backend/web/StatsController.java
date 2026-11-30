package com.gymtracker.backend.web;

import com.gymtracker.backend.service.StatsService;
import com.gymtracker.backend.web.dto.E1rmPointResponse;
import com.gymtracker.backend.web.dto.PersonalRecordResponse;
import com.gymtracker.backend.web.dto.WeeklyStatsResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/prs")
    public List<PersonalRecordResponse> getPersonalRecords(@AuthenticationPrincipal User user) {
        return statsService.getPersonalRecords(user.getUsername());
    }

    @GetMapping("/exercises/{exerciseId}/e1rm")
    public List<E1rmPointResponse> getE1rmHistory(@AuthenticationPrincipal User user,
                                                  @PathVariable UUID exerciseId) {
        return statsService.getE1rmHistory(user.getUsername(), exerciseId);
    }

    @GetMapping("/weekly")
    public List<WeeklyStatsResponse> getWeeklyStats(@AuthenticationPrincipal User user,
                                                    @RequestParam(defaultValue = "8") @Min(1) @Max(52) int weeks) {
        return statsService.getWeeklyStats(user.getUsername(), weeks);
    }
}
