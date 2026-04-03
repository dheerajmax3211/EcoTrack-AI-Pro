package com.ecotrack.service;

import com.ecotrack.model.dto.NotificationDTO;
import com.ecotrack.model.dto.PaginatedResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static com.ecotrack.jooq.tables.Notifications.NOTIFICATIONS;
import static org.jooq.impl.DSL.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final DSLContext dsl;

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
    public void createNotification(UUID userId, String type, String title, String message, String actionUrl) {
        dsl.insertInto(NOTIFICATIONS)
                .set(NOTIFICATIONS.ID, UUID.randomUUID())
                .set(NOTIFICATIONS.USER_ID, userId)
                .set(NOTIFICATIONS.TYPE, type)
                .set(NOTIFICATIONS.TITLE, title)
                .set(NOTIFICATIONS.MESSAGE, message)
                .set(NOTIFICATIONS.ACTION_URL, actionUrl)
                .set(NOTIFICATIONS.IS_READ, false)
                .set(NOTIFICATIONS.CREATED_AT, LocalDateTime.now())
                .execute();

        log.debug("Created notification for user {}: {}", userId, title);
    }

    @Transactional
    public void createGoalCompletionNotification(UUID userId, String goalName) {
        createNotification(
                userId,
                "GOAL_COMPLETED",
                "Goal Completed!",
                "Congratulations! You've completed your goal: " + goalName,
                "/goals"
        );
    }

    @Transactional
    public void createMilestoneNotification(UUID userId, String milestone) {
        createNotification(
                userId,
                "MILESTONE",
                "Milestone Reached!",
                "You've reached a new milestone: " + milestone,
                "/dashboard"
        );
    }

    public PaginatedResponse<NotificationDTO> getNotifications(int page, int size) {
        UUID userId = getCurrentUserId();

        int total = dsl.fetchCount(NOTIFICATIONS, NOTIFICATIONS.USER_ID.eq(userId));

        List<NotificationDTO> content = dsl.selectFrom(NOTIFICATIONS)
                .where(NOTIFICATIONS.USER_ID.eq(userId))
                .orderBy(NOTIFICATIONS.CREATED_AT.desc())
                .limit(size)
                .offset((long) page * size)
                .fetch(result -> NotificationDTO.builder()
                        .id(result.get(NOTIFICATIONS.ID).toString())
                        .type(result.get(NOTIFICATIONS.TYPE))
                        .title(result.get(NOTIFICATIONS.TITLE))
                        .message(result.get(NOTIFICATIONS.MESSAGE))
                        .actionUrl(result.get(NOTIFICATIONS.ACTION_URL))
                        .isRead(result.get(NOTIFICATIONS.IS_READ))
                        .createdAt(result.get(NOTIFICATIONS.CREATED_AT))
                        .build());

        int totalPages = (int) Math.ceil((double) total / size);

        return PaginatedResponse.<NotificationDTO>builder()
                .content(content)
                .totalElements(total)
                .totalPages(totalPages)
                .currentPage(page)
                .pageSize(size)
                .build();
    }

    @Transactional
    public void markAsRead(String id) {
        UUID userId = getCurrentUserId();
        UUID notificationId = UUID.fromString(id);

        int updated = dsl.update(NOTIFICATIONS)
                .set(NOTIFICATIONS.IS_READ, true)
                .set(NOTIFICATIONS.READ_AT, LocalDateTime.now())
                .where(NOTIFICATIONS.ID.eq(notificationId)
                        .and(NOTIFICATIONS.USER_ID.eq(userId)))
                .execute();

        if (updated == 0) {
            throw new RuntimeException("Notification not found: " + id);
        }

        log.debug("Marked notification {} as read for user {}", notificationId, userId);
    }

    @Transactional
    public void markAllAsRead() {
        UUID userId = getCurrentUserId();

        dsl.update(NOTIFICATIONS)
                .set(NOTIFICATIONS.IS_READ, true)
                .set(NOTIFICATIONS.READ_AT, LocalDateTime.now())
                .where(NOTIFICATIONS.USER_ID.eq(userId)
                        .and(NOTIFICATIONS.IS_READ.eq(false)))
                .execute();

        log.debug("Marked all notifications as read for user {}", userId);
    }

    public Long getUnreadCount() {
        UUID userId = getCurrentUserId();

        return (long) dsl.fetchCount(NOTIFICATIONS,
                NOTIFICATIONS.USER_ID.eq(userId)
                        .and(NOTIFICATIONS.IS_READ.eq(false)));
    }

    @Transactional
    public void deleteNotification(String id) {
        UUID userId = getCurrentUserId();
        UUID notificationId = UUID.fromString(id);

        int deleted = dsl.deleteFrom(NOTIFICATIONS)
                .where(NOTIFICATIONS.ID.eq(notificationId)
                        .and(NOTIFICATIONS.USER_ID.eq(userId)))
                .execute();

        if (deleted == 0) {
            throw new RuntimeException("Notification not found: " + id);
        }

        log.debug("Deleted notification {} for user {}", notificationId, userId);
    }
}
