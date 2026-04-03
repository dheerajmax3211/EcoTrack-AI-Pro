package com.ecotrack.service;

import com.ecotrack.model.dto.GoalDTO;
import com.ecotrack.model.dto.GoalProgressRequest;
import com.ecotrack.model.dto.GoalRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.jooq.SortOrder;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static com.ecotrack.jooq.tables.RecyclingGoals.RECYCLING_GOALS;
import static com.ecotrack.jooq.tables.GoalProgress.GOAL_PROGRESS;
import static com.ecotrack.jooq.tables.WasteCategories.WASTE_CATEGORIES;

@Service
@RequiredArgsConstructor
@Slf4j
public class GoalService {

    private final DSLContext dsl;
    private final NotificationService notificationService;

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

    public List<GoalDTO> getGoals(Boolean activeOnly) {
        UUID userId = getCurrentUserId();

        var condition = RECYCLING_GOALS.USER_ID.eq(userId);
        if (Boolean.TRUE.equals(activeOnly)) {
            condition = condition.and(RECYCLING_GOALS.IS_ACTIVE.eq(true))
                    .and(RECYCLING_GOALS.IS_COMPLETED.eq(false));
        }

        return dsl.select(
                        RECYCLING_GOALS.ID,
                        RECYCLING_GOALS.NAME,
                        RECYCLING_GOALS.DESCRIPTION,
                        WASTE_CATEGORIES.NAME.as("category_name"),
                        RECYCLING_GOALS.TARGET_KG,
                        RECYCLING_GOALS.CURRENT_KG,
                        RECYCLING_GOALS.START_DATE,
                        RECYCLING_GOALS.END_DATE,
                        RECYCLING_GOALS.IS_ACTIVE,
                        RECYCLING_GOALS.IS_COMPLETED,
                        RECYCLING_GOALS.COMPLETED_AT,
                        RECYCLING_GOALS.CREATED_AT
                )
                .from(RECYCLING_GOALS)
                .leftJoin(WASTE_CATEGORIES).on(RECYCLING_GOALS.CATEGORY_ID.eq(WASTE_CATEGORIES.ID))
                .where(condition)
                .orderBy(RECYCLING_GOALS.CREATED_AT.desc())
                .fetch(result -> GoalDTO.builder()
                        .id(result.get(RECYCLING_GOALS.ID).toString())
                        .goalName(result.get(RECYCLING_GOALS.NAME))
                        .description(result.get(RECYCLING_GOALS.DESCRIPTION))
                        .targetCategory(result.get("category_name", String.class))
                        .targetKg(result.get(RECYCLING_GOALS.TARGET_KG))
                        .currentKg(result.get(RECYCLING_GOALS.CURRENT_KG))
                        .startDate(result.get(RECYCLING_GOALS.START_DATE))
                        .endDate(result.get(RECYCLING_GOALS.END_DATE))
                        .isActive(result.get(RECYCLING_GOALS.IS_ACTIVE))
                        .isCompleted(result.get(RECYCLING_GOALS.IS_COMPLETED))
                        .completedAt(result.get(RECYCLING_GOALS.COMPLETED_AT))
                        .createdAt(result.get(RECYCLING_GOALS.CREATED_AT))
                        .build());
    }

