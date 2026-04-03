package com.ecotrack.listener;

import com.ecotrack.event.GoalCompletedEvent;
import com.ecotrack.event.LevelUpEvent;
import com.ecotrack.event.WasteLoggedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Map;

import static com.ecotrack.jooq.tables.Users.USERS;

@Component
@RequiredArgsConstructor
@Slf4j
public class GamificationListener {

    private static final Map<String, Integer> XP_PER_KG = Map.of(
            "organic", 5,
            "plastic", 15,
            "paper", 10,
            "glass", 12,
            "metal", 20,
            "electronics", 50,
            "general", 3
    );

    private static final int XP_PER_LEVEL = 500;
    private static final int GOAL_COMPLETION_BONUS = 100;

    private final DSLContext dsl;
    private final ApplicationEventPublisher eventPublisher;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onWasteLogged(WasteLoggedEvent event) {
        int xpPerKg = XP_PER_KG.getOrDefault(event.getCategory() != null ? event.getCategory().toLowerCase() : "general", 3);
        int xpEarned = xpPerKg * event.getWeightKg().intValue();

        updateUserXp(event.getUserId(), xpEarned);
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onGoalCompleted(GoalCompletedEvent event) {
        updateUserXp(event.getUserId(), GOAL_COMPLETION_BONUS);
        log.info("Awarded {} XP bonus for completing goal: {}", GOAL_COMPLETION_BONUS, event.getGoalName());
    }

    private void updateUserXp(java.util.UUID userId, int xpEarned) {
        var user = dsl.selectFrom(USERS)
                .where(USERS.ID.eq(userId))
                .fetchOne();

        if (user == null) return;

        int currentXp = user.getXp() != null ? user.getXp() : 0;
        int newXp = currentXp + xpEarned;
        int newLevel = (newXp / XP_PER_LEVEL) + 1;
        int oldLevel = (currentXp / XP_PER_LEVEL) + 1;

        dsl.update(USERS)
                .set(USERS.XP, newXp)
                .set(USERS.LEVEL, newLevel)
                .where(USERS.ID.eq(userId))
                .execute();

        log.info("User {} earned {} XP (total: {}, level: {})", userId, xpEarned, newXp, newLevel);

        if (newLevel > oldLevel) {
            eventPublisher.publishEvent(new LevelUpEvent(this, userId, newLevel, newXp));
        }
    }
}
