package com.ecotrack.controller.v1;

import com.ecotrack.model.dto.PaginatedResponse;
import com.ecotrack.model.dto.WasteEntryDTO;
import com.ecotrack.model.dto.WasteEntryRequest;
import com.ecotrack.model.dto.WasteStatsDTO;
import com.ecotrack.service.WasteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/waste")
@RequiredArgsConstructor
@Validated
@Tag(name = "Waste Management", description = "Waste entry CRUD and analytics")
@Slf4j
public class WasteController {

    private final WasteService wasteService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List waste entries with pagination")
    public ResponseEntity<PaginatedResponse<WasteEntryDTO>> listEntries(
            @Parameter(description = "Page number (0-based)") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size") @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Sort field (prefix with - for desc)") @RequestParam(defaultValue = "created_at") String sortBy,
            @Parameter(description = "Filter by category") @RequestParam(required = false) String category,
            @Parameter(description = "Filter by disposal method") @RequestParam(required = false) String disposalMethod,
            @Parameter(description = "Filter from date") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateFrom,
            @Parameter(description = "Filter to date") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateTo) {
        return ResponseEntity.ok(wasteService.getEntries(page, size, sortBy, category, disposalMethod, dateFrom, dateTo));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get waste entry by ID")
    public ResponseEntity<WasteEntryDTO> getEntry(@PathVariable String id) {
        return ResponseEntity.ok(wasteService.getEntryById(id));
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Create a new waste entry")
    public ResponseEntity<WasteEntryDTO> createEntry(@Valid @RequestBody WasteEntryRequest request) {
        WasteEntryDTO created = wasteService.createEntry(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Update a waste entry")
    public ResponseEntity<WasteEntryDTO> updateEntry(@PathVariable String id, @Valid @RequestBody WasteEntryRequest request) {
        return ResponseEntity.ok(wasteService.updateEntry(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Soft delete a waste entry")
    public ResponseEntity<Map<String, String>> deleteEntry(@PathVariable String id) {
        wasteService.deleteEntry(id);
        return ResponseEntity.ok(Map.of("message", "Waste entry deleted successfully"));
    }

    @GetMapping("/category/{category}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Filter waste entries by category")
    public ResponseEntity<List<WasteEntryDTO>> getByCategory(@PathVariable String category) {
        return ResponseEntity.ok(wasteService.getEntriesByCategory(category));
    }

    @GetMapping("/stats/category")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get waste statistics grouped by category")
    public ResponseEntity<WasteStatsDTO> getStatsByCategory() {
        return ResponseEntity.ok(wasteService.getStatsByCategory());
    }

    @GetMapping("/stats/total")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get total waste statistics")
    public ResponseEntity<WasteStatsDTO> getTotalStats() {
        return ResponseEntity.ok(wasteService.getTotalStats());
    }

    @GetMapping("/trends")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get waste trend data")
    public ResponseEntity<Map<String, Object>> getTrends(
            @Parameter(description = "Aggregation period: daily, weekly, monthly") @RequestParam(defaultValue = "daily") String period) {
        return ResponseEntity.ok(wasteService.getTrends(period));
    }

    @PostMapping(value = "/upload-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Upload an image for a waste entry")
    public ResponseEntity<Map<String, String>> uploadImage(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String wasteEntryId) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "File is empty"));
        }
        String fileName = UUID.randomUUID() + "_" + file.getOriginalFilename();
        log.info("Image uploaded: {} for waste entry {}", fileName, wasteEntryId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("message", "Image uploaded successfully", "fileName", fileName));
    }
}
