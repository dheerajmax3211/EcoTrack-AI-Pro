package com.ecotrack.controller.v1;

import com.ecotrack.model.dto.GoalDTO;
import com.ecotrack.model.dto.GoalProgressRequest;
import com.ecotrack.model.dto.GoalRequest;
import com.ecotrack.service.GoalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/goals")
@RequiredArgsConstructor
@Validated
@Tag(name = "Goals", description = "Recycling goals management")
@Slf4j
public class GoalController {

    private final GoalService goalService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List goals")
    public ResponseEntity<List<GoalDTO>> listGoals(
            @Parameter(description = "Filter active goals only") @RequestParam(required = false) Boolean active) {
        return ResponseEntity.ok(goalService.getGoals(active));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get goal by ID")
    public ResponseEntity<GoalDTO> getGoal(@PathVariable String id) {
        return ResponseEntity.ok(goalService.getGoalById(id));
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Create a new goal")
    public ResponseEntity<GoalDTO> createGoal(@Valid @RequestBody GoalRequest request) {
        GoalDTO created = goalService.createGoal(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Update a goal")
    public ResponseEntity<GoalDTO> updateGoal(@PathVariable String id, @Valid @RequestBody GoalRequest request) {
        return ResponseEntity.ok(goalService.updateGoal(id, request));
    }

    @PatchMapping("/{id}/progress")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Update goal progress")
    public ResponseEntity<GoalDTO> updateProgress(@PathVariable String id, @Valid @RequestBody GoalProgressRequest request) {
        return ResponseEntity.ok(goalService.updateProgress(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Delete a goal")
    public ResponseEntity<Map<String, String>> deleteGoal(@PathVariable String id) {
        goalService.deleteGoal(id);
        return ResponseEntity.ok(Map.of("message", "Goal deleted successfully"));
    }
}
