package com.ecotrack.listener;

import com.ecotrack.event.GoalCompletedEvent;
import com.ecotrack.event.LevelUpEvent;
import com.ecotrack.event.WasteLoggedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.LocalDateTime;
import java.util.UUID;

import static com.ecotrack.jooq.tables.Notifications.NOTIFICATIONS;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationListener {

    private final DSLContext dsl;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onGoalCompleted(GoalCompletedEvent event) {
        createNotification(event.getUserId(), "GOAL_COMPLETED",
                "Goal Achieved!",
                "Congratulations! You've completed your goal: " + event.getGoalName(),
                "/goals");
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onLevelUp(LevelUpEvent event) {
        createNotification(event.getUserId(), "LEVEL_UP",
                "Level Up!",
                "You've reached level " + event.getNewLevel() + " with " + event.getTotalXp() + " XP!",
                "/profile");
    }

    private void createNotification(UUID userId, String type, String title, String message, String actionUrl) {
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

        log.info("Created {} notification for user {}", type, userId);
    }
}
