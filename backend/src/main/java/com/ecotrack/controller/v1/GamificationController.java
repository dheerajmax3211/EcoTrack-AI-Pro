package com.ecotrack.controller.v1;

import com.ecotrack.model.dto.AchievementDTO;
import com.ecotrack.model.dto.ChallengeDTO;
import com.ecotrack.model.dto.LeaderboardEntry;
import com.ecotrack.service.GamificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/gamification")
@RequiredArgsConstructor
@Validated
@Tag(name = "Gamification", description = "Achievements, leaderboards, and challenges")
@Slf4j
public class GamificationController {

    private final GamificationService gamificationService;

    @GetMapping("/achievements")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get user achievements", description = "Returns all achievements with progress and unlock status")
    public ResponseEntity<List<AchievementDTO>> getAchievements() {
        return ResponseEntity.ok(gamificationService.getUserAchievements());
    }

    @GetMapping("/leaderboard")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get leaderboard", description = "Returns top users by recycled kg")
    public ResponseEntity<List<LeaderboardEntry>> getLeaderboard(
            @Parameter(description = "Period: weekly, monthly, all-time")
            @RequestParam(defaultValue = "all-time") String period) {
        return ResponseEntity.ok(gamificationService.getLeaderboard(period));
    }

    @GetMapping("/streak")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get current streak", description = "Returns the current consecutive-day logging streak")
    public ResponseEntity<Map<String, Object>> getStreak() {
        int streak = gamificationService.getCurrentStreak();
        return ResponseEntity.ok(Map.of(
                "streak", streak,
                "unit", "days"
        ));
    }

    @PostMapping("/challenges")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a challenge", description = "Admin only: create a new gamification challenge")
    public ResponseEntity<ChallengeDTO> createChallenge(
            @Parameter(description = "Challenge name") @RequestParam String name,
            @Parameter(description = "Challenge description") @RequestParam String description,
            @Parameter(description = "Challenge type") @RequestParam String type,
            @Parameter(description = "Target value") @RequestParam BigDecimal targetValue,
            @Parameter(description = "Reward description") @RequestParam String reward,
            @Parameter(description = "Start date (ISO)") @RequestParam LocalDateTime startDate,
            @Parameter(description = "End date (ISO)") @RequestParam LocalDateTime endDate) {
        ChallengeDTO created = gamificationService.createChallenge(
                name, description, type, targetValue, reward, startDate, endDate);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/challenges")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get active challenges", description = "Returns all active challenges with join status")
    public ResponseEntity<List<ChallengeDTO>> getActiveChallenges() {
        return ResponseEntity.ok(gamificationService.getActiveChallenges());
    }

    @PostMapping("/challenges/{id}/join")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Join a challenge", description = "Join an active challenge by ID")
    public ResponseEntity<Map<String, String>> joinChallenge(@PathVariable String id) {
        gamificationService.joinChallenge(id);
        return ResponseEntity.ok(Map.of("message", "Successfully joined challenge", "challengeId", id));
    }
}