    public GoalDTO getGoalById(String id) {
        UUID userId = getCurrentUserId();
        UUID goalId = UUID.fromString(id);

        var result = dsl.select(
                        RECYCLING_GOALS.ID,
                        RECYCLING_GOALS.NAME,
                        RECYCLING_GOALS.DESCRIPTION,
                        WASTE_CATEGORIES.NAME.as("category_name"),
                        RECYCLING_GOALS.TARGET_KG,
                        RECYCLING_GOALS.CURRENT_KG,
                        RECYCLING_GOALS.START_DATE,
                        RECYCLING_GOALS.END_DATE,
                        RECYCLING_GOALS.IS_ACTIVE,
                        RECYCLING_GOALS.IS_COMPLETED,
                        RECYCLING_GOALS.COMPLETED_AT,
                        RECYCLING_GOALS.CREATED_AT
                )
                .from(RECYCLING_GOALS)
                .leftJoin(WASTE_CATEGORIES).on(RECYCLING_GOALS.CATEGORY_ID.eq(WASTE_CATEGORIES.ID))
                .where(RECYCLING_GOALS.ID.eq(goalId)
                        .and(RECYCLING_GOALS.USER_ID.eq(userId)))
                .fetchOne();

        if (result == null) {
            throw new RuntimeException("Goal not found: " + id);
        }

        return GoalDTO.builder()
                .id(result.get(RECYCLING_GOALS.ID).toString())
                .goalName(result.get(RECYCLING_GOALS.NAME))
                .description(result.get(RECYCLING_GOALS.DESCRIPTION))
                .targetCategory(result.get("category_name", String.class))
                .targetKg(result.get(RECYCLING_GOALS.TARGET_KG))
                .currentKg(result.get(RECYCLING_GOALS.CURRENT_KG))
                .startDate(result.get(RECYCLING_GOALS.START_DATE))
                .endDate(result.get(RECYCLING_GOALS.END_DATE))
                .isActive(result.get(RECYCLING_GOALS.IS_ACTIVE))
                .isCompleted(result.get(RECYCLING_GOALS.IS_COMPLETED))
                .completedAt(result.get(RECYCLING_GOALS.COMPLETED_AT))
                .createdAt(result.get(RECYCLING_GOALS.CREATED_AT))
                .build();
    }

    @Transactional
    public GoalDTO createGoal(GoalRequest request) {
        UUID userId = getCurrentUserId();
        UUID goalId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        Integer categoryId = null;
        if (request.getTargetCategory() != null && !request.getTargetCategory().isBlank()) {
            var cat = dsl.selectFrom(WASTE_CATEGORIES)
                    .where(WASTE_CATEGORIES.NAME.eq(request.getTargetCategory().toLowerCase()))
                    .fetchOne();
            if (cat != null) {
                categoryId = cat.getId();
            }
        }

        dsl.insertInto(RECYCLING_GOALS)
                .set(RECYCLING_GOALS.ID, goalId)
                .set(RECYCLING_GOALS.USER_ID, userId)
                .set(RECYCLING_GOALS.NAME, request.getGoalName())
                .set(RECYCLING_GOALS.DESCRIPTION, request.getDescription())
                .set(RECYCLING_GOALS.CATEGORY_ID, categoryId)
                .set(RECYCLING_GOALS.TARGET_KG, request.getTargetKg())
                .set(RECYCLING_GOALS.CURRENT_KG, BigDecimal.ZERO)
                .set(RECYCLING_GOALS.START_DATE, request.getStartDate())
                .set(RECYCLING_GOALS.END_DATE, request.getEndDate())
                .set(RECYCLING_GOALS.IS_ACTIVE, true)
                .set(RECYCLING_GOALS.IS_COMPLETED, false)
                .set(RECYCLING_GOALS.CREATED_AT, now)
                .set(RECYCLING_GOALS.UPDATED_AT, now)
                .execute();

        log.info("Created goal {} for user {}", goalId, userId);
        return getGoalById(goalId.toString());
    }

