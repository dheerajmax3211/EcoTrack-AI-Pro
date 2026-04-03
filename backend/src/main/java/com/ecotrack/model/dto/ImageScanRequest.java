package com.ecotrack.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImageScanRequest {
    @NotBlank(message = "Image data is required")
    private String imageBase64;

    private String mimeType;
}
