package com.ecotrack.controller.v1;

import com.ecotrack.model.dto.PasswordChangeRequest;
import com.ecotrack.model.dto.UserProfileDTO;
import com.ecotrack.model.dto.UserProfileUpdateRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

import static com.ecotrack.jooq.tables.Users.USERS;
import static com.ecotrack.jooq.tables.WasteEntries.WASTE_ENTRIES;
import static com.ecotrack.jooq.tables.EnvironmentalImpacts.ENVIRONMENTAL_IMPACTS;
import static com.ecotrack.jooq.tables.RecyclingGoals.RECYCLING_GOALS;
import static org.jooq.impl.DSL.*;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Validated
@Tag(name = "User Management", description = "User profile and statistics")
@Slf4j
public class UserController {

    private final DSLContext dsl;
    private final PasswordEncoder passwordEncoder;

    private String getCurrentUsername() {
        return org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getName();
    }

    private java.util.UUID getCurrentUserId() {
        var user = dsl.selectFrom(USERS)
                .where(USERS.USERNAME.eq(getCurrentUsername()))
                .fetchOne();
        if (user == null) {
            throw new RuntimeException("User not found");
        }
        return user.getId();
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get current user profile")
    public ResponseEntity<UserProfileDTO> getMe() {
        var user = dsl.selectFrom(USERS)
                .where(USERS.USERNAME.eq(getCurrentUsername()))
                .fetchOne();

        if (user == null) {
            throw new RuntimeException("User not found");
        }

        return ResponseEntity.ok(UserProfileDTO.builder()
                .id(user.getId().toString())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .avatarUrl(user.getAvatarUrl())
                .createdAt(user.getCreatedAt())
                .build());
    }

    @PutMapping("/me")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Update current user profile")
    public ResponseEntity<UserProfileDTO> updateMe(@Valid @RequestBody UserProfileUpdateRequest request) {
        java.util.UUID userId = getCurrentUserId();

        dsl.update(USERS)
                .set(USERS.FIRST_NAME, request.getFirstName())
                .set(USERS.LAST_NAME, request.getLastName())
                .set(USERS.EMAIL, request.getEmail())
                .set(USERS.AVATAR_URL, request.getAvatarUrl())
                .set(USERS.UPDATED_AT, java.time.LocalDateTime.now())
                .where(USERS.ID.eq(userId))
                .execute();

        var updated = dsl.selectFrom(USERS)
                .where(USERS.ID.eq(userId))
                .fetchOne();

        log.info("Updated profile for user {}", userId);
        return ResponseEntity.ok(UserProfileDTO.builder()
                .id(updated.getId().toString())
                .username(updated.getUsername())
                .email(updated.getEmail())
                .firstName(updated.getFirstName())
                .lastName(updated.getLastName())
                .avatarUrl(updated.getAvatarUrl())
                .createdAt(updated.getCreatedAt())
                .build());
    }

    @PutMapping("/me/password")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Change current user password")
    public ResponseEntity<Map<String, String>> changePassword(@Valid @RequestBody PasswordChangeRequest request) {
        java.util.UUID userId = getCurrentUserId();

        var user = dsl.selectFrom(USERS)
                .where(USERS.ID.eq(userId))
                .fetchOne();

        if (user == null) {
            throw new RuntimeException("User not found");
        }

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new RuntimeException("Current password is incorrect");
        }

        dsl.update(USERS)
                .set(USERS.PASSWORD_HASH, passwordEncoder.encode(request.getNewPassword()))
                .set(USERS.UPDATED_AT, java.time.LocalDateTime.now())
                .where(USERS.ID.eq(userId))
                .execute();

        log.info("Password changed for user {}", userId);
        return ResponseEntity.ok(Map.of("message", "Password changed successfully"));
    }

    @GetMapping("/me/stats")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get current user statistics")
    public ResponseEntity<Map<String, Object>> getUserStats() {
        java.util.UUID userId = getCurrentUserId();

        BigDecimal totalWeight = dsl.select(coalesce(sum(WASTE_ENTRIES.WEIGHT_KG), BigDecimal.ZERO))
                .from(WASTE_ENTRIES)
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull()))
                .fetchOneInto(BigDecimal.class);

        Long totalEntries = (long) dsl.fetchCount(WASTE_ENTRIES,
                WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull()));

        BigDecimal co2Saved = dsl.select(coalesce(sum(ENVIRONMENTAL_IMPACTS.CO2_SAVED_KG), BigDecimal.ZERO))
                .from(ENVIRONMENTAL_IMPACTS)
                .where(ENVIRONMENTAL_IMPACTS.USER_ID.eq(userId))
                .fetchOneInto(BigDecimal.class);

        Long activeGoals = (long) dsl.fetchCount(RECYCLING_GOALS,
                RECYCLING_GOALS.USER_ID.eq(userId)
                        .and(RECYCLING_GOALS.IS_ACTIVE.eq(true))
                        .and(RECYCLING_GOALS.IS_COMPLETED.eq(false)));

        Long completedGoals = (long) dsl.fetchCount(RECYCLING_GOALS,
                RECYCLING_GOALS.USER_ID.eq(userId)
                        .and(RECYCLING_GOALS.IS_COMPLETED.eq(true)));

        var user = dsl.selectFrom(USERS)
                .where(USERS.ID.eq(userId))
                .fetchOne();

        Map<String, Object> stats = new java.util.LinkedHashMap<>();
        stats.put("username", user.getUsername());
        stats.put("memberSince", user.getCreatedAt());
        stats.put("totalEntries", totalEntries);
        stats.put("totalWeightKg", totalWeight);
        stats.put("co2SavedKg", co2Saved);
        stats.put("activeGoals", activeGoals);
        stats.put("completedGoals", completedGoals);

        return ResponseEntity.ok(stats);
    }
}
