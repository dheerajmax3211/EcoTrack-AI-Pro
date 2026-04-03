package com.ecotrack.controller.v1;

import com.ecotrack.model.dto.AiScanResult;
import com.ecotrack.model.dto.ImageScanRequest;
import com.ecotrack.service.OpenRouterVisionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "AI Vision", description = "AI-powered waste identification via image scanning")
public class AiVisionController {

    private final OpenRouterVisionService visionService;

    @PostMapping("/scan")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Scan waste item via image", description = "Upload an image of a waste item for AI classification")
    public ResponseEntity<AiScanResult> scanImage(@Valid @RequestBody ImageScanRequest request) {
        log.info("Received image scan request (mime: {})", request.getMimeType());
        AiScanResult result = visionService.scanImage(request.getImageBase64(), request.getMimeType());
        return ResponseEntity.ok(result);
    }
}
