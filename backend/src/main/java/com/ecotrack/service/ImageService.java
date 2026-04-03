package com.ecotrack.service;

import com.ecotrack.config.StorageConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.UUID;

import static com.ecotrack.jooq.tables.WasteImages.WASTE_IMAGES;

@Service
@RequiredArgsConstructor
@Slf4j
public class ImageService {

    private final DSLContext dsl;
    private final StorageConfig storageConfig;

    private UUID getCurrentUserId() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        var user = dsl.selectFrom(com.ecotrack.jooq.tables.Users.USERS)
                .where(com.ecotrack.jooq.tables.Users.USERS.USERNAME.eq(username))
                .fetchOne();
        if (user == null) {
            throw new RuntimeException("User not found: " + username);
        }
        return user.getId();
    }

    @Transactional
    public String saveImage(MultipartFile file, String wasteEntryId) {
        validateFile(file);

        String originalFilename = file.getOriginalFilename();
        String extension = getFileExtension(originalFilename);
        String uniqueFilename = UUID.randomUUID().toString() + extension;

        Path uploadPath = Paths.get(storageConfig.getUploadDir()).toAbsolutePath().normalize();
        Path thumbnailPath = uploadPath.resolve("thumbnails");

        try {
            Files.createDirectories(uploadPath);
            Files.createDirectories(thumbnailPath);

            Path targetPath = uploadPath.resolve(uniqueFilename);
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            String thumbnailFilename = "thumb_" + uniqueFilename;
            Path thumbnailTarget = thumbnailPath.resolve(thumbnailFilename);
            generateThumbnail(targetPath, thumbnailTarget);

            String url = "/api/v1/images/" + uniqueFilename;
            String thumbnailUrl = "/api/v1/images/thumbnails/" + thumbnailFilename;

            dsl.insertInto(WASTE_IMAGES)
                    .set(WASTE_IMAGES.WASTE_ENTRY_ID, wasteEntryId != null ? UUID.fromString(wasteEntryId) : null)
                    .set(WASTE_IMAGES.URL, url)
                    .set(WASTE_IMAGES.THUMBNAIL_URL, thumbnailUrl)
                    .set(WASTE_IMAGES.FILE_SIZE, (int) file.getSize())
                    .set(WASTE_IMAGES.MIME_TYPE, file.getContentType())
                    .set(WASTE_IMAGES.IS_PRIMARY, false)
                    .execute();

            log.info("Saved image {} for waste entry {}", uniqueFilename, wasteEntryId);
            return uniqueFilename;

        } catch (IOException e) {
            throw new RuntimeException("Failed to save image: " + e.getMessage());
        }
    }

    public byte[] serveImage(String filename) {
        Path uploadPath = Paths.get(storageConfig.getUploadDir()).toAbsolutePath().normalize();
        Path filePath = uploadPath.resolve(filename).normalize();

        if (!filePath.startsWith(uploadPath)) {
            throw new RuntimeException("Invalid file path");
        }

        try {
            return Files.readAllBytes(filePath);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read image: " + e.getMessage());
        }
    }

    public byte[] serveThumbnail(String filename) {
        Path thumbnailPath = Paths.get(storageConfig.getUploadDir()).toAbsolutePath().normalize().resolve("thumbnails");
        Path filePath = thumbnailPath.resolve(filename).normalize();

        if (!filePath.startsWith(thumbnailPath)) {
            throw new RuntimeException("Invalid file path");
        }

        try {
            return Files.readAllBytes(filePath);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read thumbnail: " + e.getMessage());
        }
    }

    @Transactional
    public void deleteImage(String filename) {
        UUID userId = getCurrentUserId();
        Path uploadPath = Paths.get(storageConfig.getUploadDir()).toAbsolutePath().normalize();
        Path thumbnailPath = uploadPath.resolve("thumbnails");

        String thumbnailFilename = "thumb_" + filename;

        var record = dsl.selectFrom(WASTE_IMAGES)
                .where(WASTE_IMAGES.URL.eq("/api/v1/images/" + filename))
                .fetchOne();

        if (record == null) {
            throw new RuntimeException("Image not found: " + filename);
        }

        try {
            Files.deleteIfExists(uploadPath.resolve(filename));
            Files.deleteIfExists(thumbnailPath.resolve(thumbnailFilename));

            dsl.deleteFrom(WASTE_IMAGES)
                    .where(WASTE_IMAGES.URL.eq("/api/v1/images/" + filename))
                    .execute();

            log.info("Deleted image {} for user {}", filename, userId);
        } catch (IOException e) {
            throw new RuntimeException("Failed to delete image: " + e.getMessage());
        }
    }

    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new RuntimeException("File is empty");
        }

        if (file.getSize() > storageConfig.getMaxFileSize()) {
            throw new RuntimeException("File size exceeds maximum allowed size of " +
                    (storageConfig.getMaxFileSize() / 1024 / 1024) + "MB");
        }

        String contentType = file.getContentType();
        if (contentType == null || !storageConfig.getAllowedMimeTypes().contains(contentType)) {
            throw new RuntimeException("Invalid file type. Allowed types: " +
                    String.join(", ", storageConfig.getAllowedMimeTypes()));
        }
    }

    private String getFileExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return ".jpg";
        }
        return filename.substring(filename.lastIndexOf("."));
    }

    private void generateThumbnail(Path sourcePath, Path targetPath) throws IOException {
        BufferedImage originalImage = ImageIO.read(sourcePath.toFile());
        if (originalImage == null) {
            return;
        }

        int targetWidth = 200;
        int targetHeight = 200;

        int originalWidth = originalImage.getWidth();
        int originalHeight = originalImage.getHeight();

        double scale = Math.min((double) targetWidth / originalWidth, (double) targetHeight / originalHeight);
        int scaledWidth = (int) (originalWidth * scale);
        int scaledHeight = (int) (originalHeight * scale);

        Image scaledImage = originalImage.getScaledInstance(scaledWidth, scaledHeight, Image.SCALE_SMOOTH);
        BufferedImage thumbnail = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = thumbnail.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, targetWidth, targetHeight);
        g2d.drawImage(scaledImage, (targetWidth - scaledWidth) / 2, (targetHeight - scaledHeight) / 2, null);
        g2d.dispose();

        String extension = getFileExtension(targetPath.getFileName().toString());
        String format = extension.toLowerCase().contains("png") ? "png" :
                extension.toLowerCase().contains("gif") ? "gif" : "jpg";

        ImageIO.write(thumbnail, format, targetPath.toFile());
    }
}
