package com.ecotrack.controller.v1;

import com.ecotrack.model.dto.DashboardDTO;
import com.ecotrack.model.dto.DashboardDTO.ImpactSummaryDTO;
import com.ecotrack.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
@Validated
@Tag(name = "Dashboard", description = "Dashboard analytics and insights")
@Slf4j
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get full dashboard data")
    public ResponseEntity<DashboardDTO> getDashboard() {
        return ResponseEntity.ok(dashboardService.getDashboard());
    }

    @GetMapping("/analytics")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get analytics data")
    public ResponseEntity<Map<String, Object>> getAnalytics(
            @Parameter(description = "Period: week, month, year") @RequestParam(defaultValue = "week") String period) {
        return ResponseEntity.ok(dashboardService.getAnalytics(period));
    }

    @GetMapping("/impact")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get environmental impact summary")
    public ResponseEntity<ImpactSummaryDTO> getImpact() {
        return ResponseEntity.ok(dashboardService.getImpactSummary());
    }
}
