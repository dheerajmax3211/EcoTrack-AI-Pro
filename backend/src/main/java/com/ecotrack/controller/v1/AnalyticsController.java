package com.ecotrack.controller.v1;

import com.ecotrack.model.dto.AnalyticsDTO;
import com.ecotrack.service.AnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/analytics")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Analytics", description = "Predictive analytics and carbon footprint tracking")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get full analytics dashboard")
    public ResponseEntity<AnalyticsDTO> getFullAnalytics() {
        log.info("Fetching full analytics dashboard");
        return ResponseEntity.ok(analyticsService.getFullAnalytics());
    }

    @GetMapping("/carbon-footprint")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get detailed carbon footprint data")
    public ResponseEntity<AnalyticsDTO.CarbonFootprintDTO> getCarbonFootprint() {
        log.info("Fetching carbon footprint data");
        return ResponseEntity.ok(analyticsService.getCarbonFootprint());
    }

    @GetMapping("/predictions")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get waste predictions")
    public ResponseEntity<AnalyticsDTO.PredictionDTO> getPredictions(
            @Parameter(description = "Number of days to predict (30, 60, 90)")
            @RequestParam(defaultValue = "30") int days) {
        log.info("Fetching predictions for {} days", days);
        return ResponseEntity.ok(analyticsService.getPredictions(days));
    }

    @GetMapping("/anomalies")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get detected anomalies")
    public ResponseEntity<AnalyticsDTO.AnomalyDTO> getAnomalies() {
        log.info("Fetching anomaly detection results");
        return ResponseEntity.ok(analyticsService.getAnomalies());
    }

    @GetMapping("/trends")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get trend analysis")
    public ResponseEntity<AnalyticsDTO.TrendDTO> getTrends() {
        log.info("Fetching trend analysis");
        return ResponseEntity.ok(analyticsService.getTrends());
    }
}
