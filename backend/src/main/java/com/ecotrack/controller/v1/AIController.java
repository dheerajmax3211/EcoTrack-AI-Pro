package com.ecotrack.controller.v1;

import com.ecotrack.model.dto.CategorizeRequest;
import com.ecotrack.model.dto.InsightDTO;
import com.ecotrack.service.AIService;
import io.swagger.v3.oas.annotations.Operation;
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
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
@Validated
@Tag(name = "AI Services", description = "AI-powered waste categorization and insights")
@Slf4j
public class AIController {

    private final AIService aiService;

    @PostMapping("/categorize")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Categorize a waste item using AI")
    public ResponseEntity<Map<String, Object>> categorize(@Valid @RequestBody CategorizeRequest request) {
        return ResponseEntity.ok(aiService.categorizeWaste(request));
    }

    @PostMapping("/analyze")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Generate AI insights based on waste patterns")
    public ResponseEntity<List<InsightDTO>> analyze() {
        return ResponseEntity.status(HttpStatus.CREATED).body(aiService.generateInsights());
    }

    @GetMapping("/insights")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get all AI insights")
    public ResponseEntity<List<InsightDTO>> getAllInsights() {
        return ResponseEntity.ok(aiService.getAllInsights());
    }

    @GetMapping("/insights/recent")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get recent AI insights")
    public ResponseEntity<List<InsightDTO>> getRecentInsights(
            @RequestParam(defaultValue = "5") int limit) {
        return ResponseEntity.ok(aiService.getRecentInsights(limit));
    }
}
