package com.gymtracker.backend.web;

import com.gymtracker.backend.service.RestTimeService;
import com.gymtracker.backend.web.dto.RestTimeRequest;
import com.gymtracker.backend.web.dto.RestTimeResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.User;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/rest-times")
public class RestTimeController {

    private final RestTimeService restTimeService;

    public RestTimeController(RestTimeService restTimeService) {
        this.restTimeService = restTimeService;
    }

    @GetMapping
    public List<RestTimeResponse> getRestTimes(@AuthenticationPrincipal User user) {
        return restTimeService.getRestTimes(user.getUsername()).stream()
                .map(RestTimeResponse::from)
                .toList();
    }

    @PutMapping("/{exerciseId}")
    public RestTimeResponse setRestTime(@AuthenticationPrincipal User user,
                                        @PathVariable UUID exerciseId,
                                        @Valid @RequestBody RestTimeRequest request) {
        return RestTimeResponse.from(
                restTimeService.setRestTime(user.getUsername(), exerciseId, request.restSeconds()));
    }

    @DeleteMapping("/{exerciseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetRestTime(@AuthenticationPrincipal User user, @PathVariable UUID exerciseId) {
        restTimeService.resetRestTime(user.getUsername(), exerciseId);
    }
}