    @Transactional
    public GoalDTO updateGoal(String id, GoalRequest request) {
        UUID userId = getCurrentUserId();
        UUID goalId = UUID.fromString(id);

        var existing = dsl.selectFrom(RECYCLING_GOALS)
                .where(RECYCLING_GOALS.ID.eq(goalId)
                        .and(RECYCLING_GOALS.USER_ID.eq(userId)))
                .fetchOne();

        if (existing == null) {
            throw new RuntimeException("Goal not found: " + id);
        }

        Integer categoryId = existing.getCategoryId();
        if (request.getTargetCategory() != null && !request.getTargetCategory().isBlank()) {
            var cat = dsl.selectFrom(WASTE_CATEGORIES)
                    .where(WASTE_CATEGORIES.NAME.eq(request.getTargetCategory().toLowerCase()))
                    .fetchOne();
            if (cat != null) {
                categoryId = cat.getId();
            }
        }

        dsl.update(RECYCLING_GOALS)
                .set(RECYCLING_GOALS.NAME, request.getGoalName())
                .set(RECYCLING_GOALS.DESCRIPTION, request.getDescription())
                .set(RECYCLING_GOALS.CATEGORY_ID, categoryId)
                .set(RECYCLING_GOALS.TARGET_KG, request.getTargetKg())
                .set(RECYCLING_GOALS.START_DATE, request.getStartDate())
                .set(RECYCLING_GOALS.END_DATE, request.getEndDate())
                .set(RECYCLING_GOALS.UPDATED_AT, LocalDateTime.now())
                .where(RECYCLING_GOALS.ID.eq(goalId))
                .execute();

        log.info("Updated goal {} for user {}", goalId, userId);
        return getGoalById(goalId.toString());
    }

    @Transactional
    public GoalDTO updateProgress(String id, GoalProgressRequest request) {
        UUID userId = getCurrentUserId();
        UUID goalId = UUID.fromString(id);

        var goal = dsl.selectFrom(RECYCLING_GOALS)
                .where(RECYCLING_GOALS.ID.eq(goalId)
                        .and(RECYCLING_GOALS.USER_ID.eq(userId)))
                .fetchOne();

        if (goal == null) {
            throw new RuntimeException("Goal not found: " + id);
        }

        if (!goal.getIsActive() || goal.getIsCompleted()) {
            throw new RuntimeException("Goal is not active or already completed");
        }

        BigDecimal amount = request.getAmountKg() != null ? request.getAmountKg() : BigDecimal.ZERO;
        BigDecimal newCurrentKg = goal.getCurrentKg().add(amount);

        dsl.update(RECYCLING_GOALS)
                .set(RECYCLING_GOALS.CURRENT_KG, newCurrentKg)
                .set(RECYCLING_GOALS.UPDATED_AT, LocalDateTime.now())
                .where(RECYCLING_GOALS.ID.eq(goalId))
                .execute();

        dsl.insertInto(GOAL_PROGRESS)
                .set(GOAL_PROGRESS.ID, UUID.randomUUID())
                .set(GOAL_PROGRESS.GOAL_ID, goalId)
                .set(GOAL_PROGRESS.AMOUNT_KG, amount)
                .set(GOAL_PROGRESS.NOTES, request.getNotes())
                .set(GOAL_PROGRESS.RECORDED_AT, LocalDateTime.now())
                .execute();

        boolean justCompleted = newCurrentKg.compareTo(goal.getTargetKg()) >= 0;
        if (justCompleted && !goal.getIsCompleted()) {
            dsl.update(RECYCLING_GOALS)
                    .set(RECYCLING_GOALS.IS_COMPLETED, true)
                    .set(RECYCLING_GOALS.COMPLETED_AT, LocalDateTime.now())
                    .where(RECYCLING_GOALS.ID.eq(goalId))
                    .execute();

            notificationService.createGoalCompletionNotification(userId, goal.getName());
            log.info("Goal {} completed by user {}", goalId, userId);
        }

        log.info("Updated progress for goal {}: +{}kg, total={}/{}kg",
                goalId, amount, newCurrentKg, goal.getTargetKg());
        return getGoalById(goalId.toString());
    }

    @Transactional
    public void deleteGoal(String id) {
        UUID userId = getCurrentUserId();
        UUID goalId = UUID.fromString(id);

        int deleted = dsl.deleteFrom(RECYCLING_GOALS)
                .where(RECYCLING_GOALS.ID.eq(goalId)
                        .and(RECYCLING_GOALS.USER_ID.eq(userId)))
                .execute();

        if (deleted == 0) {
            throw new RuntimeException("Goal not found: " + id);
        }

        log.info("Deleted goal {} for user {}", goalId, userId);
    }

    public List<GoalDTO> getActiveGoals() {
        return getGoals(true);
    }
}
