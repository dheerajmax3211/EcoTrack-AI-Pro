package com.ecotrack.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@ConfigurationProperties(prefix = "storage")
@Data
public class StorageConfig {

    private String uploadDir = "uploads";
    private long maxFileSize = 10485760;
    private List<String> allowedMimeTypes = List.of(
            "image/jpeg",
            "image/png",
            "image/gif",
            "image/webp"
    );
}
